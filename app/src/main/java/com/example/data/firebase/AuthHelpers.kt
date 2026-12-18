package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.MutableContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.model.AdminPermission
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest

const val BOOTSTRAP_OWNER_EMAIL = "abhigyankumar899@gmail.com"

enum class AppUserRole {
    OWNER,
    ADMIN,
    PLAYER
}

data class SigningFingerprints(
    val sha1: String,
    val sha256: String
)

fun isBootstrapOwnerEmail(email: String?, emailVerified: Boolean): Boolean {
    return emailVerified && email.equals(BOOTSTRAP_OWNER_EMAIL, ignoreCase = true)
}

fun isBootstrapOwnerUser(user: FirebaseUser?): Boolean {
    if (user == null) return false
    return isBootstrapOwnerEmail(user.email, user.isEmailVerified)
}

fun resolveUserRole(isOwner: Boolean, adminPerm: AdminPermission?): AppUserRole = when {
    isOwner -> AppUserRole.OWNER
    adminPerm != null -> AppUserRole.ADMIN
    else -> AppUserRole.PLAYER
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun findActivityOrContext(context: Context): Context = context.findActivity() ?: context

fun isFirebaseConfigured(context: Context): Boolean {
    val app = runCatching {
        FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context)
    }.getOrNull() ?: return false
    val opts = app.options
    if (opts.applicationId.isBlank() || opts.apiKey.isBlank()) return false
    return runCatching {
        context.getString(R.string.firestore_database_id).isNotBlank()
    }.getOrDefault(false)
}

fun resolveFirebaseAuthOrNull(context: Context): FirebaseAuth? {
    if (!isFirebaseConfigured(context)) return null
    return runCatching { Firebase.auth }.getOrNull()
}

private fun resolveDefaultWebClientId(context: Context): String? {
    // The generated resource is absent when google-services.json is not supplied.
    // Resolve it dynamically so CI can compile without that optional configuration.
    return runCatching {
        val resourceId = context.resources.getIdentifier(
            "default_web_client_id", "string", context.packageName
        )
        if (resourceId == 0) null else context.getString(resourceId).takeIf { it.isNotBlank() }
    }.getOrNull()
}

@Suppress("DEPRECATION")
fun readAppSigningFingerprints(context: Context): SigningFingerprints? {
    return runCatching {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return@runCatching null
            if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners else signingInfo.signingCertificateHistory
        } else {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            info.signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return@runCatching null
        SigningFingerprints(
            sha1 = digestHex(certBytes, "SHA-1"),
            sha256 = digestHex(certBytes, "SHA-256")
        )
    }.getOrNull()
}

private fun digestHex(bytes: ByteArray, algorithm: String): String {
    val digest = MessageDigest.getInstance(algorithm).digest(bytes)
    return digest.joinToString(":") { "%02X".format(it) }
}

private fun checkGooglePlayServicesMessage(context: Context): String? {
    return runCatching {
        val status = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        when (status) {
            ConnectionResult.SUCCESS -> null
            ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED ->
                "Google Play Services is outdated on this device. Update Google Play Services from the Play Store and try again."
            ConnectionResult.SERVICE_DISABLED ->
                "Google Play Services is disabled on this device. Enable it in Android Settings -> Apps and try again."
            ConnectionResult.SERVICE_MISSING ->
                "Google Play Services is missing on this device. Google Sign-In requires Google Play Services."
            else -> null
        }
    }.getOrNull()
}

private fun Throwable.hasOAuthConfigurationHint(): Boolean {
    val text = generateSequence(this) { it.cause }
        .mapNotNull { err ->
            buildString {
                err.message?.let { append(it).append(' ') }
                if (err is GetCredentialException) {
                    err.errorMessage?.let { append(it).append(' ') }
                }
            }.takeIf { it.isNotBlank() }
        }
        .joinToString(" ")
        .lowercase()
    val apiCode = generateSequence(this) { it.cause }
        .filterIsInstance<ApiException>()
        .firstOrNull()
        ?.statusCode
    return apiCode == 10 ||
        text.contains("28444") ||
        text.contains("developer console is not set up") ||
        text.contains("developer_error") ||
        text.contains("caller not configured") ||
        text.contains("10:") ||
        text.contains("reauth failed") ||
        text.contains("16: cannot find a matching credential")
}

