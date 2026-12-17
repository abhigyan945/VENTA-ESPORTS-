package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminPermission
import com.example.data.model.Announcement
import com.example.data.model.AnnouncementCategory
import com.example.data.model.AuditLog
import com.example.data.model.MatchResult
import com.example.data.model.MatchSchedule
import com.example.data.model.MatchStatus
import com.example.data.model.NotificationType
import com.example.data.model.PaymentAccount
import com.example.data.model.PaymentTransaction
import com.example.data.model.RefundStatus
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.SupportTicket
import com.example.data.model.TicketStatus
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.UserProfile
import com.example.data.repository.VentaAdminRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VentaAdminViewModel(
    private val adminRepo: VentaAdminRepository,
    val currentUserId: String,
    val isOwner: Boolean
) : ViewModel() {

    private companion object {
        const val TAG = "VentaAdminVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private fun <T> Flow<T>.toAdminState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Admin stream error for $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val allTournaments: StateFlow<UiState<List<Tournament>>> =
        adminRepo.observeAllTournamentsAdmin().toAdminState("tournaments")

    val allUsers: StateFlow<UiState<List<UserProfile>>> =
        adminRepo.observeAllUsersAdmin().toAdminState("players")

    val allRegistrations: StateFlow<UiState<List<Registration>>> =
        adminRepo.observeAllRegistrationsAdmin().toAdminState("registrations")

    val allMatches: StateFlow<UiState<List<MatchSchedule>>> =
        adminRepo.observeAllMatchesAdmin().toAdminState("matches")

    val allResults: StateFlow<UiState<List<MatchResult>>> =
        adminRepo.observeAllResultsAdmin().toAdminState("results")

    val allAnnouncements: StateFlow<UiState<List<Announcement>>> =
        adminRepo.observeAllAnnouncementsAdmin().toAdminState("announcements")

    val allTickets: StateFlow<UiState<List<SupportTicket>>> =
        adminRepo.observeAllSupportTicketsAdmin().toAdminState("support tickets")

    val allPaymentTransactions: StateFlow<UiState<List<PaymentTransaction>>> =
        adminRepo.observeAllPaymentTransactionsAdmin().toAdminState("payment transactions")

    val auditLogs: StateFlow<UiState<List<AuditLog>>> =
        adminRepo.observeAuditLogs().toAdminState("audit logs")

    val allAdmins: StateFlow<UiState<List<AdminPermission>>> =
        if (isOwner) adminRepo.observeAllAdmins().toAdminState("staff")
        else MutableStateFlow(UiState.Success(emptyList()))

    val paymentAccount: StateFlow<UiState<PaymentAccount?>> =
        if (isOwner) adminRepo.observePaymentAccount().toAdminState("payment account")
        else MutableStateFlow(UiState.Success(null))

    private val _adminMessage = MutableStateFlow<String?>(null)
    val adminMessage: StateFlow<String?> = _adminMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearMessage() {
        _adminMessage.value = null
    }

    fun saveTournament(
        existingId: String?,
        title: String,
        mode: TournamentMode,
        mapName: String,
        prizePoolText: String,
        prizeFirst: String,
        prizeSecond: String,
        prizeThird: String,
        maxSlots: Long,
        rulesText: String,
        bannerKey: String,
        startTimeMillis: Long,
        registrationDeadlineMillis: Long,
        killPoints: Long,
        booyahBonus: Long,
        topThreeBonus: Long,
        published: Boolean,
        status: TournamentStatus,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.saveTournament(
                existingId, title, mode, mapName, prizePoolText, prizeFirst, prizeSecond, prizeThird,
                maxSlots, rulesText, bannerKey, startTimeMillis, registrationDeadlineMillis,
                killPoints, booyahBonus, topThreeBonus, published, status
            )
            _isBusy.value = false
            res.onSuccess {
                _adminMessage.value = if (existingId == null) "Tournament created!" else "Tournament updated!"
                onDone()
            }.onFailure {
                _adminMessage.value = it.message ?: "Save tournament failed"
            }
        }
    }

    fun deleteTournament(id: String, title: String) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.deleteTournament(id, title)
                .onSuccess { _adminMessage.value = "Deleted $title" }
                .onFailure { _adminMessage.value = it.message ?: "Delete failed" }
            _isBusy.value = false
        }
    }

    fun toggleUserSuspended(user: UserProfile) {
        viewModelScope.launch {
            adminRepo.setUserSuspended(user, !user.suspended)
                .onSuccess {
                    _adminMessage.value = if (!user.suspended) "Suspended ${user.displayName}" else "Restored ${user.displayName}"
                }
                .onFailure { _adminMessage.value = it.message ?: "Update failed" }
        }
    }

    fun updateRegistrationStatus(reg: Registration, status: RegistrationStatus) {
        viewModelScope.launch {
            adminRepo.updateRegistrationStatus(reg, status)
                .onSuccess { _adminMessage.value = "${reg.freeFireName} -> ${status.name}" }
                .onFailure { _adminMessage.value = it.message ?: "Update failed" }
        }
    }

    fun saveMatchAndRoom(
        existingMatchId: String?,
        tournament: Tournament,
        matchNumber: Long,
        roundName: String,
        mapName: String,
        scheduledTimeMillis: Long,
        roomReleaseTimeMillis: Long,
        status: MatchStatus,
        instructions: String,
        roomId: String,
        roomPassword: String,
        notifyPlayers: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.saveMatchAndRoomCredentials(
                existingMatchId, tournament, matchNumber, roundName, mapName,
                scheduledTimeMillis, roomReleaseTimeMillis, status, instructions,
                roomId, roomPassword, notifyPlayers
            )
            _isBusy.value = false
            res.onSuccess {
                _adminMessage.value = "Match & room settings saved!"
                onDone()
            }.onFailure {
                _adminMessage.value = it.message ?: "Failed to save match"
            }
        }
    }

    fun deleteMatch(matchId: String, roundName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            adminRepo.deleteMatch(matchId, roundName)
                .onSuccess { _adminMessage.value = "Deleted match $roundName" }
                .onFailure { _adminMessage.value = it.message ?: "Delete match failed" }
            _isBusy.value = false
        }
    }

    fun saveResult(
        tournament: Tournament,
        matchId: String,
        participantId: String,
        participantName: String,
        freeFireUid: String,
        placement: Long,
        kills: Long,
        published: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.saveMatchResult(
                tournament, matchId, participantId, participantName, freeFireUid, placement, kills, published
            )
            _isBusy.value = false
            res.onSuccess {
                _adminMessage.value = "Score recorded & leaderboard updated!"
                onDone()
            }.onFailure {
                _adminMessage.value = it.message ?: "Result save failed"
            }
        }
    }

    fun publishAnnouncement(
        title: String,
        body: String,
        category: AnnouncementCategory,
        pinned: Boolean,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.saveAnnouncement(title, body, category, pinned, true)
            _isBusy.value = false
            res.onSuccess {
                _adminMessage.value = "Announcement published!"
                onDone()
            }.onFailure {
                _adminMessage.value = it.message ?: "Publish failed"
            }
        }
    }

    fun sendNotification(
        title: String,
        body: String,
        type: NotificationType,
        targetUserId: String,
        tournamentId: String?,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = adminRepo.sendBroadcastNotification(title, body, type, targetUserId, tournamentId)
            _isBusy.value = false
            res.onSuccess {
                _adminMessage.value = "Notification dispatched!"
                onDone()
            }.onFailure {
                _adminMessage.value = it.message ?: "Dispatch failed"
            }
        }
    }

    fun grantOrUpdateAdmin(
        user: UserProfile,
        manageTournaments: Boolean,
        managePlayers: Boolean,
        manageMatches: Boolean,
        manageResults: Boolean,
        manageContent: Boolean,
        managePayments: Boolean,
        manageSupport: Boolean
    ) {
        viewModelScope.launch {
            adminRepo.upsertAdminPermission(
                user, manageTournaments, managePlayers, manageMatches,
                manageResults, manageContent, managePayments, manageSupport
            ).onSuccess {
                _adminMessage.value = "Staff permissions updated for ${user.displayName}"
            }.onFailure {
                _adminMessage.value = it.message ?: "Failed to update staff"
            }
        }
    }

    fun revokeAdmin(admin: AdminPermission) {
        viewModelScope.launch {
            adminRepo.revokeAdmin(admin.uid, admin.email)
                .onSuccess { _adminMessage.value = "Revoked staff access for ${admin.displayName}" }
                .onFailure { _adminMessage.value = it.message ?: "Revoke failed" }
        }
    }

    fun savePaymentSettings(
        accountHolderName: String,
        onboardingStatus: String,
        adultDeclarationVerified: Boolean,
        settlementSchedule: String
    ) {
        viewModelScope.launch {
            adminRepo.savePaymentAccountSettings(
                accountHolderName, onboardingStatus, adultDeclarationVerified, settlementSchedule
            ).onSuccess {
                _adminMessage.value = "Payment onboarding metadata saved (real-money payments remain disabled)"
            }.onFailure {
                _adminMessage.value = it.message ?: "Save failed"
            }
        }
    }

    fun updateRefund(tx: PaymentTransaction, status: RefundStatus) {
        viewModelScope.launch {
            adminRepo.updateRefundStatus(tx, status)
                .onSuccess { _adminMessage.value = "Refund status set to ${status.name}" }
                .onFailure { _adminMessage.value = it.message ?: "Update failed" }
        }
    }

    fun replySupportTicket(ticket: SupportTicket, status: TicketStatus, reply: String) {
        viewModelScope.launch {
            adminRepo.replySupportTicket(ticket, status, reply)
                .onSuccess { _adminMessage.value = "Ticket updated" }
                .onFailure { _adminMessage.value = it.message ?: "Reply failed" }
        }
    }
}
