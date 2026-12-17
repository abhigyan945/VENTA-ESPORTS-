package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MatchResult
import com.example.data.model.MatchSchedule
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.TournamentMode
import com.example.ui.components.EsportsEmptyState
import com.example.ui.components.EsportsErrorState
import com.example.ui.components.EsportsLoadingState
import com.example.ui.components.ModeBadge
import com.example.ui.components.StatusBadge
import com.example.ui.components.VentaPrimaryButton
import com.example.ui.components.VentaSurfaceCard
import com.example.ui.components.formatRemaining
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
import com.example.ui.viewmodel.RoomFetchState
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchDetailsScreen(
    match: MatchSchedule,
    registration: Registration?,
    roomFetchState: RoomFetchState,
    onBack: () -> Unit,
    onUnlockRoom: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(match.id) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val isEligible = registration != null && registration.statusEnum in setOf(
        RegistrationStatus.CONFIRMED,
        RegistrationStatus.CHECKED_IN
    )
    val releaseReached = nowMillis >= match.roomReleaseTimeMillis

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        TopAppBar(
            title = { Text("MATCH & ROOM DETAILS", style = MaterialTheme.typography.titleLarge) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("match_back_btn")) {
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            VentaSurfaceCard(borderColor = VentaOrange.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModeBadge(match.modeEnum)
                    StatusBadge(match.status)
                }
                Spacer(Modifier.height(10.dp))
                Text(match.tournamentTitle, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("${match.roundName} • Match #${match.matchNumber} • ${match.mapName}",
                    style = MaterialTheme.typography.bodyMedium, color = VentaGold)
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Start: ${formatTimestampMillis(match.scheduledTimeMillis)}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Key, contentDescription = null, tint = VentaOrange, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Room Release: ${formatTimestampMillis(match.roomReleaseTimeMillis)} (${formatRemaining(match.roomReleaseTimeMillis, nowMillis)})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (releaseReached) SuccessGreen else VentaGold
                    )
                }
            }

            // Protected Room Vault
            VentaSurfaceCard(
                borderColor = when (roomFetchState) {
                    is RoomFetchState.Unlocked -> SuccessGreen.copy(alpha = 0.7f)
                    is RoomFetchState.LockedOrDenied -> DangerRed.copy(alpha = 0.5f)
                    else -> VentaGold.copy(alpha = 0.45f)
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (roomFetchState is RoomFetchState.Unlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (roomFetchState is RoomFetchState.Unlocked) SuccessGreen else VentaGold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("PROTECTED ROOM CREDENTIALS", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(8.dp))

                if (!isEligible) {
                    Text(
                        text = "Access Denied: Only players with a confirmed registration in this tournament can unlock Room ID and Password.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DangerRed
                    )
                } else {
                    Text(
                        text = "Slot #${registration.slotNumber} • ${registration.teamName ?: registration.freeFireName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SuccessGreen
                    )
                    Spacer(Modifier.height(8.dp))

                    when (roomFetchState) {
                        is RoomFetchState.Unlocked -> {
                            CredentialRow(
                                label = "ROOM ID",
                                value = roomFetchState.credential.roomId,
                                onCopy = { clipboard.setText(AnnotatedString(roomFetchState.credential.roomId)) }
                            )
                            Spacer(Modifier.height(8.dp))
                            CredentialRow(
                                label = "PASSWORD",
                                value = roomFetchState.credential.roomPassword,
                                onCopy = { clipboard.setText(AnnotatedString(roomFetchState.credential.roomPassword)) }
                            )
                            if (roomFetchState.credential.instructions.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Match Brief: ${roomFetchState.credential.instructions}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }

                        is RoomFetchState.Loading -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = VentaOrange, strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text("Verifying eligibility & release time...", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }

                        is RoomFetchState.LockedOrDenied -> {
                            Text(roomFetchState.reason, style = MaterialTheme.typography.bodyMedium, color = DangerRed)
                            Spacer(Modifier.height(10.dp))
                            VentaPrimaryButton(
                                text = "RETRY UNLOCK",
                                onClick = onUnlockRoom,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "retry_unlock_room_btn"
                            )
                        }

                        RoomFetchState.Idle -> {
                            Text(
                                text = if (releaseReached) {
                                    "Release time reached! Tap below to fetch Room ID & Password."
                                } else {
                                    "Room credentials unlock automatically in ${formatRemaining(match.roomReleaseTimeMillis, nowMillis)}."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            VentaPrimaryButton(
                                text = if (releaseReached) "UNLOCK ROOM ID & PASSWORD" else "CHECK ROOM STATUS",
                                onClick = onUnlockRoom,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "unlock_room_btn"
                            )
                        }
                    }
                }
            }

            VentaSurfaceCard {
                Text("MATCH INSTRUCTIONS", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = match.instructions.ifBlank {
                        "Join the Free Fire custom room 10 minutes before match start. Stay in your assigned slot number."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun CredentialRow(label: String, value: String, onCopy: () -> Unit) {
    Surface(
        color = ElevatedSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text(value, style = MaterialTheme.typography.titleLarge, fontFamily = JetBrainsMonoFontFamily, color = VentaGold)
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Copy $label", tint = VentaOrange)
            }
        }
    }
}

@Composable
fun LeaderboardScreen(resultsState: UiState<List<MatchResult>>) {
    val modes = listOf(TournamentMode.SOLO, TournamentMode.DUO, TournamentMode.SQUAD)
    var selectedTab by remember { mutableIntStateOf(0) }
    val activeMode = modes[selectedTab]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text("LEADERBOARDS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        Text("Official Free Fire Standings by Mode", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.height(10.dp))

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SlateSurface,
            contentColor = VentaOrange,
            indicator = { positions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                    color = VentaOrange
                )
            }
        ) {
            modes.forEachIndexed { idx, mode ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(mode.label, style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("leaderboard_tab_${mode.label.lowercase()}")
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        when (resultsState) {
            is UiState.Loading -> EsportsLoadingState("Loading official rankings...")
            is UiState.Error -> EsportsErrorState(resultsState.message)
            is UiState.Success -> {
                // Aggregate by participantId within the selected mode
                val aggregated = remember(resultsState.data, activeMode) {
                    resultsState.data
                        .filter { it.modeEnum == activeMode }
                        .groupBy { it.participantId }
                        .map { (_, rows) ->
                            val first = rows.first()
                            first.copy(
                                kills = rows.sumOf { it.kills },
                                placementPoints = rows.sumOf { it.placementPoints },
                                killPoints = rows.sumOf { it.killPoints },
                                totalPoints = rows.sumOf { it.totalPoints },
                                booyah = rows.any { it.booyah }
                            )
                        }
                        .sortedWith(
                            compareByDescending<MatchResult> { it.totalPoints }
                                .thenByDescending { it.kills }
                        )
                }

                if (aggregated.isEmpty()) {
                    EsportsEmptyState(
                        title = "No ${activeMode.label} Results Published Yet",
                        subtitle = "Official standings appear here once the organizer publishes match results.",
                        icon = Icons.Default.EmojiEvents
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        itemsIndexed(aggregated, key = { _, item -> item.participantId }) { index, row ->
                            val rank = index + 1
                            val rankColor = when (rank) {
                                1 -> VentaGold
                                2 -> Color(0xFFD1D5DB)
                                3 -> Color(0xFFCD7F32)
                                else -> TextSecondary
                            }
                            VentaSurfaceCard(
                                borderColor = if (rank <= 3) rankColor.copy(alpha = 0.65f) else CardBorder
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(rankColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "#$rank",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = rankColor
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = row.participantName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (row.booyah) {
                                                Spacer(Modifier.width(6.dp))
                                                Surface(
                                                    color = VentaGold.copy(alpha = 0.18f),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "BOOYAH",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = VentaGold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "Kills: ${row.kills} (${row.killPoints} pts) • Place: ${row.placementPoints} pts",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${row.totalPoints}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            color = VentaOrange
                                        )
                                        Text("PTS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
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
