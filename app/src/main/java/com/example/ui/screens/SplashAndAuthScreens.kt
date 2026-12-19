package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.openAddGoogleAccountSettings
import com.example.ui.components.VentaSurfaceCard
import com.example.ui.theme.CardBorder
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VentaGold
import com.example.ui.theme.VentaOrange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun VentaSplashScreen(onSplashFinished: () -> Unit) {
    val infinite = rememberInfiniteTransition(label = "splashPulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        delay(700L)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_venta_splash),
            contentDescription = "VENTA ESPORTS arena backdrop",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianBg.copy(alpha = 0.50f),
                            ObsidianBg.copy(alpha = 0.90f)
                        )
                    )
                )
        )
        TacticalHudBackdrop(modifier = Modifier.fillMaxSize())

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(450)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(32.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(144.dp)
                        .scale(pulse)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    VentaOrange.copy(alpha = 0.36f),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_venta_logo),
                        contentDescription = "VENTA ESPORTS logo",
                        modifier = Modifier
                            .size(122.dp)
                            .clip(RoundedCornerShape(28.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "VENTA ESPORTS",
                    style = MaterialTheme.typography.displayLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = VentaOrange.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(1.dp, VentaOrange.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "FREE FIRE TOURNAMENT ARENA",
                        style = MaterialTheme.typography.labelSmall,
                        color = VentaGold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(28.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(180.dp)
                        .height(4.dp)
                        .clip(CircleShape),
                    color = VentaOrange,
                    trackColor = ElevatedSurface
                )
            }
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    enableAutoSignIn: Boolean = false,
    initialErrorMessage: String? = null,
    initialOfferAddDeviceAccount: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var nickname by remember { mutableStateOf("") }
    var playerId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember(initialErrorMessage) { mutableStateOf(initialErrorMessage) }

    fun playerEmail(id: String) = "${id.trim().lowercase()}@players.ventaesports.app"

    fun submitPlayerAuth() {
        val cleanId = playerId.trim().lowercase()
        if (!cleanId.matches(Regex("^[a-z0-9_-]{4,24}$"))) {
            errorMessage = "Player ID 4–24 characters ka ho; letters, numbers, _ ya - use karo."
            return
        }
        if (password.length < 6) {
            errorMessage = "Password kam se kam 6 characters ka hona chahiye."
            return
        }
        if (selectedTab == 1 && nickname.trim().length !in 2..40) {
            errorMessage = "Nickname 2 se 40 characters ka hona chahiye."
            return
        }
        isLoading = true
        errorMessage = null
        scope.launch {
            try {
                // Resolve FirebaseAuth only when the player submits the form. AuthScreen
                // must remain renderable in previews and UI tests without Firebase startup.
                val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
                val result = if (selectedTab == 1) {
                    auth.createUserWithEmailAndPassword(playerEmail(cleanId), password).await()
                } else {
                    auth.signInWithEmailAndPassword(playerEmail(cleanId), password).await()
                }
                val user = result.user ?: error("Account session create nahi ho saka.")
                if (selectedTab == 1) {
                    user.updateProfile(
                        com.google.firebase.auth.userProfileChangeRequest {
                            displayName = nickname.trim()
                        }
                    ).await()
                }
                isLoading = false
                onAuthSuccess()
            } catch (e: Exception) {
                isLoading = false
                errorMessage = when {
                    e.message?.contains("already in use", true) == true ->
                        "Ye Player ID pehle se registered hai. Login tab use karo."
                    e.message?.contains("no user record", true) == true ||
                        e.message?.contains("password is invalid", true) == true ->
                        "Player ID ya password galat hai."
                    else -> e.localizedMessage ?: "Player authentication failed."
                }
            }
        }
    }

    fun launchOwnerGoogleSignIn() {
        isLoading = true
        errorMessage = null
        // Create CredentialManager only when Owner explicitly opens Google sign-in.
        // This keeps Player Login/Create ID composables independent of Activity-only
        // Google credential setup and allows them to render in previews/tests.
        val credentialManager = CredentialManager.create(
            com.example.data.firebase.findActivityOrContext(context)
        )
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                val signedInUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                if (com.example.data.firebase.isBootstrapOwnerUser(signedInUser)) {
                    isLoading = false
                    onAuthSuccess()
                } else {
                    com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                    isLoading = false
                    errorMessage = "Access denied. Sirf authorized Owner Google account login kar sakta hai."
                }
            },
            onAuthError = { msg, _ ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = { msg, _ ->
                isLoading = false
                errorMessage = msg
            }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize().background(ObsidianBg)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_venta_splash),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.30f
        )
        TacticalHudBackdrop(modifier = Modifier.fillMaxSize())
        Column(
            modifier = Modifier.fillMaxSize()
                .statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_venta_logo),
                contentDescription = "VENTA ESPORTS",
                modifier = Modifier.size(104.dp).clip(RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(12.dp))
            Text("VENTA ESPORTS", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text("PLAYER ACCESS • OWNER CONTROL", style = MaterialTheme.typography.labelSmall, color = VentaGold)
            Spacer(Modifier.height(22.dp))
            VentaSurfaceCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp),
                borderColor = VentaOrange.copy(alpha = 0.35f)
            ) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = VentaOrange
                ) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0; errorMessage = null },
                        text = { Text("Player Login") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1; errorMessage = null },
                        text = { Text("Create ID") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2; errorMessage = null },
                        text = { Text("Owner") })
                }
                Spacer(Modifier.height(18.dp))
                when (selectedTab) {
                    0, 1 -> {
                        Text(
                            if (selectedTab == 0) "Login with Player ID" else "Create your Player Account",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        if (selectedTab == 1) {
                            OutlinedTextField(
                                value = nickname,
                                onValueChange = { nickname = it; errorMessage = null },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Nickname") },
                                singleLine = true
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        OutlinedTextField(
                            value = playerId,
                            onValueChange = { playerId = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' }.take(24); errorMessage = null },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Player ID") },
                            singleLine = true
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; errorMessage = null },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Password (minimum 6 characters)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = ::submitPlayerAuth,
                            enabled = !isLoading,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VentaOrange)
                        ) {
                            if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ObsidianBg)
                            else Text(if (selectedTab == 1) "Create Player Account" else "Login", color = ObsidianBg, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (selectedTab == 1) "Player ID unique hoga. Agli baar isi ID aur password se wahi account khulega."
                            else "Google login ki zaroorat nahi hai.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                    else -> {
                        Text("Owner / Admin Access", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Owner dashboard sirf authorized verified Google account ke liye hai. Player account se yahan access nahi milega.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(16.dp))
                        GoogleSignInActionButton(
                            label = "Sign in with Owner Google Account",
                            isLoading = isLoading,
                            onClick = ::launchOwnerGoogleSignIn
                        )
                    }
                }
                if (errorMessage != null) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = DangerRed.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("auth_error_banner")
                    ) {
                        Text(
                            text = errorMessage!!,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = DangerRed
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Secure Player ID Login • Verified Owner Access", color = TextSecondary,
                style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun TacticalHudBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val gridStep = 48.dp.toPx()
        val lineColor = VentaOrange.copy(alpha = 0.045f)
        var x = 0f
        while (x < size.width) {
            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += gridStep
        }
        var y = 0f
        while (y < size.height) {
            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += gridStep
        }
        drawCircle(
            color = VentaGold.copy(alpha = 0.06f),
            radius = size.minDimension * 0.42f,
            center = Offset(size.width * 0.5f, size.height * 0.22f),
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}

@Composable
private fun GoogleSignInActionButton(
    label: String,
    isLoading: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("google_sign_in_button"),
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(
            containerColor = VentaOrange,
            contentColor = ObsidianBg
        )
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = ObsidianBg,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun FeatureBullet(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = VentaOrange, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}
