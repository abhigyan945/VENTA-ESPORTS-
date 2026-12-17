package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.data.firebase.signOutUser
import com.example.data.model.AppNotification
import com.example.data.model.MatchResult
import com.example.data.model.PaymentTransaction
import com.example.data.model.SupportTicket
import com.example.data.model.TicketCategory
import com.example.data.model.UserProfile
import com.example.ui.components.EsportsEmptyState
import com.example.ui.components.EsportsErrorState
import com.example.ui.components.EsportsLoadingState
import com.example.ui.components.StatPill
import com.example.ui.components.StatusBadge
import com.example.ui.components.VentaPrimaryButton
import com.example.ui.components.VentaSurfaceCard
import com.example.ui.theme.CardBorder
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VentaGold
import com.example.ui.theme.VentaOrange
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    readIds: Set<String>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<String>) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val list = (notificationsState as? UiState.Success)?.data.orEmpty()
        TopAppBar(
            title = { Text("NOTIFICATIONS", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("notif_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
            },
            actions = {
                if (list.isNotEmpty()) {
                    IconButton(onClick = { onMarkAllRead(list.map { it.id }) }) {
                        Icon(Icons.Default.DoneAll, contentDescription = "Mark all read", tint = VentaOrange)
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg, titleContentColor = TextPrimary)
        )

        when (notificationsState) {
            is UiState.Loading -> EsportsLoadingState("Loading alerts...")
            is UiState.Error -> EsportsErrorState(notificationsState.message)
            is UiState.Success -> {
                if (list.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EsportsEmptyState(
                            title = "All Caught Up",
                            subtitle = "New tournament alerts, room credential releases, and match results appear here.",
                            icon = Icons.Default.NotificationsActive
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(list, key = { it.id }) { item ->
                            val isRead = item.id in readIds
                            VentaSurfaceCard(
                                borderColor = if (!isRead) VentaOrange.copy(alpha = 0.7f) else CardBorder,
                                onClick = { onMarkRead(item.id) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusBadge(item.type)
                                    if (!isRead) {
                                        Text("NEW", style = MaterialTheme.typography.labelSmall, color = VentaOrange)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.height(2.dp))
                                Text(item.body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerProfileScreen(
    profileState: UiState<UserProfile?>,
    hasStaffAccess: Boolean,
    isOwner: Boolean,
    isSubmitting: Boolean,
    onSaveProfile: (name: String, ffName: String, ffUid: String, photoUrl: String?) -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    onOpenMatchHistory: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenPaymentsInfo: () -> Unit,
    onSignOutComplete: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningOut by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data
    var showEditDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("PLAYER PROFILE", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)

        when (profileState) {
            is UiState.Loading -> EsportsLoadingState("Loading player profile...")
            is UiState.Error -> EsportsErrorState(profileState.message)
            is UiState.Success -> {
                if (profile != null) {
                    VentaSurfaceCard(borderColor = VentaOrange.copy(alpha = 0.55f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(ElevatedSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!profile.photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = profile.photoUrl,
                                        contentDescription = "Player Avatar",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = VentaOrange, modifier = Modifier.size(36.dp))
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text(
                                    text = if (profile.freeFireName.isNotBlank()) {
                                        "FF: ${profile.freeFireName} (${profile.freeFireUid})"
                                    } else {
                                        "Free Fire UID not set"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VentaGold,
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                                Spacer(Modifier.height(4.dp))
                                StatusBadge(if (isOwner) "OWNER" else profile.role)
                            }
                            IconButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("edit_profile_btn")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Profile", tint = VentaOrange)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatPill("MATCHES", profile.matchesPlayed.toString(), VentaOrange, Modifier.weight(1f))
                        StatPill("KILLS", profile.totalKills.toString(), VentaGold, Modifier.weight(1f))
                        StatPill("WINS", profile.wins.toString(), SuccessGreen, Modifier.weight(1f))
                        StatPill("POINTS", profile.totalPoints.toString(), Color(0xFF06B6D4), Modifier.weight(1f))
                    }
                }
            }
        }

        if (hasStaffAccess) {
            VentaSurfaceCard(
                borderColor = VentaGold,
                backgroundColor = ElevatedSurface,
                onClick = onOpenOwnerDashboard
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = VentaGold, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                if (isOwner) "OWNER SUPER ADMIN CONSOLE" else "STAFF MANAGEMENT CONSOLE",
                                style = MaterialTheme.typography.titleMedium,
                                color = VentaGold
                            )
                            Text("Manage tournaments, rooms, players, results & payouts", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    Text("OPEN →", style = MaterialTheme.typography.labelLarge, color = VentaOrange)
                }
            }
        }

        ProfileMenuTile(Icons.Default.Notifications, "Notifications", "Room releases, results & arena alerts", onOpenNotifications, "menu_notifications")
        ProfileMenuTile(Icons.Default.History, "Match History", "Completed Free Fire matches & points", onOpenMatchHistory, "menu_match_history")
        ProfileMenuTile(Icons.Default.AccountBalanceWallet, "Entry & Payment Info", "Free tournaments active • Paid gateway status", onOpenPaymentsInfo, "menu_payments")
        ProfileMenuTile(Icons.AutoMirrored.Filled.HelpOutline, "Help & Support", "Submit tickets and track staff responses", onOpenSupport, "menu_support")
        ProfileMenuTile(Icons.Default.Settings, "Settings", "Notifications, privacy, terms & logout", onOpenSettings, "menu_settings")

        OutlinedButton(
            onClick = {
                if (!isSigningOut) {
                    isSigningOut = true
                    signOutUser(credentialManager, scope) {
                        isSigningOut = false
                        onSignOutComplete()
                    }
                }
            },
            enabled = !isSigningOut,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("profile_logout_btn"),
            border = BorderStroke(1.dp, DangerRed),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
        ) {
            if (isSigningOut) {
                androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(20.dp), color = DangerRed, strokeWidth = 2.dp)
            } else {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("SIGN OUT", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showEditDialog && profile != null) {
        EditProfileDialog(
            profile = profile,
            isSubmitting = isSubmitting,
            onDismiss = { showEditDialog = false },
            onSave = { name, ffName, ffUid, photo ->
                onSaveProfile(name, ffName, ffUid, photo)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun ProfileMenuTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tag: String
) {
    VentaSurfaceCard(
        modifier = Modifier.testTag(tag),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = VentaOrange, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Text("›", style = MaterialTheme.typography.headlineMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, ffName: String, ffUid: String, photoUrl: String?) -> Unit
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var ffName by remember { mutableStateOf(profile.freeFireName) }
    var ffUid by remember { mutableStateOf(profile.freeFireUid) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) pickedPhotoUri = uri }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = { Text("Edit Free Fire Profile", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, VentaOrange)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = VentaOrange)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (pickedPhotoUri != null) "Avatar Selected" else "Choose Profile Picture",
                        color = VentaOrange
                    )
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = ffName,
                    onValueChange = { ffName = it },
                    label = { Text("Free Fire IGN (In-Game Name)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = ffUid,
                    onValueChange = { ffUid = it.filter { ch -> ch.isDigit() }.take(20) },
                    label = { Text("Free Fire Numeric UID") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            VentaPrimaryButton(
                text = "SAVE",
                isLoading = isSubmitting,
                onClick = {
                    onSave(displayName, ffName, ffUid, pickedPhotoUri?.toString() ?: profile.photoUrl)
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchHistoryScreen(
    resultsState: UiState<List<MatchResult>>,
    currentUserId: String,
    freeFireUid: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TopAppBar(
            title = { Text("MATCH HISTORY", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg, titleContentColor = TextPrimary)
        )

        when (resultsState) {
            is UiState.Loading -> EsportsLoadingState("Loading match history...")
            is UiState.Error -> EsportsErrorState(resultsState.message)
            is UiState.Success -> {
                val mine = resultsState.data.filter {
                    it.participantId == currentUserId || (freeFireUid.isNotBlank() && it.freeFireUid == freeFireUid)
                }
                if (mine.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EsportsEmptyState(
                            title = "No Completed Matches Yet",
                            subtitle = "Your published Free Fire placements, kills, and points will appear here.",
                            icon = Icons.Default.History
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(mine, key = { it.id }) { res ->
                            VentaSurfaceCard(
                                borderColor = if (res.booyah) VentaGold else CardBorder
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(res.tournamentTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text("Placement #${res.placement} • ${res.kills} Kills", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    }
                                    Text("${res.totalPoints} PTS", style = MaterialTheme.typography.titleLarge, fontFamily = JetBrainsMonoFontFamily, color = VentaOrange)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    profile: UserProfile?,
    onBack: () -> Unit,
    onUpdatePrefs: (Boolean, Boolean, Boolean) -> Unit,
    onSignOutComplete: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var allNotif by remember(profile) { mutableStateOf(profile?.notificationsEnabled ?: true) }
    var matchAlerts by remember(profile) { mutableStateOf(profile?.matchAlertsEnabled ?: true) }
    var promoAlerts by remember(profile) { mutableStateOf(profile?.promoAlertsEnabled ?: true) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var isSigningOut by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TopAppBar(
            title = { Text("SETTINGS", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg, titleContentColor = TextPrimary)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VentaSurfaceCard {
                Text("NOTIFICATION SETTINGS", style = MaterialTheme.typography.labelLarge, color = VentaGold)
                Spacer(Modifier.height(8.dp))
                ToggleRow("All Arena Notifications", allNotif) {
                    allNotif = it
                    onUpdatePrefs(allNotif, matchAlerts, promoAlerts)
                }
                ToggleRow("Match & Room Release Alerts", matchAlerts) {
                    matchAlerts = it
                    onUpdatePrefs(allNotif, matchAlerts, promoAlerts)
                }
                ToggleRow("New Tournament & Announcements", promoAlerts) {
                    promoAlerts = it
                    onUpdatePrefs(allNotif, matchAlerts, promoAlerts)
                }
            }

            VentaSurfaceCard(onClick = { showPrivacyDialog = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Policy, contentDescription = null, tint = VentaOrange)
                    Spacer(Modifier.width(12.dp))
                    Text("Privacy Policy & Data Protection", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
            }

            VentaSurfaceCard(onClick = { showTermsDialog = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VentaOrange)
                    Spacer(Modifier.width(12.dp))
                    Text("Terms & Fair Play Conditions", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
            }

            VentaSurfaceCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("App Version", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                    Text("1.0.0 (Free Fire Edition)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                }
            }

            OutlinedButton(
                onClick = {
                    if (!isSigningOut) {
                        isSigningOut = true
                        signOutUser(credentialManager, scope) {
                            isSigningOut = false
                            onSignOutComplete()
                        }
                    }
                },
                enabled = !isSigningOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("logout_button"),
                border = BorderStroke(1.dp, DangerRed),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
            ) {
                if (isSigningOut) {
                    androidx.compose.material3.CircularProgressIndicator(modifier = Modifier.size(20.dp), color = DangerRed, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("SIGN OUT", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = SlateSurface,
            title = { Text("Privacy Information", color = TextPrimary) },
            text = {
                Text(
                    "VENTA ESPORTS stores only your Google authentication UID, display name, Free Fire IGN, Free Fire UID, and tournament participation records. Email addresses are strictly restricted to your profile and tournament administrators. Never share bank passwords, OTPs, or PINs.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close", color = VentaOrange) }
            }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = SlateSurface,
            title = { Text("Terms & Fair Play", color = TextPrimary) },
            text = {
                Text(
                    "1. VENTA ESPORTS hosts Free Fire competitions only.\n2. Cheating, teaming, or sharing room credentials publicly results in account suspension.\n3. Paid tournament entry is disabled until official verified gateway onboarding is completed.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) { Text("Accept", color = VentaOrange) }
            }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = VentaOrange)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpSupportScreen(
    profile: UserProfile?,
    ticketsState: UiState<List<SupportTicket>>,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSubmitTicket: (TicketCategory, String, String) -> Unit
) {
    var category by remember { mutableStateOf(TicketCategory.REGISTRATION) }
    var catExpanded by remember { mutableStateOf(false) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TopAppBar(
            title = { Text("HELP & SUPPORT", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg, titleContentColor = TextPrimary)
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                VentaSurfaceCard(borderColor = VentaOrange.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, tint = VentaOrange)
                        Spacer(Modifier.width(8.dp))
                        Text("SUBMIT SUPPORT TICKET", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(10.dp))

                    ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                        OutlinedTextField(
                            value = category.name.replace("_", " "),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                            TicketCategory.entries.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name.replace("_", " ")) },
                                    onClick = { category = cat; catExpanded = false }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Describe your issue") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    VentaPrimaryButton(
                        text = "SEND TICKET",
                        enabled = profile != null && subject.trim().length >= 3 && message.trim().length >= 5,
                        isLoading = isSubmitting,
                        onClick = {
                            onSubmitTicket(category, subject, message)
                            subject = ""
                            message = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "submit_ticket_btn"
                    )
                }
            }

            item {
                Text("MY TICKETS", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            }

            when (ticketsState) {
                is UiState.Loading -> item { EsportsLoadingState("Loading tickets...") }
                is UiState.Error -> item { EsportsErrorState(ticketsState.message) }
                is UiState.Success -> {
                    if (ticketsState.data.isEmpty()) {
                        item {
                            EsportsEmptyState(
                                title = "No Support Tickets",
                                subtitle = "Need help with a room or score? Submit a ticket above."
                            )
                        }
                    } else {
                        items(ticketsState.data, key = { it.id }) { t ->
                            VentaSurfaceCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(t.subject, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    StatusBadge(t.status)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(t.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                if (!t.adminReply.isNullOrBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Staff Reply: ${t.adminReply}", style = MaterialTheme.typography.bodyMedium, color = SuccessGreen)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerPaymentsInfoScreen(
    transactionsState: UiState<List<PaymentTransaction>>,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TopAppBar(
            title = { Text("PAYMENTS & ENTRY STATUS", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg, titleContentColor = TextPrimary)
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                VentaSurfaceCard(borderColor = VentaGold.copy(alpha = 0.55f)) {
                    Text("PAID TOURNAMENTS DISABLED", style = MaterialTheme.typography.titleMedium, color = VentaGold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "All active Free Fire tournaments currently use Free Entry. Real-money payment gateways are disabled until authorized adult organizer KYC onboarding and server-side verification are enabled.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
            when (transactionsState) {
                is UiState.Loading -> item { EsportsLoadingState("Loading ledger...") }
                is UiState.Error -> item { EsportsErrorState(transactionsState.message) }
                is UiState.Success -> {
                    if (transactionsState.data.isEmpty()) {
                        item {
                            EsportsEmptyState(
                                title = "No Paid Transactions",
                                subtitle = "All your current registrations are Free Entry.",
                                icon = Icons.Default.AccountBalanceWallet
                            )
                        }
                    } else {
                        items(transactionsState.data, key = { it.id }) { tx ->
                            VentaSurfaceCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(tx.tournamentTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    StatusBadge(tx.status)
                                }
                                Text("Amount: ₹${tx.amountInr} • Refund: ${tx.refundStatus}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
