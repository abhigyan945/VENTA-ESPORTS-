package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class DemoTournament(
    val title: String,
    val mode: String,
    val map: String,
    val time: String,
    val slots: String,
    val prize: String
)

private val demoTournaments = listOf(
    DemoTournament("Solo Showdown", "SOLO • Battle Royale", "Bermuda", "Today • 7:00 PM", "24 / 48 slots", "Practice event"),
    DemoTournament("Duo Clash", "DUO • Battle Royale", "Purgatory", "Tomorrow • 6:30 PM", "12 / 24 teams", "Practice event"),
    DemoTournament("Squad Arena", "SQUAD • Battle Royale", "Bermuda", "Sunday • 5:00 PM", "8 / 12 teams", "Practice event")
)

@Composable
fun DemoHomeScreen() {
    val orange = Color(0xFFFF7A1A)
    val bg = Color(0xFF0B0F17)
    val surface = Color(0xFF171E2B)
    val muted = Color(0xFF9AA6B8)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = bg,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = surface) {
                listOf("Home", "Arena", "My Cups", "Rankings", "Profile").forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Text(listOf("⌂", "⚔", "🏆", "★", "●")[index]) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(bg).padding(padding).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(Modifier.height(10.dp))
                Text("VENTA", color = orange, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
                Text("ESPORTS", color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
                Text("PLAY • COMPETE • LEVEL UP", color = muted, style = MaterialTheme.typography.labelMedium)
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF25202A))
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("WELCOME TO THE ARENA", color = orange, fontWeight = FontWeight.Bold)
                        Text("Your next match starts here.", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("Explore events, check schedules and get ready to compete.", color = muted)
                        Button(
                            onClick = { selectedTab = 1 },
                            colors = ButtonDefaults.buttonColors(containerColor = orange)
                        ) { Text("Explore tournaments", color = Color.Black, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("UPCOMING TOURNAMENTS", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("DEMO", color = orange, fontWeight = FontWeight.Bold)
                }
            }
            items(demoTournaments) { tournament ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tournament.title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(tournament.mode, color = orange, fontWeight = FontWeight.SemiBold)
                        Text("Map: ${tournament.map}  •  ${tournament.time}", color = muted)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(tournament.slots, color = Color.White)
                            Text(tournament.prize, color = muted)
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    snackbar.showSnackbar("Demo preview only. Live registration will be enabled after secure backend setup.")
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = orange)
                        ) { Text("View tournament", color = Color.Black, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            item {
                Text(
                    "Demo preview: sign-in, live registration, match rooms and cloud data need the app's Firebase project configuration.",
                    color = muted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        }
    }
}
