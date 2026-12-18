package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.firebase.signOutUser
import com.example.data.model.AdminPermission
import com.example.data.model.MatchSchedule
import com.example.data.model.MatchStatus
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.UserProfile
import com.example.ui.components.EsportsEmptyState
import com.example.ui.components.ModeBadge
import com.example.ui.components.StatPill
import com.example.ui.components.StatusBadge
import com.example.ui.components.VentaPrimaryButton
import com.example.ui.components.VentaSurfaceCard
import com.example.ui.components.formatTimestampMillis
import com.example.ui.theme.CardBorder
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VentaGold
import com.example.ui.theme.VentaOrange
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.VentaAdminViewModel

enum class OwnerTab(val label: String) {
    OVERVIEW("Overview"),
    TOURNAMENTS("Tournaments"),
    PLAYERS("Players"),
    MATCHES("Matches & Room"),
    RESULTS("Results"),
    CONTENT("Content"),
    PAYMENTS("Payments"),
    STAFF_AUDIT("Staff & Audit")
}

fun authorizedOwnerTabs(isOwner: Boolean, myPerm: AdminPermission?): List<OwnerTab> {
    if (isOwner) return OwnerTab.entries
    if (myPerm == null) return listOf(OwnerTab.OVERVIEW)
    return buildList {
        add(OwnerTab.OVERVIEW)
        if (myPerm.manageTournaments) add(OwnerTab.TOURNAMENTS)
        if (myPerm.managePlayers) add(OwnerTab.PLAYERS)
        if (myPerm.manageMatches || myPerm.manageTournaments) add(OwnerTab.MATCHES)
        if (myPerm.manageResults) add(OwnerTab.RESULTS)
        if (myPerm.manageContent) add(OwnerTab.CONTENT)
        if (myPerm.managePayments) add(OwnerTab.PAYMENTS)
        if (myPerm.manageSupport) add(OwnerTab.STAFF_AUDIT)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerDashboardScreen(
    adminVm: VentaAdminViewModel,
    myPerm: AdminPermission?,
    onBack: () -> Unit,
    onSignOutComplete: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isSigningOut by remember { mutableStateOf(false) }

    val tournaments by adminVm.allTournaments.collectAsStateWithLifecycle()
    val users by adminVm.allUsers.collectAsStateWithLifecycle()
    val registrations by adminVm.allRegistrations.collectAsStateWithLifecycle()
    val matches by adminVm.allMatches.collectAsStateWithLifecycle()
    val results by adminVm.allResults.collectAsStateWithLifecycle()
    val announcements by adminVm.allAnnouncements.collectAsStateWithLifecycle()
    val tickets by adminVm.allTickets.collectAsStateWithLifecycle()
    val transactions by adminVm.allPaymentTransactions.collectAsStateWithLifecycle()
    val paymentAccount by adminVm.paymentAccount.collectAsStateWithLifecycle()
    val admins by adminVm.allAdmins.collectAsStateWithLifecycle()
    val auditLogs by adminVm.auditLogs.collectAsStateWithLifecycle()
    val isBusy by adminVm.isBusy.collectAsStateWithLifecycle()

    val visibleTabs = remember(adminVm.isOwner, myPerm) {
        authorizedOwnerTabs(adminVm.isOwner, myPerm)
    }
    var selectedTab by remember(visibleTabs) { mutableStateOf(OwnerTab.OVERVIEW) }

    val tourList = (tournaments as? UiState.Success)?.data.orEmpty()
    val userList = (users as? UiState.Success)?.data.orEmpty()
    val regList = (registrations as? UiState.Success)?.data.orEmpty()
    val matchList = (matches as? UiState.Success)?.data.orEmpty()
    val resultList = (results as? UiState.Success)?.data.orEmpty()
    val annList = (announcements as? UiState.Success)?.data.orEmpty()
    val ticketList = (tickets as? UiState.Success)?.data.orEmpty()
    val txList = (transactions as? UiState.Success)?.data.orEmpty()
    val adminList = (admins as? UiState.Success)?.data.orEmpty()
    val logList = (auditLogs as? UiState.Success)?.data.orEmpty()
    val payAcc = (paymentAccount as? UiState.Success)?.data

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_venta_logo),
                        contentDescription = "VENTA ESPORTS logo",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            if (adminVm.isOwner) "OWNER COMMAND CENTER" else "ADMIN STAFF DASHBOARD",
                            style = MaterialTheme.typography.titleLarge,
                            color = VentaGold
                        )
                        Text(
                            if (adminVm.isOwner) "Full Owner Operations" else "Authorized Staff Operations",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("owner_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Player View", tint = TextPrimary)
                }
            },
            actions = {
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("owner_player_view_btn")
                ) {
                    Icon(Icons.Default.SportsEsports, contentDescription = null, tint = VentaOrange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Player", color = VentaOrange)
                }
                IconButton(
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
                    modifier = Modifier.testTag("owner_logout_btn")
                ) {
                    if (isSigningOut) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = DangerRed, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = DangerRed)
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = SlateSurface)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.background(SlateSurface)
        ) {
            items(visibleTabs) { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab.label) },
                    modifier = Modifier.testTag("owner_tab_${tab.ordinal}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VentaOrange,
                        selectedLabelColor = ObsidianBg,
                        containerColor = ObsidianBg,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        when (selectedTab) {
            OwnerTab.OVERVIEW -> OwnerOverviewTab(
                tourCount = tourList.size,
                playerCount = userList.size,
                regCount = regList.size,
                openTickets = ticketList.count { it.status != "RESOLVED" },
                matchCount = matchList.size,
                visibleTabs = visibleTabs,
                onJump = { selectedTab = it }
            )
            OwnerTab.TOURNAMENTS -> OwnerTournamentsTab(
                tournaments = tourList,
                canManage = adminVm.isOwner || (myPerm?.manageTournaments == true),
                isBusy = isBusy,
                adminVm = adminVm
            )
            OwnerTab.PLAYERS -> OwnerPlayersTab(
                users = userList,
                registrations = regList,
                canManage = adminVm.isOwner || (myPerm?.managePlayers == true),
                adminVm = adminVm
            )
            OwnerTab.MATCHES -> OwnerMatchesTab(
                tournaments = tourList,
                matches = matchList,
                canManage = adminVm.isOwner || (myPerm?.manageMatches == true) || (myPerm?.manageTournaments == true),
                isBusy = isBusy,
                adminVm = adminVm
            )
            OwnerTab.RESULTS -> OwnerResultsTab(
                tournaments = tourList,
                matches = matchList,
                registrations = regList,
                results = resultList,
                canManage = adminVm.isOwner || (myPerm?.manageResults == true),
                isBusy = isBusy,
                adminVm = adminVm
            )
            OwnerTab.CONTENT -> OwnerContentTab(
                tournaments = tourList,
                announcements = annList,
                canManage = adminVm.isOwner || (myPerm?.manageContent == true),
                isBusy = isBusy,
                adminVm = adminVm
            )
            OwnerTab.PAYMENTS -> OwnerPaymentsTab(
                paymentAccount = payAcc,
                transactions = txList,
                isOwner = adminVm.isOwner,
                canManagePayments = adminVm.isOwner || (myPerm?.managePayments == true),
                adminVm = adminVm
            )
            OwnerTab.STAFF_AUDIT -> OwnerStaffAndAuditTab(
                isOwner = adminVm.isOwner,
                users = userList,
                admins = adminList,
                tickets = ticketList,
                auditLogs = logList,
                canManageSupport = adminVm.isOwner || (myPerm?.manageSupport == true),
                adminVm = adminVm
            )
        }
    }
}

