package com.example.data.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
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
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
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

const val BOOTSTRAP_OWNER_EMAIL = "santosh74644uty@gmail.com"

enum class AppUserRole {
    OWNER,
    ADMIN,
    PLAYER
}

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

private fun resolveDefaultWebClientId(context: Context): String? {
    return try {
        context.getString(R.string.default_web_client_id).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }
}

fun isDeviceAccountMissingError(error: Throwable): Boolean = when (error) {
    is NoCredentialException,
    is GetCredentialCancellationException -> true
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

fun classifyAuthError(error: Throwable): String = when (error) {
    is GetCredentialCancellationException ->
        "Google Sign-In was cancelled or the selected Google account is not yet on this device. Add the Google account in Android Settings or pick an existing account and try again."
    is NoCredentialException ->
        "No Google account is signed into this mobile device. Tap 'Add Google Account on Device' below, sign in to your Google account, and retry."
    is GetCredentialProviderConfigurationException,
    is GetCredentialUnsupportedException ->
        "Google Sign-In provider is unavailable or misconfigured on this device. Update Google Play Services and verify app configuration."
    is GetCredentialInterruptedException ->
        "Google Sign-In was interrupted. Please tap Sign in with Google again."
    is GetCredentialException ->
        error.errorMessage?.toString()?.takeIf { it.isNotBlank() }
            ?: error.localizedMessage
            ?: "Unable to retrieve Google credentials (${error.type})."
    is FirebaseAuthException ->
        "Firebase authentication failed (${error.errorCode}): ${error.localizedMessage ?: "Check Firebase Auth configuration."}"
    else ->
        error.localizedMessage?.takeIf { it.isNotBlank() } ?: "Google Sign-In failed. Please try again."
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
    return scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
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
    onAuthCancelled: (String, Boolean) -> Unit = { _, _ -> }
): Job? {
    if (FirebaseApp.getApps(context).isEmpty()) {
        onAuthError("Firebase is not initialized. Verify google-services.json is configured in this build.", false)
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
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    return scope.launch {
        try {
            val cred = try {
                credentialManager.getCredential(activity, primaryRequest).credential
            } catch (primaryErr: Exception) {
                if (primaryErr is CancellationException && primaryErr !is GetCredentialCancellationException) {
                    throw primaryErr
                }
                if (primaryErr is NoCredentialException ||
                    primaryErr is GetCredentialUnsupportedException ||
                    primaryErr is GetCredentialProviderConfigurationException
                ) {
                    Log.w("Auth", "Primary Google Sign-In fallback triggered: ${primaryErr.javaClass.simpleName}")
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    credentialManager.getCredential(activity, fallbackRequest).credential
                } else {
                    throw primaryErr
                }
            }

            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type returned by Google Identity.", false)
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled(classifyAuthError(e), true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(classifyAuthError(e), isDeviceAccountMissingError(e))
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
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
