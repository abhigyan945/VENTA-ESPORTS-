package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole { PLAYER, ADMIN, OWNER }
enum class TournamentMode(val teamSize: Int, val label: String) {
    SOLO(1, "SOLO"),
    DUO(2, "DUO"),
    SQUAD(4, "SQUAD")
}
enum class TournamentStatus { DRAFT, OPEN, FULL, LIVE, COMPLETED, CANCELLED }
enum class RegistrationStatus { CONFIRMED, CHECKED_IN, CANCELLED, DISQUALIFIED }
enum class MatchStatus { UPCOMING, ROOM_LIVE, IN_PROGRESS, COMPLETED }
enum class TeamStatus { FORMING, READY, LOCKED }
enum class AnnouncementCategory { TOURNAMENT, UPDATE, RULE, BANNER }
enum class NotificationType {
    NEW_TOURNAMENT,
    REGISTRATION,
    MATCH_REMINDER,
    ROOM_RELEASE,
    ANNOUNCEMENT,
    RESULTS,
    CANCELLATION
}
enum class TicketCategory { REGISTRATION, ROOM_ISSUE, POINTS_DISPUTE, ACCOUNT, OTHER }
enum class TicketStatus { OPEN, IN_PROGRESS, RESOLVED }
enum class PaymentStatus { DISABLED_PREVIEW, PENDING_GATEWAY, SETTLED, REFUNDED, FAILED }
enum class RefundStatus { NONE, REQUESTED, APPROVED, PROCESSED }

inline fun <reified T : Enum<T>> safeEnum(raw: String?, fallback: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: fallback

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val freeFireName: String = "",
    val freeFireUid: String = "",
    val role: String = UserRole.PLAYER.name,
    val suspended: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val matchAlertsEnabled: Boolean = true,
    val promoAlertsEnabled: Boolean = true,
    val matchesPlayed: Long = 0L,
    val totalKills: Long = 0L,
    val wins: Long = 0L,
    val totalPoints: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: UserRole get() = safeEnum(role, UserRole.PLAYER)
}

@Keep
@IgnoreExtraProperties
data class AdminPermission(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.ADMIN.name,
    val manageTournaments: Boolean = true,
    val managePlayers: Boolean = true,
    val manageMatches: Boolean = true,
    val manageResults: Boolean = true,
    val manageContent: Boolean = true,
    val managePayments: Boolean = false,
    val manageSupport: Boolean = true,
    val grantedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = TournamentMode.SOLO.name,
    val game: String = "FREE_FIRE",
    val mapName: String = "Bermuda",
    val entryType: String = "FREE",
    val entryFeeInr: Long = 0L,
    val prizePoolText: String = "",
    val prizeFirst: String? = null,
    val prizeSecond: String? = null,
    val prizeThird: String? = null,
    val maxSlots: Long = 48L,
    val filledSlots: Long = 0L,
    val status: String = TournamentStatus.OPEN.name,
    val published: Boolean = true,
    val rulesText: String = "",
    val bannerKey: String = "banner_bermuda",
    val startTimeMillis: Long = 0L,
    val registrationDeadlineMillis: Long = 0L,
    val killPoints: Long = 2L,
    val booyahBonus: Long = 12L,
    val topThreeBonus: Long = 6L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val modeEnum: TournamentMode get() = safeEnum(mode, TournamentMode.SOLO)
    val statusEnum: TournamentStatus get() = safeEnum(status, TournamentStatus.OPEN)
}

@Keep
@IgnoreExtraProperties
data class Team(
    @DocumentId val id: String = "",
    val teamName: String = "",
    val tag: String = "",
    val mode: String = TournamentMode.SQUAD.name,
    val leaderUid: String = "",
    val leaderName: String = "",
    val leaderFfUid: String = "",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: List<String> = emptyList(),
    val memberFfUids: List<String> = emptyList(),
    val status: String = TeamStatus.FORMING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val modeEnum: TournamentMode get() = safeEnum(mode, TournamentMode.SQUAD)
    val statusEnum: TeamStatus get() = safeEnum(status, TeamStatus.FORMING)
}

@Keep
@IgnoreExtraProperties
data class Registration(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val mode: String = TournamentMode.SOLO.name,
    val userId: String = "",
    val playerName: String = "",
    val freeFireName: String = "",
    val freeFireUid: String = "",
    val teamId: String? = null,
    val teamName: String? = null,
    val memberUids: List<String> = emptyList(),
    val slotNumber: Long = 1L,
    val status: String = RegistrationStatus.CONFIRMED.name,
    val entryType: String = "FREE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val modeEnum: TournamentMode get() = safeEnum(mode, TournamentMode.SOLO)
    val statusEnum: RegistrationStatus get() = safeEnum(status, RegistrationStatus.CONFIRMED)
}

@Keep
@IgnoreExtraProperties
data class MatchSchedule(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val matchNumber: Long = 1L,
    val roundName: String = "",
    val mapName: String = "Bermuda",
    val mode: String = TournamentMode.SOLO.name,
    val scheduledTimeMillis: Long = 0L,
    val roomReleaseTimeMillis: Long = 0L,
    val status: String = MatchStatus.UPCOMING.name,
    val instructions: String = "",
    val roomConfigured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val modeEnum: TournamentMode get() = safeEnum(mode, TournamentMode.SOLO)
    val statusEnum: MatchStatus get() = safeEnum(status, MatchStatus.UPCOMING)
}

@Keep
@IgnoreExtraProperties
data class RoomCredential(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val matchId: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val instructions: String = "",
    val releaseTimeMillis: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchResult(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val matchId: String = "",
    val mode: String = TournamentMode.SOLO.name,
    val participantId: String = "",
    val participantName: String = "",
    val freeFireUid: String = "",
    val placement: Long = 1L,
    val kills: Long = 0L,
    val placementPoints: Long = 0L,
    val killPoints: Long = 0L,
    val totalPoints: Long = 0L,
    val booyah: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val modeEnum: TournamentMode get() = safeEnum(mode, TournamentMode.SOLO)
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = AnnouncementCategory.TOURNAMENT.name,
    val tournamentId: String? = null,
    val pinned: Boolean = false,
    val published: Boolean = true,
    // Optional date-only calendar entry selected by the Owner (epoch millis at local day start).
    val calendarDateMillis: Long? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = NotificationType.ANNOUNCEMENT.name,
    val targetUserId: String = "ALL",
    val tournamentId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val typeEnum: NotificationType get() = safeEnum(type, NotificationType.ANNOUNCEMENT)
}

@Keep
@IgnoreExtraProperties
data class PaymentTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val amountInr: Long = 0L,
    val currency: String = "INR",
    val status: String = PaymentStatus.DISABLED_PREVIEW.name,
    val refundStatus: String = RefundStatus.NONE.name,
    val provider: String = "NONE_DISABLED",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentAccount(
    @DocumentId val id: String = "",
    val accountHolderName: String = "",
    val onboardingStatus: String = "NOT_STARTED",
    val adultDeclarationVerified: Boolean = false,
    val settlementSchedule: String = "DISABLED",
    val paymentsEnabled: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val actorRole: String = "OWNER",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "",
    val email: String = "",
    val category: String = TicketCategory.OTHER.name,
    val subject: String = "",
    val message: String = "",
    val status: String = TicketStatus.OPEN.name,
    val adminReply: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: TicketStatus get() = safeEnum(status, TicketStatus.OPEN)
}
