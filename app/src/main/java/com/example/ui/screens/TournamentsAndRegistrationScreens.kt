package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MatchSchedule
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.Team
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.UserProfile
import com.example.ui.components.EsportsEmptyState
import com.example.ui.components.EsportsErrorState
import com.example.ui.components.EsportsLoadingState
import com.example.ui.components.ModeBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.TournamentCard
import com.example.ui.components.VentaPrimaryButton
import com.example.ui.components.VentaSurfaceCard
import com.example.ui.components.bannerDrawableRes
import com.example.ui.components.formatTimestampMillis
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

@Composable
fun TournamentListingScreen(
    tournamentsState: UiState<List<Tournament>>,
    registrationsState: UiState<List<Registration>>,
    onOpenTournament: (Tournament) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf<TournamentMode?>(null) }

    val registrations = (registrationsState as? UiState.Success)?.data.orEmpty()
    val registeredIds = remember(registrations) {
        registrations.filter { it.statusEnum != RegistrationStatus.CANCELLED }.map { it.tournamentId }.toSet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("FREE FIRE TOURNAMENTS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Text("Solo, Duo & Squad Competitions", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search tournament or map (Bermuda, Purgatory...)") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VentaOrange) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tournament_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = VentaOrange,
                unfocusedBorderColor = CardBorder,
                focusedContainerColor = SlateSurface,
                unfocusedContainerColor = SlateSurface
            )
        )
        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val modes = listOf<TournamentMode?>(null, TournamentMode.SOLO, TournamentMode.DUO, TournamentMode.SQUAD)
            items(modes) { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode },
                    label = { Text(mode?.label ?: "ALL") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VentaOrange,
                        selectedLabelColor = ObsidianBg,
                        containerColor = SlateSurface,
                        labelColor = TextSecondary
                    )
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        when (tournamentsState) {
            is UiState.Loading -> EsportsLoadingState("Loading tournaments...")
            is UiState.Error -> EsportsErrorState(tournamentsState.message)
            is UiState.Success -> {
                val filtered = tournamentsState.data.filter { tour ->
                    (selectedMode == null || tour.modeEnum == selectedMode) &&
                        (searchQuery.isBlank() ||
                            tour.title.contains(searchQuery, ignoreCase = true) ||
                            tour.mapName.contains(searchQuery, ignoreCase = true))
                }
                if (filtered.isEmpty()) {
                    EsportsEmptyState(
                        title = "No Matching Tournaments",
                        subtitle = "Try clearing filters or check back for new Free Fire events."
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filtered, key = { it.id }) { tour ->
                            TournamentCard(
                                tournament = tour,
                                alreadyRegistered = tour.id in registeredIds,
                                onClick = { onOpenTournament(tour) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentDetailsScreen(
    tournament: Tournament,
    myRegistration: Registration?,
    matches: List<MatchSchedule>,
    onBack: () -> Unit,
    onRegisterClick: () -> Unit,
    onOpenMatch: (MatchSchedule) -> Unit
) {
    val tourMatches = remember(matches, tournament.id) {
        matches.filter { it.tournamentId == tournament.id }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TopAppBar(
            title = { Text("TOURNAMENT DETAILS", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("details_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg, titleContentColor = TextPrimary)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
            ) {
                Image(
                    painter = painterResource(id = bannerDrawableRes(tournament.bannerKey)),
                    contentDescription = tournament.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.94f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModeBadge(tournament.modeEnum)
                        StatusBadge(tournament.status)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(tournament.title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Free Fire • Map: ${tournament.mapName}", style = MaterialTheme.typography.bodyMedium, color = VentaGold)
                }
            }

            VentaSurfaceCard(borderColor = VentaGold.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = VentaGold)
                    Spacer(Modifier.width(8.dp))
                    Text("PRIZE & SCORING", style = MaterialTheme.typography.titleMedium, color = VentaGold)
                }
                Spacer(Modifier.height(8.dp))
                Text("Total Prize Pool: ${tournament.prizePoolText}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                if (!tournament.prizeFirst.isNullOrBlank()) {
                    Text("1st: ${tournament.prizeFirst} • 2nd: ${tournament.prizeSecond ?: "-"} • 3rd: ${tournament.prizeThird ?: "-"}",
                        style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Scoring: ${tournament.killPoints} pts/kill • Booyah +${tournament.booyahBonus} • Top 3 +${tournament.topThreeBonus}",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentaOrange
                )
            }

            VentaSurfaceCard {
                Text("SCHEDULE & SLOTS", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                DetailRow("Match Start", formatTimestampMillis(tournament.startTimeMillis))
                DetailRow("Reg. Deadline", formatTimestampMillis(tournament.registrationDeadlineMillis))
                DetailRow("Entry Type", if (tournament.entryType == "FREE") "FREE ENTRY" else "Paid Disabled")
                DetailRow("Slots", "${tournament.filledSlots} / ${tournament.maxSlots} filled")
            }

            VentaSurfaceCard {
                Text("TOURNAMENT RULES", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tournament.rulesText.ifBlank {
                        "1. Mobile devices only — no emulators or third-party scripts.\n2. Join room 10 minutes prior using assigned slot.\n3. Organizer decisions are final."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            if (tourMatches.isNotEmpty()) {
                Text("MATCH SCHEDULE & ROOM ACCESS", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                tourMatches.forEach { m ->
                    VentaSurfaceCard(onClick = { onOpenMatch(m) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${m.roundName} (#${m.matchNumber})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(formatTimestampMillis(m.scheduledTimeMillis), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            StatusBadge(m.status)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }

        Surface(
            color = SlateSurface,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                if (myRegistration != null && myRegistration.statusEnum != RegistrationStatus.CANCELLED) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Verified, contentDescription = null, tint = SuccessGreen)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Slot #${myRegistration.slotNumber} Confirmed", style = MaterialTheme.typography.titleMedium, color = SuccessGreen)
                                Text(myRegistration.teamName ?: myRegistration.freeFireName, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        if (tourMatches.isNotEmpty()) {
                            VentaPrimaryButton(
                                text = "VIEW ROOM",
                                onClick = { onOpenMatch(tourMatches.first()) },
                                testTag = "details_view_room_btn"
                            )
                        }
                    }
                } else {
                    val canRegister = tournament.statusEnum == TournamentStatus.OPEN &&
                        tournament.filledSlots < tournament.maxSlots
                    VentaPrimaryButton(
                        text = if (canRegister) "JOIN FREE (${tournament.mode})" else "REGISTRATION ${tournament.status}",
                        onClick = onRegisterClick,
                        enabled = canRegister,
                        modifier = Modifier.fillMaxWidth(),
                        icon = Icons.Default.SportsEsports,
                        testTag = "details_register_btn"
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentRegistrationScreen(
    tournament: Tournament,
    profile: UserProfile?,
    teams: List<Team>,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onCreateTeam: (name: String, tag: String, mode: TournamentMode) -> Unit,
    onJoinTeam: (code: String) -> Unit,
    onConfirmRegister: (team: Team?) -> Unit,
    onGoProfile: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val mode = tournament.modeEnum
    val eligibleTeams = remember(teams, mode) {
        teams.filter { it.modeEnum == mode }
    }
    var selectedTeamId by remember(eligibleTeams) {
        mutableStateOf(eligibleTeams.firstOrNull()?.id)
    }
    var showCreateTeam by remember { mutableStateOf(false) }
    var showJoinTeam by remember { mutableStateOf(false) }
    var teamNameInput by remember { mutableStateOf("") }
    var teamTagInput by remember { mutableStateOf("") }
    var inviteCodeInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TopAppBar(
            title = { Text("FREE REGISTRATION • ${mode.label}", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("reg_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg, titleContentColor = TextPrimary)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            VentaSurfaceCard(borderColor = VentaOrange.copy(alpha = 0.5f)) {
                Text(tournament.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Free Fire (${tournament.mapName}) • Entry: FREE • Slots: ${tournament.filledSlots}/${tournament.maxSlots}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VentaGold
                )
            }

            if (profile == null || profile.freeFireName.isBlank() || profile.freeFireUid.isBlank()) {
                VentaSurfaceCard(borderColor = DangerRed.copy(alpha = 0.6f)) {
                    Text("Free Fire Profile Required", style = MaterialTheme.typography.titleMedium, color = DangerRed)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "You must enter your Free Fire IGN and numeric UID before registering.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    VentaPrimaryButton(
                        text = "SET FREE FIRE UID",
                        onClick = onGoProfile,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                VentaSurfaceCard {
                    Text("PLAYER VALIDATION", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    DetailRow("Player Name", profile.displayName)
                    DetailRow("Free Fire IGN", profile.freeFireName)
                    DetailRow("Free Fire UID", profile.freeFireUid)
                    DetailRow("Account Status", if (profile.suspended) "SUSPENDED" else "VERIFIED")
                }

                if (mode != TournamentMode.SOLO) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${mode.label} TEAM (${mode.teamSize} PLAYERS REQUIRED)",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = { showCreateTeam = true }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Create")
                            }
                            TextButton(onClick = { showJoinTeam = true }) {
                                Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Join Code")
                            }
                        }
                    }

                    if (eligibleTeams.isEmpty()) {
                        EsportsEmptyState(
                            title = "No ${mode.label} Team Yet",
                            subtitle = "Create a ${mode.label} team and share the 6-character invite code with your teammates, or join an existing team with a code."
                        )
                    } else {
                        eligibleTeams.forEach { team ->
                            val isSelected = team.id == selectedTeamId
                            val rosterFull = team.memberUids.size == mode.teamSize
                            VentaSurfaceCard(
                                borderColor = if (isSelected) VentaOrange else CardBorder,
                                onClick = { selectedTeamId = team.id }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { selectedTeamId = team.id },
                                            colors = RadioButtonDefaults.colors(selectedColor = VentaOrange)
                                        )
                                        Column {
                                            Text("[${team.tag}] ${team.teamName}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text(
                                                "Roster: ${team.memberUids.size}/${mode.teamSize} • Code: ${team.inviteCode}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (rosterFull) SuccessGreen else VentaGold
                                            )
                                        }
                                    }
                                    IconButton(onClick = { clipboard.setText(AnnotatedString(team.inviteCode)) }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy invite code", tint = TextSecondary)
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                team.memberNames.forEachIndexed { idx, memberName ->
                                    val ffUid = team.memberFfUids.getOrElse(idx) { "" }
                                    Text("• $memberName (UID: $ffUid)", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                            }
                        }
                    }
                }

                // Future Paid Registration architectural notice
                VentaSurfaceCard(backgroundColor = ElevatedSurface) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Free Entry Active • Paid Gateways Disabled", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text(
                                "This registration is 100% free and secured via an atomic Firestore transaction.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }

                val selectedTeam = eligibleTeams.firstOrNull { it.id == selectedTeamId }
                val teamReady = mode == TournamentMode.SOLO ||
                    (selectedTeam != null && selectedTeam.memberUids.size == mode.teamSize && selectedTeam.leaderUid == profile.userId)

                VentaPrimaryButton(
                    text = if (mode == TournamentMode.SOLO) "CONFIRM FREE SOLO REGISTRATION" else "REGISTER ${mode.label} TEAM",
                    onClick = { onConfirmRegister(selectedTeam) },
                    enabled = !profile.suspended && teamReady,
                    isLoading = isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                    icon = Icons.Default.CheckCircle,
                    testTag = "confirm_registration_btn"
                )
            }
        }
    }

    if (showCreateTeam) {
        AlertDialog(
            onDismissRequest = { showCreateTeam = false },
            containerColor = SlateSurface,
            title = { Text("Create ${mode.label} Team", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = teamNameInput,
                        onValueChange = { teamNameInput = it },
                        label = { Text("Team Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = teamTagInput,
                        onValueChange = { teamTagInput = it.take(8) },
                        label = { Text("Clan Tag (2-8 chars)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                VentaPrimaryButton(
                    text = "CREATE",
                    onClick = {
                        onCreateTeam(teamNameInput, teamTagInput, mode)
                        showCreateTeam = false
                        teamNameInput = ""
                        teamTagInput = ""
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateTeam = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (showJoinTeam) {
        AlertDialog(
            onDismissRequest = { showJoinTeam = false },
            containerColor = SlateSurface,
            title = { Text("Join Team by Invite Code", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = inviteCodeInput,
                    onValueChange = { inviteCodeInput = it.uppercase() },
                    label = { Text("6-Char Team Invite Code") },
                    singleLine = true
                )
            },
            confirmButton = {
                VentaPrimaryButton(
                    text = "JOIN",
                    onClick = {
                        onJoinTeam(inviteCodeInput)
                        showJoinTeam = false
                        inviteCodeInput = ""
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showJoinTeam = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }
}

@Composable
fun MyTournamentsScreen(
    registrationsState: UiState<List<Registration>>,
    tournamentsState: UiState<List<Tournament>>,
    matchesState: UiState<List<MatchSchedule>>,
    onOpenTournament: (Tournament) -> Unit,
    onOpenMatch: (MatchSchedule) -> Unit,
    onCancelRegistration: (Registration) -> Unit
) {
    val tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty().associateBy { it.id }
    val matches = (matchesState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("MY TOURNAMENTS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Text("Active Entries, Slot Numbers & Room Links", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.height(12.dp))

        when (registrationsState) {
            is UiState.Loading -> EsportsLoadingState("Loading your entries...")
            is UiState.Error -> EsportsErrorState(registrationsState.message)
            is UiState.Success -> {
                val regs = registrationsState.data
                if (regs.isEmpty()) {
                    EsportsEmptyState(
                        title = "No Tournament Entries Yet",
                        subtitle = "Join a Free Fire Solo, Duo, or Squad cup from the Tournaments tab."
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(regs, key = { it.id }) { reg ->
                            val tour = tournaments[reg.tournamentId]
                            val match = matches.firstOrNull { it.tournamentId == reg.tournamentId }
                            VentaSurfaceCard(
                                borderColor = if (reg.statusEnum == RegistrationStatus.CONFIRMED) SuccessGreen.copy(alpha = 0.45f) else CardBorder,
                                onClick = { if (tour != null) onOpenTournament(tour) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ModeBadge(reg.modeEnum)
                                        Surface(
                                            color = VentaGold.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "SLOT #${reg.slotNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VentaGold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    StatusBadge(reg.status)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(reg.tournamentTitle, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Text(
                                    text = reg.teamName ?: "${reg.freeFireName} (${reg.freeFireUid})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (match != null && reg.statusEnum != RegistrationStatus.CANCELLED) {
                                        VentaPrimaryButton(
                                            text = "MATCH & ROOM",
                                            onClick = { onOpenMatch(match) },
                                            modifier = Modifier.weight(1f),
                                            testTag = "my_reg_room_${reg.id}"
                                        )
                                    }
                                    if (reg.statusEnum == RegistrationStatus.CONFIRMED &&
                                        tour?.statusEnum in setOf(TournamentStatus.OPEN, TournamentStatus.FULL)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onCancelRegistration(reg) },
                                            modifier = Modifier.height(50.dp),
                                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                                        ) {
                                            Text("Leave", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