@Composable
private fun OwnerOverviewTab(
    tourCount: Int,
    playerCount: Int,
    regCount: Int,
    openTickets: Int,
    matchCount: Int,
    visibleTabs: List<OwnerTab>,
    onJump: (OwnerTab) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("LIVE ARENA TELEMETRY", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatPill("TOURNAMENTS", tourCount.toString(), VentaOrange, Modifier.weight(1f))
                StatPill("PLAYERS", playerCount.toString(), VentaGold, Modifier.weight(1f))
                StatPill("ENTRIES", regCount.toString(), SuccessGreen, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatPill("MATCHES", matchCount.toString(), Color(0xFF06B6D4), Modifier.weight(1f))
                StatPill("OPEN TICKETS", openTickets.toString(), DangerRed, Modifier.weight(1f))
                StatPill("PAYMENTS", "OFF", TextSecondary, Modifier.weight(1f))
            }
        }
        item {
            Text("QUICK ACTIONS", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        }
        val actions = listOf(
            Triple("Create / Edit Free Fire Tournament", "Manage Solo, Duo, Squad slots & prizes", OwnerTab.TOURNAMENTS),
            Triple("Configure Match & Room Credentials", "Set Room ID, Password & Release Time", OwnerTab.MATCHES),
            Triple("Score Match & Update Leaderboard", "Enter kills & placements, declare winners", OwnerTab.RESULTS),
            Triple("Publish Banner or Send Notification", "Broadcast alerts to all players", OwnerTab.CONTENT),
            Triple("Players & Registrations", "Verify UIDs, check-in or suspend accounts", OwnerTab.PLAYERS),
            Triple("Payment Gateway & Reports", "View onboarding compliance & ledger (Disabled)", OwnerTab.PAYMENTS),
            Triple("Staff Permissions, Tickets & Audit Logs", "Authorize admins & review audit history", OwnerTab.STAFF_AUDIT)
        ).filter { it.third in visibleTabs }
        items(actions) { (title, sub, targetTab) ->
            VentaSurfaceCard(onClick = { onJump(targetTab) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(sub, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Text("→", style = MaterialTheme.typography.titleLarge, color = VentaOrange)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OwnerTournamentsTab(
    tournaments: List<Tournament>,
    canManage: Boolean,
    isBusy: Boolean,
    adminVm: VentaAdminViewModel
) {
    var editing by remember { mutableStateOf<Tournament?>(null) }
    var showForm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (canManage) {
            VentaPrimaryButton(
                text = "CREATE FREE FIRE TOURNAMENT",
                icon = Icons.Default.Add,
                onClick = { editing = null; showForm = true },
                modifier = Modifier.fillMaxWidth(),
                testTag = "owner_create_tournament_btn"
            )
            Spacer(Modifier.height(12.dp))
        }

        if (tournaments.isEmpty()) {
            EsportsEmptyState("No Tournaments Created", "Create your first Free Fire Solo, Duo, or Squad cup above.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(tournaments, key = { it.id }) { t ->
                    VentaSurfaceCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ModeBadge(t.modeEnum)
                                StatusBadge(t.status)
                            }
                            if (canManage) {
                                Row {
                                    IconButton(onClick = { editing = t; showForm = true }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = VentaOrange)
                                    }
                                    IconButton(onClick = { adminVm.deleteTournament(t.id, t.title) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed)
                                    }
                                }
                            }
                        }
                        Text(t.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            "${t.mapName} • ${t.filledSlots}/${t.maxSlots} slots • Prize: ${t.prizePoolText}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            "Start: ${formatTimestampMillis(t.startTimeMillis)} • Published: ${t.published}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VentaGold
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        TournamentEditorDialog(
            existing = editing,
            isBusy = isBusy,
            onDismiss = { showForm = false },
            onSave = { title, mode, mapName, prizePool, p1, p2, p3, maxSlots, rules, bannerKey, startOffsetHrs, keepExistingSchedule, killPts, booyahPts, top3Pts, published, status ->
                val now = System.currentTimeMillis()
                val startMillis = if (editing != null && keepExistingSchedule) {
                    editing!!.startTimeMillis
                } else {
                    now + startOffsetHrs * 3600_000L
                }
                val deadlineMillis = if (editing != null && keepExistingSchedule) {
                    editing!!.registrationDeadlineMillis
                } else {
                    startMillis - 900_000L
                }
                adminVm.saveTournament(
                    existingId = editing?.id,
                    title = title,
                    mode = mode,
                    mapName = mapName,
                    prizePoolText = prizePool,
                    prizeFirst = p1,
                    prizeSecond = p2,
                    prizeThird = p3,
                    maxSlots = maxSlots,
                    rulesText = rules,
                    bannerKey = bannerKey,
                    startTimeMillis = startMillis,
                    registrationDeadlineMillis = deadlineMillis,
                    killPoints = killPts,
                    booyahBonus = booyahPts,
                    topThreeBonus = top3Pts,
                    published = published,
                    status = status,
                    onDone = { showForm = false }
                )
            }
        )
    }
}

@Composable
private fun TournamentEditorDialog(
    existing: Tournament?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String, mode: TournamentMode, mapName: String, prizePool: String,
        p1: String, p2: String, p3: String, maxSlots: Long, rules: String,
        bannerKey: String, startOffsetHrs: Long, keepExistingSchedule: Boolean,
        killPts: Long, booyahPts: Long, top3Pts: Long, published: Boolean, status: TournamentStatus
    ) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var mode by remember { mutableStateOf(existing?.modeEnum ?: TournamentMode.SOLO) }
    var mapName by remember { mutableStateOf(existing?.mapName ?: "Bermuda") }
    var prizePool by remember { mutableStateOf(existing?.prizePoolText ?: "5,000 INR") }
    var p1 by remember { mutableStateOf(existing?.prizeFirst ?: "3,000 INR") }
    var p2 by remember { mutableStateOf(existing?.prizeSecond ?: "1,250 INR") }
    var p3 by remember { mutableStateOf(existing?.prizeThird ?: "750 INR") }
    var maxSlots by remember { mutableStateOf((existing?.maxSlots ?: 48L).toString()) }
    var startHrs by remember { mutableStateOf("2") }
    var keepExistingSchedule by remember { mutableStateOf(existing != null) }
    var killPts by remember { mutableStateOf((existing?.killPoints ?: 2L).toString()) }
    var booyahPts by remember { mutableStateOf((existing?.booyahBonus ?: 12L).toString()) }
    var top3Pts by remember { mutableStateOf((existing?.topThreeBonus ?: 6L).toString()) }
    var rules by remember { mutableStateOf(existing?.rulesText ?: "Mobile only. No emulators or hacks.") }
    var bannerKey by remember { mutableStateOf(existing?.bannerKey ?: "banner_bermuda") }
    var status by remember { mutableStateOf(existing?.statusEnum ?: TournamentStatus.OPEN) }
    var published by remember { mutableStateOf(existing?.published ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = { Text(if (existing == null) "Create Tournament" else "Edit Tournament", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tournament Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TournamentMode.entries.forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Bermuda", "Purgatory", "Kalahari").forEach { mp ->
                        FilterChip(selected = mapName == mp, onClick = { mapName = mp }, label = { Text(mp) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("banner_bermuda" to "Twilight", "banner_purgatory" to "Bridge", "banner_clash" to "Arena").forEach { (k, lbl) ->
                        FilterChip(selected = bannerKey == k, onClick = { bannerKey = k }, label = { Text(lbl) })
                    }
                }
                OutlinedTextField(value = prizePool, onValueChange = { prizePool = it }, label = { Text("Total Prize Pool") }, singleLine = true)
                OutlinedTextField(value = p1, onValueChange = { p1 = it }, label = { Text("1st Prize") }, singleLine = true)
                OutlinedTextField(value = p2, onValueChange = { p2 = it }, label = { Text("2nd Prize") }, singleLine = true)
                OutlinedTextField(value = p3, onValueChange = { p3 = it }, label = { Text("3rd Prize") }, singleLine = true)
                if (existing != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Keep Current Schedule", color = TextPrimary)
                        Switch(checked = keepExistingSchedule, onCheckedChange = { keepExistingSchedule = it })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = maxSlots,
                        onValueChange = { maxSlots = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Slots (2-100)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    if (!keepExistingSchedule) {
                        OutlinedTextField(
                            value = startHrs,
                            onValueChange = { startHrs = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Starts in (hrs)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = killPts, onValueChange = { killPts = it.filter { c -> c.isDigit() } }, label = { Text("Kill Pt") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = booyahPts, onValueChange = { booyahPts = it.filter { c -> c.isDigit() } }, label = { Text("Booyah") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = top3Pts, onValueChange = { top3Pts = it.filter { c -> c.isDigit() } }, label = { Text("Top 3") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(TournamentStatus.OPEN, TournamentStatus.LIVE, TournamentStatus.COMPLETED, TournamentStatus.CANCELLED).forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.name) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Published to Players", color = TextPrimary)
                    Switch(checked = published, onCheckedChange = { published = it })
                }
                OutlinedTextField(value = rules, onValueChange = { rules = it }, label = { Text("Rules") }, minLines = 2)
            }
        },
        confirmButton = {
            VentaPrimaryButton(
                text = "SAVE",
                isLoading = isBusy,
                onClick = {
                    onSave(
                        title, mode, mapName, prizePool, p1, p2, p3,
                        (maxSlots.toLongOrNull() ?: 48L).coerceIn(2L, 100L),
                        rules, bannerKey,
                        (startHrs.toLongOrNull() ?: 2L).coerceAtLeast(1L),
                        keepExistingSchedule,
                        killPts.toLongOrNull() ?: 2L,
                        booyahPts.toLongOrNull() ?: 12L,
                        top3Pts.toLongOrNull() ?: 6L,
                        published, status
                    )
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
private fun OwnerPlayersTab(
    users: List<UserProfile>,
    registrations: List<Registration>,
    canManage: Boolean,
    adminVm: VentaAdminViewModel
) {
    var query by remember { mutableStateOf("") }
    var showRegistrations by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !showRegistrations, onClick = { showRegistrations = false }, label = { Text("Players (${users.size})") })
            FilterChip(selected = showRegistrations, onClick = { showRegistrations = true }, label = { Text("Registrations (${registrations.size})") })
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search IGN, UID, name or tournament...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VentaOrange) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))

        if (!showRegistrations) {
            val filtered = users.filter {
                query.isBlank() || it.displayName.contains(query, true) ||
                    it.freeFireName.contains(query, true) || it.freeFireUid.contains(query, true) ||
                    it.email.contains(query, true)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.userId }) { u ->
                    VentaSurfaceCard(borderColor = if (u.suspended) DangerRed else CardBorder) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${u.displayName} (${u.role})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("FF: ${u.freeFireName.ifBlank { "Not set" }} • UID: ${u.freeFireUid.ifBlank { "-" }}", style = MaterialTheme.typography.bodyMedium, color = VentaGold)
                                Text(u.email, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            }
                            if (canManage && u.role != "OWNER") {
                                OutlinedButton(
                                    onClick = { adminVm.toggleUserSuspended(u) },
                                    border = BorderStroke(1.dp, if (u.suspended) SuccessGreen else DangerRed)
                                ) {
                                    Icon(
                                        if (u.suspended) Icons.Default.CheckCircle else Icons.Default.Block,
                                        contentDescription = null,
                                        tint = if (u.suspended) SuccessGreen else DangerRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (u.suspended) "Restore" else "Suspend", color = if (u.suspended) SuccessGreen else DangerRed)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val filteredRegs = registrations.filter {
                query.isBlank() || it.tournamentTitle.contains(query, true) ||
                    it.freeFireName.contains(query, true) || (it.teamName ?: "").contains(query, true)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredRegs, key = { it.id }) { reg ->
                    VentaSurfaceCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${reg.tournamentTitle} • Slot #${reg.slotNumber}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            StatusBadge(reg.status)
                        }
                        Text(reg.teamName ?: "${reg.freeFireName} (${reg.freeFireUid})", style = MaterialTheme.typography.bodyMedium, color = VentaGold)
                        if (canManage) {
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { adminVm.updateRegistrationStatus(reg, RegistrationStatus.CHECKED_IN) }) {
                                    Text("Check-In")
                                }
                                OutlinedButton(onClick = { adminVm.updateRegistrationStatus(reg, RegistrationStatus.DISQUALIFIED) }) {
                                    Text("Disqualify", color = DangerRed)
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
private fun OwnerMatchesTab(
    tournaments: List<Tournament>,
    matches: List<MatchSchedule>,
    canManage: Boolean,
    isBusy: Boolean,
    adminVm: VentaAdminViewModel
) {
    var showMatchDialog by remember { mutableStateOf(false) }
    var editingMatch by remember { mutableStateOf<MatchSchedule?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (canManage && tournaments.isNotEmpty()) {
            VentaPrimaryButton(
                text = "CREATE MATCH & ROOM CREDENTIALS",
                icon = Icons.Default.Key,
                onClick = { editingMatch = null; showMatchDialog = true },
                modifier = Modifier.fillMaxWidth(),
                testTag = "owner_create_match_btn"
            )
            Spacer(Modifier.height(12.dp))
        } else if (tournaments.isEmpty()) {
            EsportsEmptyState("Create a Tournament First", "Matches and Room IDs attach to an active tournament.")
            return
        }

        if (matches.isEmpty()) {
            EsportsEmptyState("No Matches Scheduled", "Add a match schedule and configure its protected Room ID & Password.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(matches, key = { it.id }) { m ->
                    VentaSurfaceCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.tournamentTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${m.roundName} (#${m.matchNumber}) • ${m.mapName}", style = MaterialTheme.typography.bodyMedium, color = VentaGold)
                            }
                            StatusBadge(m.status)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text("Start: ${formatTimestampMillis(m.scheduledTimeMillis)}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("Room Release: ${formatTimestampMillis(m.roomReleaseTimeMillis)} • Configured: ${m.roomConfigured}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        if (canManage) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(onClick = { editingMatch = m; showMatchDialog = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Edit Schedule & Room Credentials")
                                }
                                IconButton(
                                    onClick = { adminVm.deleteMatch(m.id, m.roundName) },
                                    modifier = Modifier.testTag("delete_match_${m.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Match", tint = DangerRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMatchDialog && tournaments.isNotEmpty()) {
        MatchAndRoomEditorDialog(
            tournaments = tournaments,
            existing = editingMatch,
            isBusy = isBusy,
            onDismiss = { showMatchDialog = false },
            onSave = { tour, matchNo, roundName, mapName, releaseNow, status, instructions, roomId, roomPass, notify ->
                val now = System.currentTimeMillis()
                val schedMillis = now + 1800_000L
                val releaseMillis = if (releaseNow) now - 5_000L else now + 900_000L
                adminVm.saveMatchAndRoom(
                    existingMatchId = editingMatch?.id,
                    tournament = tour,
                    matchNumber = matchNo,
                    roundName = roundName,
                    mapName = mapName,
                    scheduledTimeMillis = schedMillis,
                    roomReleaseTimeMillis = releaseMillis,
                    status = status,
                    instructions = instructions,
                    roomId = roomId,
                    roomPassword = roomPass,
                    notifyPlayers = notify,
                    onDone = { showMatchDialog = false }
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MatchAndRoomEditorDialog(
    tournaments: List<Tournament>,
    existing: MatchSchedule?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        tour: Tournament, matchNo: Long, roundName: String, mapName: String,
        releaseNow: Boolean, status: MatchStatus, instructions: String,
        roomId: String, roomPass: String, notify: Boolean
    ) -> Unit
) {
    var selectedTour by remember {
        mutableStateOf(tournaments.firstOrNull { it.id == existing?.tournamentId } ?: tournaments.first())
    }
    var tourExpanded by remember { mutableStateOf(false) }
    var matchNo by remember { mutableStateOf((existing?.matchNumber ?: 1L).toString()) }
    var roundName by remember { mutableStateOf(existing?.roundName ?: "Finals Match 1") }
    var mapName by remember { mutableStateOf(existing?.mapName ?: selectedTour.mapName) }
    var roomId by remember { mutableStateOf("") }
    var roomPass by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf(existing?.instructions ?: "Join 10 mins early in your assigned slot.") }
    var releaseNow by remember { mutableStateOf(existing?.statusEnum == MatchStatus.ROOM_LIVE) }
    var status by remember { mutableStateOf(existing?.statusEnum ?: MatchStatus.UPCOMING) }
    var notify by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        title = { Text("Match & Protected Room Setup", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(expanded = tourExpanded, onExpandedChange = { tourExpanded = !tourExpanded }) {
                    OutlinedTextField(
                        value = selectedTour.title,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Tournament") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tourExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = tourExpanded, onDismissRequest = { tourExpanded = false }) {
                        tournaments.forEach { t ->
                            DropdownMenuItem(text = { Text(t.title) }, onClick = {
                                selectedTour = t
                                mapName = t.mapName
                                tourExpanded = false
                            })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = matchNo, onValueChange = { matchNo = it.filter { c -> c.isDigit() } }, label = { Text("Match #") }, modifier = Modifier.weight(0.35f), singleLine = true)
                    OutlinedTextField(value = roundName, onValueChange = { roundName = it }, label = { Text("Round Name") }, modifier = Modifier.weight(0.65f), singleLine = true)
                }
                OutlinedTextField(value = mapName, onValueChange = { mapName = it }, label = { Text("Map") }, singleLine = true)
                OutlinedTextField(value = roomId, onValueChange = { roomId = it }, label = { Text("Room ID (Protected)") }, singleLine = true)
                OutlinedTextField(value = roomPass, onValueChange = { roomPass = it }, label = { Text("Room Password (Protected)") }, singleLine = true)
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Match Instructions") }, minLines = 2)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Release Room Credentials Now", color = TextPrimary)
                    Switch(checked = releaseNow, onCheckedChange = {
                        releaseNow = it
                        status = if (it) MatchStatus.ROOM_LIVE else MatchStatus.UPCOMING
                    })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Notify Registered Players", color = TextPrimary)
                    Switch(checked = notify, onCheckedChange = { notify = it })
                }
            }
        },
        confirmButton = {
            VentaPrimaryButton(
                text = "SAVE MATCH",
                isLoading = isBusy,
                onClick = {
                    onSave(
                        selectedTour,
                        (matchNo.toLongOrNull() ?: 1L).coerceIn(1L, 50L),
                        roundName, mapName, releaseNow, status, instructions, roomId, roomPass, notify
                    )
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}
