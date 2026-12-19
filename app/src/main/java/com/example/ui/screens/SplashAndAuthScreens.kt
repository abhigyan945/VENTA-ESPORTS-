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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        CredentialManager.create(com.example.data.firebase.findActivityOrContext(context))
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var playerId by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var playerPassword by remember { mutableStateOf("") }
    var playerBusy by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingSession by remember { mutableStateOf(enableAutoSignIn) }
    var errorMessage by remember(initialErrorMessage) { mutableStateOf(initialErrorMessage) }
    var offerAddDeviceAccount by remember(initialErrorMessage, initialOfferAddDeviceAccount) {
        mutableStateOf(initialOfferAddDeviceAccount)
    }
    var autoSignInJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    if (enableAutoSignIn) {
        LaunchedEffect(Unit) {
            isCheckingSession = true
            autoSignInJob = attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    isCheckingSession = false
                    onAuthSuccess()
                },
                onUnauthenticated = {
                    isCheckingSession = false
                },
                scope = scope
            )
            if (autoSignInJob == null) {
                isCheckingSession = false
            }
        }
    }

    fun launchInteractiveGoogleSignIn() {
        val pendingJob = autoSignInJob
        autoSignInJob = null
        isCheckingSession = false
        errorMessage = null
        offerAddDeviceAccount = false
        isLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg, offerAccountAdd ->
                isLoading = false
                errorMessage = msg
                offerAddDeviceAccount = offerAccountAdd
            },
            scope = scope,
            onAuthCancelled = { cancelMsg, offerAccountAdd ->
                isLoading = false
                errorMessage = cancelMsg
                offerAddDeviceAccount = offerAccountAdd
            },
            pendingAutoSignInJob = pendingJob
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_venta_splash),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.34f
        )
        TacticalHudBackdrop(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(124.dp)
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
                    contentDescription = "VENTA ESPORTS emblem",
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "VENTA ESPORTS",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                color = VentaOrange.copy(alpha = 0.14f),
                shape = RoundedCornerShape(99.dp),
                border = BorderStroke(1.dp, VentaOrange.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "FREE FIRE SOLO • DUO • SQUAD ARENA",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentaGold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.height(22.dp))

            VentaSurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp),
                borderColor = VentaOrange.copy(alpha = 0.35f)
            ) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = VentaOrange,
                    indicator = { positions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                            color = VentaOrange
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0; errorMessage = null },
                        text = { Text("Login", style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("auth_tab_login")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1; errorMessage = null },
                        text = { Text("Signup", style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("auth_tab_signup")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2; errorMessage = null },
                        text = { Text("Recovery", style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("auth_tab_recovery")
                    )
                }

                if (isCheckingSession && !isLoading) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("auth_session_checking")
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = VentaGold,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Checking existing Google session...",
                            style = MaterialTheme.typography.labelMedium,
                            color = VentaGold
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                when (selectedTab) {
                    0, 1 -> {
                        Text(
                            text = if (selectedTab == 0) "Player Login" else "Create Player Account",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Use your Player ID and password. Owner access is available separately through Google Sign-In.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = playerId,
                            onValueChange = { playerId = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '-' }.take(24).lowercase(); errorMessage = null },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Player ID") },
                            singleLine = true
                        )
                        if (selectedTab == 1) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = nickname,
                                onValueChange = { nickname = it.take(40); errorMessage = null },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Nickname") },
                                singleLine = true
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = playerPassword,
                            onValueChange = { playerPassword = it; errorMessage = null },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Password (minimum 6 characters)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val cleanId = playerId.trim().lowercase()
                                val cleanNickname = nickname.trim()
                                when {
                                    !cleanId.matches(Regex("^[a-z0-9_-]{3,24}$")) ->
                                        errorMessage = "Player ID must be 3–24 characters (letters, numbers, _ or -)."
                                    playerPassword.length < 6 ->
                                        errorMessage = "Password must be at least 6 characters."
                                    selectedTab == 1 && cleanNickname.length < 2 ->
                                        errorMessage = "Please enter a nickname (at least 2 characters)."
                                    else -> {
                                        playerBusy = true
                                        errorMessage = null
                                        val auth = FirebaseAuth.getInstance()
                                        val playerEmail = "$cleanId@players.ventaesports.app"
                                        val task = if (selectedTab == 0) {
                                            auth.signInWithEmailAndPassword(playerEmail, playerPassword)
                                        } else {
                                            auth.createUserWithEmailAndPassword(playerEmail, playerPassword)
                                        }
                                        task.addOnCompleteListener { result ->
                                            if (!result.isSuccessful) {
                                                playerBusy = false
                                                errorMessage = when (result.exception) {
                                                    is com.google.firebase.auth.FirebaseAuthUserCollisionException -> "This Player ID is already taken. Choose another ID."
                                                    else -> result.exception?.localizedMessage ?: "Player authentication failed."
                                                }
                                            } else {
                                                val user = result.result?.user
                                                if (selectedTab == 1 && user != null) {
                                                    val profile = UserProfileChangeRequest.Builder()
                                                        .setDisplayName(cleanNickname)
                                                        .build()
                                                    user.updateProfile(profile).addOnCompleteListener { update ->
                                                        playerBusy = false
                                                        if (update.isSuccessful) onAuthSuccess()
                                                        else errorMessage = update.exception?.localizedMessage ?: "Account created, but nickname could not be saved. Please log in again."
                                                    }
                                                } else {
                                                    playerBusy = false
                                                    onAuthSuccess()
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = !playerBusy && !isLoading,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VentaOrange)
                        ) {
                            Text(
                                if (playerBusy) "Please wait..." else if (selectedTab == 0) "Login with Player ID" else "Create Player Account",
                                color = ObsidianBg,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (selectedTab == 0) {
                            Spacer(Modifier.height(12.dp))
                            Text("OWNER ACCESS", color = VentaGold, style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.height(6.dp))
                            GoogleSignInActionButton(
                                label = "Owner Sign in with Google",
                                isLoading = isLoading,
                                onClick = ::launchInteractiveGoogleSignIn
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = "Player Password Recovery",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Player ID/password accounts use Firebase Email/Password authentication. Password recovery needs a verified recovery email, so contact the app owner for account assistance.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }

                if (errorMessage != null) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = DangerRed.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_error_banner")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            SelectionContainer {
                                Text(
                                    text = errorMessage!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DangerRed
                                )
                            }
                            if (offerAddDeviceAccount) {
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        if (!openAddGoogleAccountSettings(context)) {
                                            errorMessage = "Open Android Settings -> Accounts -> Add Account -> Google to sign in to your Google account."
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("add_device_google_account_btn"),
                                    border = BorderStroke(1.dp, VentaGold),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VentaGold)
                                ) {
                                    Icon(Icons.Default.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Add Google Account on Device", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = "Role-Based Zero-Trust Security • Free Fire Only",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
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
