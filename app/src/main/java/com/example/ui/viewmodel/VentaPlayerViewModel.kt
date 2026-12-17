package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.BOOTSTRAP_OWNER_EMAIL
import com.example.data.firebase.PreferencesManager
import com.example.data.model.AdminPermission
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.MatchResult
import com.example.data.model.MatchSchedule
import com.example.data.model.PaymentTransaction
import com.example.data.model.Registration
import com.example.data.model.RoomCredential
import com.example.data.model.SupportTicket
import com.example.data.model.Team
import com.example.data.model.TicketCategory
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.UserProfile
import com.example.data.repository.VentaAdminRepository
import com.example.data.repository.VentaPlayerRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface RoomFetchState {
    data object Idle : RoomFetchState
    data object Loading : RoomFetchState
    data class Unlocked(val credential: RoomCredential) : RoomFetchState
    data class LockedOrDenied(val reason: String) : RoomFetchState
}

class VentaPlayerViewModel(
    private val playerRepo: VentaPlayerRepository,
    private val adminRepo: VentaAdminRepository,
    private val prefsManager: PreferencesManager,
    val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "VentaPlayerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        playerRepo.observeUserProfile(currentUserId).toUiState("profile")

    val myAdminPermission: StateFlow<UiState<AdminPermission?>> =
        adminRepo.observeMyAdminPermission(currentUserId).toUiState("staff role")

    val tournaments: StateFlow<UiState<List<Tournament>>> =
        playerRepo.observePublishedTournaments().toUiState("tournaments")

    val myRegistrations: StateFlow<UiState<List<Registration>>> =
        playerRepo.observeMyRegistrations().toUiState("registrations")

    val myTeams: StateFlow<UiState<List<Team>>> =
        playerRepo.observeMyTeams().toUiState("teams")

    val matches: StateFlow<UiState<List<MatchSchedule>>> =
        playerRepo.observeMatches().toUiState("matches")

    val results: StateFlow<UiState<List<MatchResult>>> =
        playerRepo.observePublishedResults().toUiState("results")

    val announcements: StateFlow<UiState<List<Announcement>>> =
        playerRepo.observePublishedAnnouncements().toUiState("announcements")

    val notifications: StateFlow<UiState<List<AppNotification>>> =
        playerRepo.observeNotifications().toUiState("notifications")

    val myPaymentTransactions: StateFlow<UiState<List<PaymentTransaction>>> =
        playerRepo.observeMyPaymentTransactions().toUiState("transactions")

    val mySupportTickets: StateFlow<UiState<List<SupportTicket>>> =
        playerRepo.observeMySupportTickets().toUiState("support tickets")

    val readNotificationIds: StateFlow<Set<String>> = prefsManager.readNotificationIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    private val _roomStateMap = MutableStateFlow<Map<String, RoomFetchState>>(emptyMap())
    val roomStateMap: StateFlow<Map<String, RoomFetchState>> = _roomStateMap.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    val isOwner: Boolean
        get() {
            val u = Firebase.auth.currentUser ?: return false
            return u.email.equals(BOOTSTRAP_OWNER_EMAIL, ignoreCase = true) && u.isEmailVerified
        }

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null && user.uid == currentUserId) {
                playerRepo.ensureUserProfile(user)
            }
        }
    }

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun saveProfile(
        displayName: String,
        freeFireName: String,
        freeFireUid: String,
        photoUrl: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = playerRepo.updatePlayerProfile(displayName, freeFireName, freeFireUid, photoUrl)
            _isSubmitting.value = false
            res.onSuccess {
                _actionMessage.value = "Player profile updated!"
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Unable to save profile"
            }
        }
    }

    fun updateNotificationPrefs(all: Boolean, match: Boolean, promo: Boolean) {
        viewModelScope.launch {
            playerRepo.updateNotificationSettings(all, match, promo)
                .onSuccess { _actionMessage.value = "Notification preferences saved" }
                .onFailure { _actionMessage.value = it.message ?: "Update failed" }
        }
    }

    fun createTeam(
        teamName: String,
        tag: String,
        mode: TournamentMode,
        profile: UserProfile,
        onCreated: (Team) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = playerRepo.createTeam(teamName, tag, mode, profile)
            _isSubmitting.value = false
            res.onSuccess { team ->
                _actionMessage.value = "Team [${team.tag}] created! Share code: ${team.inviteCode}"
                onCreated(team)
            }.onFailure {
                _actionMessage.value = it.message ?: "Could not create team"
            }
        }
    }

    fun joinTeam(inviteCode: String, profile: UserProfile, onJoined: (Team) -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = playerRepo.joinTeamByInviteCode(inviteCode, profile)
            _isSubmitting.value = false
            res.onSuccess { team ->
                _actionMessage.value = "Joined [${team.tag}] ${team.teamName}!"
                onJoined(team)
            }.onFailure {
                _actionMessage.value = it.message ?: "Unable to join team"
            }
        }
    }

    fun registerForTournament(
        tournament: Tournament,
        profile: UserProfile,
        team: Team?,
        onRegistered: (Registration) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = playerRepo.registerForTournamentTransaction(tournament, profile, team)
            _isSubmitting.value = false
            res.onSuccess { reg ->
                _actionMessage.value = "Confirmed! Slot #${reg.slotNumber} locked for ${tournament.title}"
                onRegistered(reg)
            }.onFailure {
                _actionMessage.value = it.message ?: "Registration failed"
            }
        }
    }

    fun cancelRegistration(registration: Registration) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = playerRepo.cancelRegistration(registration)
            _isSubmitting.value = false
            res.onSuccess {
                _actionMessage.value = "Registration cancelled and slot released"
            }.onFailure {
                _actionMessage.value = it.message ?: "Cancel failed"
            }
        }
    }

    fun unlockRoomCredentials(match: MatchSchedule) {
        viewModelScope.launch {
            _roomStateMap.value = _roomStateMap.value + (match.id to RoomFetchState.Loading)
            val res = playerRepo.fetchRoomCredentials(match.id)
            res.onSuccess { cred ->
                if (cred != null) {
                    _roomStateMap.value = _roomStateMap.value + (match.id to RoomFetchState.Unlocked(cred))
                } else {
                    _roomStateMap.value = _roomStateMap.value + (
                        match.id to RoomFetchState.LockedOrDenied("Room details not configured yet by organizer.")
                    )
                }
            }.onFailure { err ->
                val msg = if (err is FirebaseFirestoreException && err.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    "Locked by security rules: requires confirmed registration & release time arrival."
                } else {
                    err.localizedMessage ?: "Unable to unlock room credentials"
                }
                _roomStateMap.value = _roomStateMap.value + (match.id to RoomFetchState.LockedOrDenied(msg))
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { prefsManager.markNotificationRead(id) }
    }

    fun markAllNotificationsRead(ids: List<String>) {
        viewModelScope.launch { prefsManager.markAllRead(ids) }
    }

    fun submitTicket(
        profile: UserProfile,
        category: TicketCategory,
        subject: String,
        message: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = playerRepo.submitSupportTicket(profile, category, subject, message)
            _isSubmitting.value = false
            res.onSuccess {
                _actionMessage.value = "Support ticket submitted! Staff will respond soon."
                onSuccess()
            }.onFailure {
                _actionMessage.value = it.message ?: "Ticket submission failed"
            }
        }
    }
}
