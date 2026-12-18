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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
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
    enableAutoSignIn: Boolean = true,
    initialErrorMessage: String? = null,
    initialOfferAddDeviceAccount: Boolean = false
) {
    val scope = rememberCoroutineScope()
    // Keep the screen renderable in previews/Robolectric when FirebaseApp is not installed.
    // A real app session still uses the configured FirebaseAuth instance.
    val auth = remember { runCatching { Firebase.auth }.getOrNull() }
    var isLogin by remember { mutableStateOf(false) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember(initialErrorMessage) { mutableStateOf(initialErrorMessage) }

    fun submit() {
        val cleanName = username.trim()
        val normalized = cleanName.lowercase()
        if (!cleanName.matches(Regex("^[A-Za-z0-9_.-]{3,20}$"))) {
            errorMessage = "Naam 3–20 characters ka ho: letters, numbers, dot, _ ya -."
            return
        }
        if (password.length < 6) {
            errorMessage = "Password kam se kam 6 characters ka hona chahiye."
            return
        }
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            errorMessage = "Firebase abhi initialize nahi hua. Internet/configuration check karke app dobara kholein."
            return
        }
        isLoading = true
        errorMessage = null
        val accountEmail = "$normalized@users.ventaesports.com"
        scope.launch {
            try {
                val result = if (isLogin) {
                    firebaseAuth.signInWithEmailAndPassword(accountEmail, password).await()
                } else {
                    firebaseAuth.createUserWithEmailAndPassword(accountEmail, password).await().also {
                        it.user?.updateProfile(
                            userProfileChangeRequest {
                                displayName = cleanName
                            }
                        )?.await()
                    }
                }
                if (result.user != null) {
                    onAuthSuccess()
                } else {
                    errorMessage = "Account start nahi ho paya. Dobara try karein."
                }
            } catch (e: Exception) {
                errorMessage = when {
                    e.message?.contains("EMAIL_EXISTS", true) == true ||
                        e.message?.contains("already in use", true) == true ->
                        "Ye username pehle se registered hai. Login select karein."
                    e.message?.contains("INVALID_LOGIN_CREDENTIALS", true) == true ||
                        e.message?.contains("wrong-password", true) == true ->
                        "Username ya password galat hai."
                    e.message?.contains("OPERATION_NOT_ALLOWED", true) == true ->
                        "Firebase Console mein Email/Password sign-in enable karna zaroori hai."
                    e.message?.contains("network", true) == true ->
                        "Internet connection check karke dobara try karein."
                    else -> e.localizedMessage ?: "Account create/login nahi ho saka. Dobara try karein."
                }
            } finally {
                isLoading = false
            }
        }
    }

    Box(Modifier.fillMaxSize().background(ObsidianBg)) {
        Image(
            painter = painterResource(id = R.drawable.img_venta_splash),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.34f
        )
        TacticalHudBackdrop(Modifier.fillMaxSize())
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_venta_logo),
                contentDescription = "VENTA ESPORTS logo",
                modifier = Modifier.size(104.dp).clip(RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(14.dp))
            Text("VENTA ESPORTS", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
                "FREE FIRE SOLO • DUO • SQUAD ARENA",
                style = MaterialTheme.typography.labelSmall,
                color = VentaGold
            )
            Spacer(Modifier.height(24.dp))
            VentaSurfaceCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                borderColor = VentaOrange.copy(alpha = 0.4f)
            ) {
                Text(
                    if (isLogin) "Welcome Back" else "Create Your Player Account",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Google login ki zaroorat nahi. Apna username aur password use karein.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(18.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; errorMessage = null },
                    modifier = Modifier.fillMaxWidth().testTag("username_field"),
                    label = { Text("Naam / Username") },
                    singleLine = true,
                    enabled = !isLoading
                )
                Spacer(Modifier.height(12.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMessage = null },
                    modifier = Modifier.fillMaxWidth().testTag("password_field"),
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    enabled = !isLoading
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Username 3–20 characters. Password kam se kam 6 characters. Password secure Firebase Authentication mein store hota hai.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                if (errorMessage != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(errorMessage!!, color = DangerRed, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = ::submit,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("username_auth_submit"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VentaOrange,
                        contentColor = ObsidianBg
                    )
                ) {
                    if (isLoading) CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = ObsidianBg,
                        strokeWidth = 2.dp
                    ) else Text(
                        if (isLogin) "LOGIN & OPEN APP" else "CREATE ACCOUNT & START",
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { isLogin = !isLogin; errorMessage = null },
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth().testTag("username_auth_mode_toggle")
                ) {
                    Text(
                        if (isLogin) "New player? Create account" else "Already registered? Login",
                        color = VentaGold
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "Your account stays signed in on this device. Keep your password safe; username-only recovery is not available.",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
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
