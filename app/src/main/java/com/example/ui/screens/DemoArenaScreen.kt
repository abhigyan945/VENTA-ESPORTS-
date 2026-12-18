package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.ui.components.TournamentCard
import com.example.ui.components.VentaSurfaceCard
import com.example.ui.theme.CardBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VentaGold
import com.example.ui.theme.VentaOrange

private data class DemoLeaderboardEntry(
    val rank: Int,
    val ign: String,
    val kills: Int,
    val booyahs: Int,
    val points: Int
)

@Composable
fun DemoArenaScreen(
    onRetryFirebase: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val now = remember { System.currentTimeMillis() }

    val demoTournaments = remember(now) {
        listOf(
            Tournament(
                id = "demo_bermuda_solo",
                title = "Bermuda Clash Open (Demo)",
                mode = TournamentMode.SOLO.name,
                mapName = "Bermuda",
                prizePoolText = "5,000 INR",
                maxSlots = 48L,
                filledSlots = 34L,
                status = "OPEN",
                published = true,
                bannerKey = "bermuda",
                startTimeMillis = now + 3_600_000L,
                registrationDeadlineMillis = now + 1_800_000L
            ),
            Tournament(
                id = "demo_purgatory_duo",
                title = "Purgatory Duo Scrims (Demo)",
                mode = TournamentMode.DUO.name,
                mapName = "Purgatory",
                prizePoolText = "8,000 INR",
                maxSlots = 24L,
                filledSlots = 18L,
                status = "UPCOMING",
                published = true,
                bannerKey = "purgatory",
                startTimeMillis = now + 7_200_000L,
                registrationDeadlineMillis = now + 5_400_000L
            ),
            Tournament(
                id = "demo_clash_squad",
                title = "VENTA Squad Championship (Demo)",
                mode = TournamentMode.SQUAD.name,
                mapName = "Kalahari",
                prizePoolText = "15,000 INR",
                maxSlots = 12L,
                filledSlots = 9L,
                status = "OPEN",
                published = true,
                bannerKey = "clash",
                startTimeMillis = now + 10_800_000L,
                registrationDeadlineMillis = now + 9_000_000L
            )
        )
    }

    val demoStandings = remember {
        listOf(
            DemoLeaderboardEntry(rank = 1, ign = "FF_APEX_IND", kills = 24, booyahs = 3, points = 84),
            DemoLeaderboardEntry(rank = 2, ign = "VENTA_VIPER", kills = 19, booyahs = 2, points = 68),
            DemoLeaderboardEntry(rank = 3, ign = "RUSH_STORM", kills = 15, booyahs = 1, points = 52),
            DemoLeaderboardEntry(rank = 4, ign = "ZERO_BLITZ", kills = 11, booyahs = 1, points = 41)
        )
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SlateSurface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_venta_logo),
                        contentDescription = "VENTA ESPORTS logo",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "VENTA ESPORTS",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "OFFLINE DEMO MODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = VentaGold
                        )
                    }
                }
                OutlinedButton(
                    onClick = onRetryFirebase,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("demo_retry_firebase_btn"),
                    border = BorderStroke(1.dp, VentaOrange),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VentaOrange)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Retry Firebase",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Retry", style = MaterialTheme.typography.labelLarge)
                }
            }

            Surface(
                color = VentaOrange.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, VentaOrange.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("demo_mode_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = VentaGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Firebase Configuration Unavailable — Demo Preview Active",
                            style = MaterialTheme.typography.titleSmall,
                            color = VentaGold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Firebase config (google-services.json / FirebaseApp) was not detected on this build. Explore sample Free Fire tournaments and rankings safely offline, or configure Firebase and tap Retry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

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
                    onClick = { selectedTab = 0 },
                    text = { Text("Tournaments", style = MaterialTheme.typography.labelLarge) },
                    icon = { Icon(Icons.Default.SportsEsports, contentDescription = null) },
                    modifier = Modifier.testTag("demo_tab_tournaments")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Rankings", style = MaterialTheme.typography.labelLarge) },
                    icon = { Icon(Icons.Default.EmojiEvents, contentDescription = null) },
                    modifier = Modifier.testTag("demo_tab_rankings")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Setup Info", style = MaterialTheme.typography.labelLarge) },
                    icon = { Icon(Icons.Default.Schedule, contentDescription = null) },
                    modifier = Modifier.testTag("demo_tab_setup")
                )
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(demoTournaments, key = { it.id }) { tournament ->
                            TournamentCard(
                                tournament = tournament,
                                alreadyRegistered = false,
                                onClick = { selectedTab = 2 }
                            )
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(demoStandings, key = { it.rank }) { row ->
                            VentaSurfaceCard(
                                borderColor = if (row.rank == 1) VentaGold.copy(alpha = 0.7f) else CardBorder
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "#${row.rank}",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = if (row.rank == 1) VentaGold else VentaOrange,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = row.ign,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "${row.kills} Kills • ${row.booyahs} Booyah",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${row.points} PTS",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = VentaGold
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            VentaSurfaceCard(borderColor = VentaOrange.copy(alpha = 0.45f)) {
                                Text(
                                    text = "Connect Live Firebase Backend",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "1. Ensure app/google-services.json matches package com.aistudio.ventaesports.kxmzpq.\n2. Enable Google Sign-In (and any optional Sign-in providers) in Firebase Console Authentication.\n3. Tap Retry below to re-check Firebase initialization.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Spacer(Modifier.height(16.dp))
                                Button(
                                    onClick = onRetryFirebase,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("demo_setup_retry_btn"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VentaOrange,
                                        contentColor = ObsidianBg
                                    )
                                ) {
                                    Text("Retry Firebase Connection", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
