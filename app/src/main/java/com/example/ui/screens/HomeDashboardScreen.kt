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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.MatchResult
import com.example.data.model.MatchSchedule
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.UserProfile
import com.example.ui.components.EsportsEmptyState
import com.example.ui.components.EsportsErrorState
import com.example.ui.components.EsportsLoadingState
import com.example.ui.components.ModeBadge
import com.example.ui.components.StatPill
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.components.TournamentCard
import com.example.ui.components.VentaPrimaryButton
import com.example.ui.components.VentaSurfaceCard
import com.example.ui.components.bannerDrawableRes
import com.example.ui.components.formatTimestampMillis
import com.example.ui.theme.CardBorder
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VentaGold
import com.example.ui.theme.VentaOrange
import com.example.ui.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    profileState: UiState<UserProfile?>,
    tournamentsState: UiState<List<Tournament>>,
    registrationsState: UiState<List<Registration>>,
    announcementsState: UiState<List<Announcement>>,
    matchesState: UiState<List<MatchSchedule>>,
    notificationsState: UiState<List<AppNotification>>,
    readIds: Set<String>,
    hasStaffAccess: Boolean,
    onOpenTournament: (Tournament) -> Unit,
    onOpenAllTournaments: () -> Unit,
    onOpenMyTournaments: () -> Unit,
    onOpenMatch: (MatchSchedule) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfileEdit: () -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    resultsState: UiState<List<MatchResult>> = UiState.Success(emptyList()),
    onOpenLeaderboard: () -> Unit = {}
) {
    var selectedModeFilter by remember { mutableStateOf<TournamentMode?>(null) }
    var selectedStatusFilter by remember { mutableStateOf<String?>(null) }

    val profile = (profileState as? UiState.Success)?.data
    val tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val registrations = (registrationsState as? UiState.Success)?.data.orEmpty()
    val announcements = (announcementsState as? UiState.Success)?.data.orEmpty()
    val matches = (matchesState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val latestResults = (resultsState as? UiState.Success)?.data.orEmpty()

    val registeredTourIds = remember(registrations) {
        registrations.filter { it.statusEnum != RegistrationStatus.CANCELLED }
            .map { it.tournamentId }.toSet()
    }
    val unreadCount = remember(notifications, readIds) {
        notifications.count { it.id !in readIds }
    }
    val filteredTournaments = remember(tournaments, selectedModeFilter, selectedStatusFilter) {
        tournaments.filter { tour ->
            (selectedModeFilter == null || tour.modeEnum == selectedModeFilter) &&
                (selectedStatusFilter == null || tour.status.equals(selectedStatusFilter, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                color = SlateSurface.copy(alpha = 0.72f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_venta_logo),
                            contentDescription = "VENTA ESPORTS",
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "VENTA ESPORTS",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = profile?.freeFireName?.takeIf { it.isNotBlank() }
                                    ?.let { "FF IGN: $it" }
                                    ?: "Free Fire Arena • Ready to Drop",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VentaGold
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (hasStaffAccess) {
                            IconButton(
                                onClick = onOpenOwnerDashboard,
                                modifier = Modifier.testTag("home_owner_console_btn")
                            ) {
                                Icon(
                                    Icons.Default.AdminPanelSettings,
                                    contentDescription = "Owner Console",
                                    tint = VentaGold
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenNotifications,
                            modifier = Modifier.testTag("home_notifications_btn")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadCount > 0) {
                                        Badge(containerColor = VentaOrange, contentColor = ObsidianBg) {
                                            Text(unreadCount.coerceAtMost(99).toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = "Notifications",
                                    tint = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (profile != null && (profile.freeFireName.isBlank() || profile.freeFireUid.isBlank())) {
            item {
                VentaSurfaceCard(
                    borderColor = VentaGold.copy(alpha = 0.65f),
                    backgroundColor = ElevatedSurface,
                    onClick = onOpenProfileEdit
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PersonPin, contentDescription = null, tint = VentaGold, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Link Your Free Fire UID",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Add your Free Fire IGN & numeric UID to unlock Solo, Duo, and Squad registration.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        if (profile != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatPill("ACTIVE CUPS", registeredTourIds.size.toString(), VentaOrange, Modifier.weight(1f))
                    StatPill("KILLS", profile.totalKills.toString(), VentaGold, Modifier.weight(1f))
                    StatPill("BOOYAHS", profile.wins.toString(), Color(0xFF22C55E), Modifier.weight(1f))
                    StatPill("POINTS", profile.totalPoints.toString(), Color(0xFF06B6D4), Modifier.weight(1f))
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val quickLinks = listOf(
                    "Browse Cups" to onOpenAllTournaments,
                    "My Registrations (${registeredTourIds.size})" to onOpenMyTournaments,
                    "Rankings" to onOpenLeaderboard,
                    "FF Profile" to onOpenProfileEdit
                )
                items(quickLinks) { (label, action) ->
                    Surface(
                        onClick = action,
                        color = ElevatedSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        val featured = tournaments.firstOrNull()
        if (featured != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTournament(featured) }
                        .testTag("featured_tournament_hero"),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, VentaOrange.copy(alpha = 0.6f)),
                    color = SlateSurface
                ) {
                    Box(modifier = Modifier.height(224.dp)) {
                        Image(
                            painter = painterResource(id = bannerDrawableRes(featured.bannerKey)),
                            contentDescription = featured.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            ObsidianBg.copy(alpha = 0.25f),
                                            ObsidianBg.copy(alpha = 0.94f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    color = VentaOrange,
                                    shape = RoundedCornerShape(99.dp)
                                ) {
                                    Text(
                                        text = "FEATURED FREE FIRE CUP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ObsidianBg,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                                ModeBadge(featured.modeEnum)
                            }
                            Column {
                                Text(
                                    text = featured.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = VentaGold, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "${featured.prizePoolText} • ${featured.filledSlots}/${featured.maxSlots} slots",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = VentaGold,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        color = VentaOrange,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "JOIN →",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ObsidianBg,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (announcements.isNotEmpty()) {
            item {
                TacticalSectionHeader(title = "ARENA ANNOUNCEMENTS", accent = VentaGold)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(announcements.take(5), key = { it.id }) { ann ->
                        VentaSurfaceCard(
                            modifier = Modifier.width(276.dp),
                            borderColor = if (ann.pinned) VentaOrange.copy(alpha = 0.55f) else CardBorder
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Campaign, contentDescription = null, tint = VentaOrange, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = ann.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VentaGold
                                )
                            }
                            ann.calendarDateMillis?.let { dateMillis ->
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "CALENDAR • " + SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(dateMillis)),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VentaGold
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = ann.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = ann.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        val myUpcomingMatches = matches.filter { it.tournamentId in registeredTourIds }
        if (myUpcomingMatches.isNotEmpty()) {
            item {
                TacticalSectionHeader(
                    title = "MY NEXT MATCH",
                    accent = VentaOrange,
                    actionLabel = "My Entries",
                    onAction = onOpenMyTournaments
                )
                val nextMatch = myUpcomingMatches.first()
                VentaSurfaceCard(
                    borderColor = VentaOrange.copy(alpha = 0.5f),
                    onClick = { onOpenMatch(nextMatch) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(nextMatch.tournamentTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "${nextMatch.roundName} • ${nextMatch.mapName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VentaGold
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Schedule, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(formatTimestampMillis(nextMatch.scheduledTimeMillis), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        VentaPrimaryButton(
                            text = "ROOM",
                            onClick = { onOpenMatch(nextMatch) },
                            testTag = "home_open_room_btn"
                        )
                    }
                }
            }
        }

        item {
            TacticalSectionHeader(
                title = "FREE FIRE TOURNAMENTS",
                accent = VentaOrange,
                actionLabel = "View All",
                onAction = onOpenAllTournaments
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val modes = listOf<TournamentMode?>(null, TournamentMode.SOLO, TournamentMode.DUO, TournamentMode.SQUAD)
                items(modes) { mode ->
                    FilterChip(
                        selected = selectedModeFilter == mode,
                        onClick = { selectedModeFilter = mode },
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
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val statuses = listOf(null to "ALL STATUS", "OPEN" to "OPEN", "LIVE" to "LIVE", "UPCOMING" to "UPCOMING", "COMPLETED" to "COMPLETED")
                items(statuses) { (statusVal, label) ->
                    FilterChip(
                        selected = selectedStatusFilter == statusVal,
                        onClick = { selectedStatusFilter = statusVal },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VentaGold,
                            selectedLabelColor = ObsidianBg,
                            containerColor = SlateSurface,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        when (tournamentsState) {
            is UiState.Loading -> item { EsportsLoadingState("Loading Free Fire tournaments...") }
            is UiState.Error -> item { EsportsErrorState(tournamentsState.message) }
            is UiState.Success -> {
                if (filteredTournaments.isEmpty()) {
                    item {
                        EsportsEmptyState(
                            title = "No Matching Tournaments",
                            subtitle = if (hasStaffAccess) {
                                "Open the Owner Console to publish your first Free Fire Solo, Duo, or Squad tournament, or clear active filters."
                            } else {
                                "Try clearing filters or check back soon for new Free Fire tournaments."
                            },
                            icon = Icons.Default.SportsEsports
                        )
                    }
                } else {
                    items(filteredTournaments.take(6), key = { it.id }) { tournament ->
                        TournamentCard(
                            tournament = tournament,
                            alreadyRegistered = tournament.id in registeredTourIds,
                            onClick = { onOpenTournament(tournament) }
                        )
                    }
                }
            }
        }

        if (latestResults.isNotEmpty()) {
            item {
                TacticalSectionHeader(
                    title = "LATEST MATCH RESULTS",
                    accent = VentaGold,
                    actionLabel = "Full Table",
                    onAction = onOpenLeaderboard
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(latestResults.take(5), key = { it.id }) { res ->
                        VentaSurfaceCard(
                            modifier = Modifier.width(248.dp),
                            borderColor = if (res.booyah) VentaGold.copy(alpha = 0.65f) else CardBorder,
                            onClick = onOpenLeaderboard
                        ) {
                            Text(res.tournamentTitle, style = MaterialTheme.typography.labelSmall, color = VentaGold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text(res.participantName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${res.totalPoints} pts • ${res.kills} kills • #${res.placement}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (res.booyah) VentaOrange else TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