fun isDeviceAccountMissingError(error: Throwable): Boolean = when (error) {
    is NoCredentialException -> !error.hasOAuthConfigurationHint()
    is GetCredentialCancellationException -> !error.hasOAuthConfigurationHint()
    else -> false
}

fun openAddGoogleAccountSettings(context: Context): Boolean {
    val addGoogleIntent = Intent(Settings.ACTION_ADD_ACCOUNT).apply {
        putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(addGoogleIntent)
        true
    }.recoverCatching {
        val syncIntent = Intent(Settings.ACTION_SYNC_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(syncIntent)
        true
    }.getOrDefault(false)
}

fun classifyAuthError(
    error: Throwable,
    fingerprints: SigningFingerprints? = null
): String {
    val authEx = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseAuthException>()
        .firstOrNull()
    val networkEx = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseNetworkException>()
        .firstOrNull()
    val rateLimitEx = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseTooManyRequestsException>()
        .firstOrNull()
    val apiEx = generateSequence(error) { it.cause }
        .filterIsInstance<ApiException>()
        .firstOrNull()

    val fingerprintNote = fingerprints?.let {
        "\nAPK SHA-1: ${it.sha1}\nAPK SHA-256: ${it.sha256}"
    }.orEmpty()

    if (error.hasOAuthConfigurationHint() || apiEx?.statusCode == 10) {
        return "Google OAuth configuration mismatch (DEVELOPER_ERROR). Verify Firebase Console -> Project Settings has this package name and APK signing SHA-1/SHA-256 registered, Google Sign-In is enabled, and OAuth Consent Screen is published.$fingerprintNote"
    }

    return when {
        authEx != null -> when (authEx.errorCode) {
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Google Sign-In is disabled in Firebase Console. Enable Authentication -> Sign-in method -> Google."
            "ERROR_INVALID_CREDENTIAL", "ERROR_USER_TOKEN_EXPIRED" ->
                "Firebase rejected the Google ID token (${authEx.errorCode}). Verify default_web_client_id matches Firebase Auth Web Client ID and rebuild.$fingerprintNote"
            "ERROR_USER_DISABLED" ->
                "This Google account has been disabled in Firebase Authentication."
            else ->
                "Firebase authentication failed (${authEx.errorCode}): ${authEx.localizedMessage ?: "Check Firebase Auth configuration."}"
        }
        networkEx != null ->
            "Network error contacting Google or Firebase. Check your internet connection and try again."
        rateLimitEx != null ->
            "Too many authentication attempts. Please wait a moment and try again."
        error is GetCredentialCancellationException -> {
            val detail = error.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: error.message?.takeIf { it.isNotBlank() && !it.equals("dismissed", true) && !it.equals("cancelled", true) }
            if (detail != null) {
                "Google Sign-In was cancelled ($detail). If you selected an account and it still failed, check Firebase SHA-1/SHA-256, OAuth Consent Screen (Testing/Published), or Google Account -> Sign in with Google prompts.$fingerprintNote"
            } else {
                "Google Sign-In was cancelled or rejected by Google Play Services. If you selected a Google account and did not cancel, verify Firebase SHA-1/SHA-256, Google Sign-In provider, and OAuth Consent Screen status.$fingerprintNote"
            }
        }
        error is NoCredentialException -> {
            val detail = error.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: error.message?.takeIf { it.isNotBlank() && !it.equals("none", true) }
            val detailSuffix = if (detail != null) " ($detail)" else ""
            "No Google account credential could be retrieved from Google Play Services$detailSuffix. Confirm: (1) a Google account is signed into Android Settings, (2) Google Account -> Security -> Signing in with Google prompts are ON, and (3) Firebase SHA-1/SHA-256 and OAuth Consent Screen allow this account.$fingerprintNote"
        }
        error is GetCredentialProviderConfigurationException ||
            error is GetCredentialUnsupportedException ->
            "Google Sign-In provider is unavailable or misconfigured on this device. Update Google Play Services and verify app configuration.$fingerprintNote"
        error is GetCredentialInterruptedException ->
            "Google Sign-In was interrupted. Please tap Sign in with Google again."
        error is GetCredentialException -> {
            val msg = error.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                ?: error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Unable to retrieve Google credentials"
            "$msg (${error.type}).$fingerprintNote"
        }
        else ->
            error.localizedMessage?.takeIf { it.isNotBlank() } ?: "Google Sign-In failed. Please try again."
    }
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
): Job? {
    if (FirebaseApp.getApps(context).isEmpty()) {
        onUnauthenticated()
        return null
    }
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return null
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return null
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onUnauthenticated()
        return null
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    val activityContext = MutableContextWrapper(activity)
    return scope.launch {
        try {
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                if (token.isNotBlank()) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("Auth", "Silent auto-sign-in skipped: ${e.javaClass.simpleName}: ${e.message}")
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String, Boolean) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: (String, Boolean) -> Unit = { _, _ -> },
    pendingAutoSignInJob: Job? = null
): Job? {
    if (FirebaseApp.getApps(context).isEmpty()) {
        onAuthError("Firebase is not initialized. Verify google-services.json is configured in this build.", false)
        return null
    }
    val playServicesIssue = checkGooglePlayServicesMessage(context)
    if (playServicesIssue != null) {
        onAuthError(playServicesIssue, false)
        return null
    }
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.", false)
        return null
    }
    val clientId = resolveDefaultWebClientId(context) ?: run {
        onAuthError("Google Sign-In configuration missing: default_web_client_id was not generated from google-services.json.", false)
        return null
    }
    val fingerprints = readAppSigningFingerprints(context)
    Log.i(
        "Auth",
        "Starting Google Sign-In pkg=${context.packageName} webClientSuffix=${clientId.takeLast(24)} sha1=${fingerprints?.sha1 ?: "unknown"}"
    )

    val activityContext = MutableContextWrapper(activity)
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    return scope.launch {
        if (pendingAutoSignInJob != null && pendingAutoSignInJob.isActive) {
            pendingAutoSignInJob.cancel()
            withTimeoutOrNull(400L) { pendingAutoSignInJob.join() }
        }
        try {
            val cred = try {
                credentialManager.getCredential(activityContext, primaryRequest).credential
            } catch (primaryErr: Exception) {
                if (primaryErr is CancellationException) {
                    throw primaryErr
                }
                if (primaryErr is NoCredentialException ||
                    primaryErr is GetCredentialUnsupportedException ||
                    primaryErr is GetCredentialProviderConfigurationException
                ) {
                    Log.w(
                        "Auth",
                        "Primary Google Sign-In fallback triggered: ${primaryErr.javaClass.simpleName} msg=${primaryErr.errorMessage ?: primaryErr.message}"
                    )
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    try {
                        credentialManager.getCredential(activityContext, fallbackRequest).credential
                    } catch (fallbackErr: Exception) {
                        if (fallbackErr is CancellationException) {
                            throw fallbackErr
                        }
                        if (fallbackErr.hasOAuthConfigurationHint() || !primaryErr.hasOAuthConfigurationHint()) {
                            throw fallbackErr
                        } else {
                            throw primaryErr
                        }
                    }
                } else {
                    throw primaryErr
                }
            }

            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idTokenCred = GoogleIdTokenCredential.createFrom(cred.data)
                val token = idTokenCred.idToken
                if (token.isBlank()) {
                    onAuthError("Google Identity returned an empty ID token. Verify Web Client ID configuration.", false)
                    return@launch
                }
                val result = Firebase.auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                    .await()
                if (result.user != null) {
                    onAuthSuccess()
                } else {
                    onAuthError("Firebase sign-in completed without an active user session. Please retry.", false)
                }
            } else {
                onAuthError("Unexpected credential type returned by Google Identity (${cred.type}).", false)
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(
                "Auth",
                "Google Sign-In cancelled/rejected pkg=${context.packageName} sha1=${fingerprints?.sha1} msg=${e.errorMessage ?: e.message}",
                e
            )
            onAuthCancelled(classifyAuthError(e, fingerprints), isDeviceAccountMissingError(e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.e(
                "Auth",
                "Google Credential error type=${e.type} pkg=${context.packageName} sha1=${fingerprints?.sha1} msg=${e.errorMessage ?: e.message}",
                e
            )
            onAuthError(classifyAuthError(e, fingerprints), isDeviceAccountMissingError(e))
        } catch (e: Exception) {
            Log.e(
                "Auth",
                "Google/Firebase Sign-In failed type=${e.javaClass.simpleName} pkg=${context.packageName} sha1=${fingerprints?.sha1}",
                e
            )
            onAuthError(classifyAuthError(e, fingerprints), isDeviceAccountMissingError(e))
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                runCatching { Firebase.auth.signOut() }
                onSignOutComplete()
            }
        }
    }
}
