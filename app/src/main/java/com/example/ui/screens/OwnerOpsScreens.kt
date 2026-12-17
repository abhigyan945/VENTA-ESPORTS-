package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminPermission
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.data.model.AuditLog
import com.example.data.model.MatchResult
import com.example.data.model.MatchSchedule
import com.example.data.model.NotificationType
import com.example.data.model.PaymentAccount
import com.example.data.model.PaymentTransaction
import com.example.data.model.RefundStatus
import com.example.data.model.Registration
import com.example.data.model.SupportTicket
import com.example.data.model.TicketStatus
import com.example.data.model.Tournament
import com.example.data.model.UserProfile
import com.example.ui.components.EsportsEmptyState
import com.example.ui.components.StatPill
import com.example.ui.components.StatusBadge
import com.example.ui.components.VentaPrimaryButton
import com.example.ui.components.VentaSurfaceCard
import com.example.ui.theme.CardBorder
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElevatedSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VentaGold
import com.example.ui.theme.VentaOrange
import com.example.ui.viewmodel.VentaAdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerResultsTab(
    tournaments: List<Tournament>,
    matches: List<MatchSchedule>,
    registrations: List<Registration>,
    results: List<MatchResult>,
    canManage: Boolean,
    isBusy: Boolean,
    adminVm: VentaAdminViewModel
) {
    if (tournaments.isEmpty() || matches.isEmpty()) {
        Column(Modifier.padding(16.dp)) {
            EsportsEmptyState(
                title = "No Matches Ready for Scoring",
                subtitle = "Create a tournament and at least one match schedule before publishing results.",
                icon = Icons.Default.EmojiEvents
            )
        }
        return
    }

    var selectedTour by remember { mutableStateOf(tournaments.first()) }
    var tourExpanded by remember { mutableStateOf(false) }
    val tourMatches = remember(matches, selectedTour.id) { matches.filter { it.tournamentId == selectedTour.id } }
    var selectedMatch by remember(tourMatches) { mutableStateOf(tourMatches.firstOrNull() ?: matches.first()) }
    var matchExpanded by remember { mutableStateOf(false) }
    var participantName by remember { mutableStateOf("") }
    var participantId by remember { mutableStateOf("") }
    var freeFireUid by remember { mutableStateOf("") }
    var placementStr by remember { mutableStateOf("1") }
    var killsStr by remember { mutableStateOf("5") }
    var published by remember { mutableStateOf(true) }

    val tourRegs = remember(registrations, selectedTour.id) {
        registrations.filter { it.tournamentId == selectedTour.id }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (canManage) {
            item {
                VentaSurfaceCard(borderColor = VentaOrange.copy(alpha = 0.5f)) {
                    Text("RECORD MATCH SCORE & UPDATE LEADERBOARD", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(10.dp))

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
                                DropdownMenuItem(text = { Text("${t.title} (${t.mode})") }, onClick = {
                                    selectedTour = t
                                    tourExpanded = false
                                })
                            }
                        }
                    }

                    if (tourMatches.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        ExposedDropdownMenuBox(expanded = matchExpanded, onExpandedChange = { matchExpanded = !matchExpanded }) {
                            OutlinedTextField(
                                value = "${selectedMatch.roundName} (#${selectedMatch.matchNumber})",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Match") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = matchExpanded) },
                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = matchExpanded, onDismissRequest = { matchExpanded = false }) {
                                tourMatches.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text("${m.roundName} (#${m.matchNumber})") },
                                        onClick = {
                                            selectedMatch = m
                                            matchExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (tourRegs.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Tap Registered Participant to Autofill:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tourRegs.take(4).forEach { reg ->
                                FilterChip(
                                    selected = participantId == reg.userId,
                                    onClick = {
                                        participantId = reg.userId
                                        participantName = reg.teamName ?: reg.freeFireName
                                        freeFireUid = reg.freeFireUid
                                    },
                                    label = { Text(reg.teamName ?: reg.freeFireName) }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = participantName,
                        onValueChange = {
                            participantName = it
                            if (participantId.isBlank()) participantId = it.lowercase().replace(" ", "_")
                        },
                        label = { Text("Player or Team Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = freeFireUid,
                        onValueChange = { freeFireUid = it },
                        label = { Text("Free Fire UID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = placementStr,
                            onValueChange = { placementStr = it.filter { c -> c.isDigit() } },
                            label = { Text("Placement (#1-#100)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = killsStr,
                            onValueChange = { killsStr = it.filter { c -> c.isDigit() } },
                            label = { Text("Kills") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    val place = (placementStr.toLongOrNull() ?: 1L).coerceIn(1L, 100L)
                    val kills = (killsStr.toLongOrNull() ?: 0L).coerceIn(0L, 100L)
                    val (pPts, kPts, totalPreview) = com.example.data.repository.calculateMatchScore(
                        placement = place,
                        kills = kills,
                        killPointsPerKill = selectedTour.killPoints,
                        booyahBonus = selectedTour.booyahBonus,
                        topThreeBonus = selectedTour.topThreeBonus
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Preview: Placement $pPts pts + Kills $kPts pts = $totalPreview TOTAL PTS",
                        style = MaterialTheme.typography.labelLarge,
                        color = VentaGold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Publish to Official Leaderboard", color = TextPrimary)
                        Switch(checked = published, onCheckedChange = { published = it })
                    }
                    Spacer(Modifier.height(8.dp))
                    VentaPrimaryButton(
                        text = "PUBLISH RESULT",
                        isLoading = isBusy,
                        enabled = participantName.isNotBlank(),
                        onClick = {
                            val pid = participantId.ifBlank { participantName.trim().lowercase().replace(Regex("[^a-z0-9]"), "_") }
                            adminVm.saveResult(
                                tournament = selectedTour,
                                matchId = selectedMatch.id,
                                participantId = pid,
                                participantName = participantName,
                                freeFireUid = freeFireUid,
                                placement = place,
                                kills = kills,
                                published = published
                            ) {
                                participantName = ""
                                participantId = ""
                                freeFireUid = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item { Text("RECORDED SCORES (${results.size})", style = MaterialTheme.typography.labelLarge, color = TextSecondary) }
        items(results, key = { it.id }) { res ->
            VentaSurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${res.participantName} (${res.mode})", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("${res.tournamentTitle} • Rank #${res.placement} • ${res.kills} Kills", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Text("${res.totalPoints} PTS", style = MaterialTheme.typography.titleLarge, fontFamily = JetBrainsMonoFontFamily, color = VentaOrange)
                }
            }
        }
    }
}

@Composable
fun OwnerContentTab(
    tournaments: List<Tournament>,
    announcements: List<Announcement>,
    canManage: Boolean,
    isBusy: Boolean,
    adminVm: VentaAdminViewModel
) {
    var annTitle by remember { mutableStateOf("") }
    var annBody by remember { mutableStateOf("") }
    var annCategory by remember { mutableStateOf(AnnouncementCategory.TOURNAMENT) }
    var pinned by remember { mutableStateOf(true) }

    var notifTitle by remember { mutableStateOf("") }
    var notifBody by remember { mutableStateOf("") }
    var notifType by remember { mutableStateOf(NotificationType.ANNOUNCEMENT) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (canManage) {
            item {
                VentaSurfaceCard(borderColor = VentaOrange.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Campaign, contentDescription = null, tint = VentaOrange)
                        Spacer(Modifier.width(8.dp))
                        Text("PUBLISH ANNOUNCEMENT / BANNER", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnnouncementCategory.entries.forEach { c ->
                            FilterChip(selected = annCategory == c, onClick = { annCategory = c }, label = { Text(c.name) })
                        }
                    }
                    OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = annBody, onValueChange = { annBody = it }, label = { Text("Details") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Pin to Top", color = TextPrimary)
                        Switch(checked = pinned, onCheckedChange = { pinned = it })
                    }
                    VentaPrimaryButton(
                        text = "PUBLISH NOTICE",
                        isLoading = isBusy,
                        enabled = annTitle.trim().length >= 2 && annBody.trim().length >= 2,
                        onClick = {
                            adminVm.publishAnnouncement(annTitle, annBody, annCategory, pinned) {
                                annTitle = ""
                                annBody = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                VentaSurfaceCard(borderColor = VentaGold.copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = VentaGold)
                        Spacer(Modifier.width(8.dp))
                        Text("SEND PLAYER NOTIFICATION", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(NotificationType.MATCH_REMINDER, NotificationType.ROOM_RELEASE, NotificationType.ANNOUNCEMENT).forEach { t ->
                            FilterChip(selected = notifType == t, onClick = { notifType = t }, label = { Text(t.name.replace("_", " ")) })
                        }
                    }
                    OutlinedTextField(value = notifTitle, onValueChange = { notifTitle = it }, label = { Text("Notification Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = notifBody, onValueChange = { notifBody = it }, label = { Text("Message") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                    VentaPrimaryButton(
                        text = "BROADCAST TO ALL PLAYERS",
                        isLoading = isBusy,
                        enabled = notifTitle.trim().length >= 2 && notifBody.trim().length >= 2,
                        onClick = {
                            adminVm.sendNotification(notifTitle, notifBody, notifType, "ALL", tournaments.firstOrNull()?.id) {
                                notifTitle = ""
                                notifBody = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item { Text("PUBLISHED ANNOUNCEMENTS (${announcements.size})", style = MaterialTheme.typography.labelLarge, color = TextSecondary) }
        items(announcements, key = { it.id }) { a ->
            VentaSurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(a.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    StatusBadge(a.category)
                }
                Text(a.body, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}

@Composable
fun OwnerPaymentsTab(
    paymentAccount: PaymentAccount?,
    transactions: List<PaymentTransaction>,
    isOwner: Boolean,
    canManagePayments: Boolean,
    adminVm: VentaAdminViewModel
) {
    var holderName by remember(paymentAccount) { mutableStateOf(paymentAccount?.accountHolderName ?: "") }
    var onboardingStatus by remember(paymentAccount) { mutableStateOf(paymentAccount?.onboardingStatus ?: "NOT_STARTED") }
    var adultVerified by remember(paymentAccount) { mutableStateOf(paymentAccount?.adultDeclarationVerified ?: false) }
    var settlementSchedule by remember(paymentAccount) { mutableStateOf(paymentAccount?.settlementSchedule ?: "DISABLED") }

    val settledTotal = transactions.filter { it.status == "SETTLED" }.sumOf { it.amountInr }
    val refundedTotal = transactions.filter { it.refundStatus == "PROCESSED" }.sumOf { it.amountInr }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            VentaSurfaceCard(borderColor = VentaGold.copy(alpha = 0.6f), backgroundColor = ElevatedSurface) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = VentaGold)
                    Spacer(Modifier.width(8.dp))
                    Text("FUTURE PAID REGISTRATION ARCHITECTURE", style = MaterialTheme.typography.titleMedium, color = VentaGold)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Real-money payments are DISABLED initially. Never collect bank passwords, OTPs, UPI PINs, or card credentials in-app. Provider-approved checkout and server-side webhook verification require verified adult account holder KYC onboarding.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatPill("GATEWAY", "DISABLED", DangerRed, Modifier.weight(1f))
                StatPill("SETTLED INR", "₹$settledTotal", SuccessGreen, Modifier.weight(1f))
                StatPill("REFUNDS INR", "₹$refundedTotal", VentaGold, Modifier.weight(1f))
            }
        }

        if (isOwner) {
            item {
                VentaSurfaceCard {
                    Text("ORGANIZER ONBOARDING COMPLIANCE", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = holderName,
                        onValueChange = { holderName = it },
                        label = { Text("Authorized Adult Account Holder / Org Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NOT_STARTED", "KYC_PENDING", "DISABLED").forEach { st ->
                            FilterChip(selected = onboardingStatus == st, onClick = { onboardingStatus = st }, label = { Text(st) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Adult Legal & Age Compliance Verified", color = TextPrimary)
                        Switch(checked = adultVerified, onCheckedChange = { adultVerified = it })
                    }
                    Spacer(Modifier.height(8.dp))
                    VentaPrimaryButton(
                        text = "SAVE ONBOARDING STATUS",
                        onClick = {
                            adminVm.savePaymentSettings(holderName, onboardingStatus, adultVerified, settlementSchedule)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item { Text("TRANSACTION & REFUND LEDGER (${transactions.size})", style = MaterialTheme.typography.labelLarge, color = TextSecondary) }
        if (transactions.isEmpty()) {
            item {
                EsportsEmptyState("No Payment Transactions", "All tournaments currently operate on Free Entry.")
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                VentaSurfaceCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${tx.tournamentTitle} • ₹${tx.amountInr}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        StatusBadge(tx.status)
                    }
                    Text("Ref: ${tx.referenceId} • Refund: ${tx.refundStatus}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    if (canManagePayments) {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { adminVm.updateRefund(tx, RefundStatus.APPROVED) }) { Text("Approve Refund") }
                            OutlinedButton(onClick = { adminVm.updateRefund(tx, RefundStatus.PROCESSED) }) { Text("Mark Processed") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OwnerStaffAndAuditTab(
    isOwner: Boolean,
    users: List<UserProfile>,
    admins: List<AdminPermission>,
    tickets: List<SupportTicket>,
    auditLogs: List<AuditLog>,
    canManageSupport: Boolean,
    adminVm: VentaAdminViewModel
) {
    var replyTextMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isOwner) {
            item {
                VentaSurfaceCard(borderColor = VentaGold.copy(alpha = 0.55f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = VentaGold)
                        Spacer(Modifier.width(8.dp))
                        Text("STAFF AUTHORIZATION (OWNER ONLY)", style = MaterialTheme.typography.titleMedium, color = VentaGold)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Authorize or revoke Staff Admins from registered players. Public signup can never create Owner or Admin roles.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            items(admins, key = { it.uid }) { adm ->
                VentaSurfaceCard(borderColor = VentaOrange.copy(alpha = 0.45f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(adm.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(adm.email, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        OutlinedButton(onClick = { adminVm.revokeAdmin(adm) }, border = BorderStroke(1.dp, DangerRed)) {
                            Text("Revoke", color = DangerRed)
                        }
                    }
                }
            }

            val candidates = users.filter { u -> u.role == "PLAYER" && admins.none { it.uid == u.userId } }.take(5)
            if (candidates.isNotEmpty()) {
                item { Text("PROMOTE PLAYER TO ADMIN", style = MaterialTheme.typography.labelLarge, color = TextSecondary) }
                items(candidates, key = { "cand_${it.userId}" }) { cand ->
                    VentaSurfaceCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cand.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(cand.email, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            VentaPrimaryButton(
                                text = "MAKE STAFF",
                                onClick = {
                                    adminVm.grantOrUpdateAdmin(
                                        user = cand,
                                        manageTournaments = true,
                                        managePlayers = true,
                                        manageMatches = true,
                                        manageResults = true,
                                        manageContent = true,
                                        managePayments = false,
                                        manageSupport = true
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        item { Text("SUPPORT TICKET DESK (${tickets.size})", style = MaterialTheme.typography.labelLarge, color = TextSecondary) }
        if (tickets.isEmpty()) {
            item { EsportsEmptyState("No Support Tickets", "Player tickets appear here for staff resolution.") }
        } else {
            items(tickets, key = { it.id }) { t ->
                val replyDraft = replyTextMap[t.id] ?: (t.adminReply ?: "")
                VentaSurfaceCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${t.subject} • ${t.playerName}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        StatusBadge(t.status)
                    }
                    Text(t.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    if (canManageSupport) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = replyDraft,
                            onValueChange = { replyTextMap = replyTextMap + (t.id to it) },
                            label = { Text("Staff Reply") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { adminVm.replySupportTicket(t, TicketStatus.IN_PROGRESS, replyDraft) }) {
                                Text("In Progress")
                            }
                            VentaPrimaryButton(
                                text = "RESOLVE",
                                onClick = { adminVm.replySupportTicket(t, TicketStatus.RESOLVED, replyDraft) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Security, contentDescription = null, tint = VentaOrange, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("IMMUTABLE AUDIT LOGS (${auditLogs.size})", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            }
        }
        items(auditLogs.take(25), key = { it.id }) { log ->
            VentaSurfaceCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(log.action, style = MaterialTheme.typography.labelLarge, color = VentaGold)
                    Text(log.actorRole, style = MaterialTheme.typography.labelSmall, color = VentaOrange)
                }
                Text(log.summary, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Text("By: ${log.actorEmail}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            }
        }
    }
}
