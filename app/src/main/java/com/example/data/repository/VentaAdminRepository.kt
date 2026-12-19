package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.BOOTSTRAP_OWNER_EMAIL
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

fun calculateMatchScore(
    placement: Long,
    kills: Long,
    killPointsPerKill: Long,
    booyahBonus: Long,
    topThreeBonus: Long
): Triple<Long, Long, Long> {
    val safePlacement = placement.coerceIn(1L, 100L)
    val safeKills = kills.coerceIn(0L, 100L)
    val killPts = safeKills * killPointsPerKill.coerceAtLeast(0L)
    val placementPts = when (safePlacement) {
        1L -> booyahBonus.coerceAtLeast(0L)
        2L, 3L -> topThreeBonus.coerceAtLeast(0L)
        in 4L..6L -> 3L
        in 7L..10L -> 1L
        else -> 0L
    }
    return Triple(placementPts, killPts, placementPts + killPts)
}

class VentaAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Authentication required for staff operations.")
    }

    private fun isOwnerSession(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAP_OWNER_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun <T> safeAdminFlow(flow: Flow<T>, path: String, uid: String): Flow<T> =
        flow.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, OperationType.LIST, path)
            }
            throw error
        }

    fun observeMyAdminPermission(uid: String): Flow<AdminPermission?> = flow {
        val currentUid = requireUserId()
        check(currentUid == uid)
        val path = "admins/$uid"
        emitAll(
            safeAdminFlow(
                db.collection("admins").document(uid)
                    .snapshots()
                    .map { snap ->
                        if (snap.exists()) snap.toObject(AdminPermission::class.java, ServerTimestampBehavior.ESTIMATE)
                        else null
                    },
                path,
                currentUid
            )
        )
    }

    fun observeAllAdmins(): Flow<List<AdminPermission>> = flow {
        val uid = requireUserId()
        val path = "admins"
        emitAll(
            safeAdminFlow(
                db.collection(path).snapshots().map { snap ->
                    snap.toObjects(AdminPermission::class.java, ServerTimestampBehavior.ESTIMATE)
                },
                path,
                uid
            )
        )
    }

    fun observeAllTournamentsAdmin(): Flow<List<Tournament>> = flow {
        val uid = requireUserId()
        val path = "tournaments"
        emitAll(
            safeAdminFlow(
                db.collection(path).snapshots().map { snap ->
                    snap.toObjects(Tournament::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.startTimeMillis }
                },
                path,
                uid
            )
        )
    }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            safeAdminFlow(
                db.collection(path).snapshots().map { snap ->
                    snap.toObjects(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.totalPoints }
                },
                path,
                uid
            )
        )
    }

    fun observeAllRegistrationsAdmin(): Flow<List<Registration>> = flow {
        val uid = requireUserId()
        val path = "registrations"
        emitAll(
            safeAdminFlow(
                db.collection(path).snapshots().map { snap ->
                    snap.toObjects(Registration::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                },
                path,
                uid
            )
        )
    }

    fun observeAllMatchesAdmin(): Flow<List<MatchSchedule>> = flow {
        val uid = requireUserId()
        val path = "matches"
        emitAll(
            safeAdminFlow(
                db.collection(path).snapshots().map { snap ->
                    snap.toObjects(MatchSchedule::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.scheduledTimeMillis }
                },
                path,
                uid
            )
        )
    }

    fun observeAllResultsAdmin(): Flow<List<MatchResult>> = flow {
        val uid = requireUserId()
        val path = "results"
        emitAll(
            safeAdminFlow(
                db.collection(path).snapshots().map { snap ->
                    snap.toObjects(MatchResult::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.totalPoints }
                },
                path,
                uid
            )
        )
    }

    fun observeAllAnnouncementsAdmin(): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        val path = "announcements"
        emitAll(
            safeAdminFlow(
                db.collection(path).snapshots().map { snap ->
                    snap.toObjects(Announcement::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                },
                path,
                uid
            )
        )
    }

    fun observeAllPaymentTransactionsAdmin(): Flow<List<PaymentTransaction>> = flow {
        val uid = requireUserId()
        val path = "paymentTransactions"
        emitAll(
            safeAdminFlow(
                db.collection(path).snapshots().map { snap ->
                    snap.toObjects(PaymentTransaction::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                },
                path,
                uid
            )
        )
    }

    fun observePaymentAccount(): Flow<PaymentAccount?> = flow {
        val uid = requireUserId()
        val path = "paymentAccounts/primary"
        emitAll(
            safeAdminFlow(
                db.collection("paymentAccounts").document("primary")
                    .snapshots()
                    .map { snap ->
                        if (snap.exists()) snap.toObject(PaymentAccount::class.java, ServerTimestampBehavior.ESTIMATE)
                        else null
                    },
                path,
                uid
            )
        )
    }

    fun observeAllSupportTicketsAdmin(): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        val path = "supportTickets"
        emitAll(
            safeAdminFlow(
                db.collection(path).snapshots().map { snap ->
                    snap.toObjects(SupportTicket::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                },
                path,
                uid
            )
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        val path = "auditLogs"
        emitAll(
            safeAdminFlow(
                db.collection(path).snapshots().map { snap ->
                    snap.toObjects(AuditLog::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                },
                path,
                uid
            )
        )
    }

    private suspend fun writeAudit(action: String, targetType: String, targetId: String, summary: String) {
        val user = auth.currentUser ?: return
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        runCatching {
            db.collection("auditLogs").document(logId).set(
                mapOf(
                    "actorUid" to user.uid,
                    "actorEmail" to (user.email ?: "staff@venta"),
                    "actorRole" to if (isOwnerSession()) "OWNER" else "ADMIN",
                    "action" to action.take(80),
                    "targetType" to targetType.take(40),
                    "targetId" to targetId.take(128),
                    "summary" to summary.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun saveTournament(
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
        status: TournamentStatus
    ): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() }
            ?: "tour_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val path = "tournaments/$docId"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 3..80) { "Tournament name must be 3 to 80 characters" }
            require(maxSlots in 2L..100L) { "Slots must be between 2 and 100" }
            require(prizePoolText.trim().length in 1..60) { "Prize pool is required" }

            val docRef = db.collection("tournaments").document(docId)
            if (existingId.isNullOrBlank()) {
                val payload = mapOf(
                    "title" to cleanTitle,
                    "mode" to mode.name,
                    "game" to "FREE_FIRE",
                    "mapName" to mapName.trim().ifBlank { "Bermuda" }.take(30),
                    "entryType" to "FREE",
                    "entryFeeInr" to 0L,
                    "prizePoolText" to prizePoolText.trim().take(60),
                    "prizeFirst" to prizeFirst.trim().takeIf { it.isNotEmpty() }?.take(60),
                    "prizeSecond" to prizeSecond.trim().takeIf { it.isNotEmpty() }?.take(60),
                    "prizeThird" to prizeThird.trim().takeIf { it.isNotEmpty() }?.take(60),
                    "maxSlots" to maxSlots,
                    "filledSlots" to 0L,
                    "status" to status.name,
                    "published" to published,
                    "rulesText" to rulesText.trim().take(4000),
                    "bannerKey" to bannerKey.take(60),
                    "startTimeMillis" to startTimeMillis,
                    "registrationDeadlineMillis" to registrationDeadlineMillis,
                    "killPoints" to killPoints.coerceIn(0L, 50L),
                    "booyahBonus" to booyahBonus.coerceIn(0L, 100L),
                    "topThreeBonus" to topThreeBonus.coerceIn(0L, 100L),
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
                if (published && status == TournamentStatus.OPEN) {
                    sendBroadcastNotification(
                        title = "New ${mode.label} Cup: $cleanTitle",
                        body = "Free Fire (${mapName}) • Prize: $prizePoolText • $maxSlots slots open!",
                        type = NotificationType.NEW_TOURNAMENT,
                        targetUserId = "ALL",
                        tournamentId = docId
                    )
                }
                writeAudit("CREATE_TOURNAMENT", "TOURNAMENT", docId, "Created $cleanTitle (${mode.label})")
            } else {
                val updates = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "mode" to mode.name,
                    "mapName" to mapName.trim().ifBlank { "Bermuda" }.take(30),
                    "prizePoolText" to prizePoolText.trim().take(60),
                    "maxSlots" to maxSlots,
                    "status" to status.name,
                    "published" to published,
                    "rulesText" to rulesText.trim().take(4000),
                    "bannerKey" to bannerKey.take(60),
                    "startTimeMillis" to startTimeMillis,
                    "registrationDeadlineMillis" to registrationDeadlineMillis,
                    "killPoints" to killPoints.coerceIn(0L, 50L),
                    "booyahBonus" to booyahBonus.coerceIn(0L, 100L),
                    "topThreeBonus" to topThreeBonus.coerceIn(0L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (prizeFirst.isNotBlank()) updates["prizeFirst"] = prizeFirst.trim().take(60)
                if (prizeSecond.isNotBlank()) updates["prizeSecond"] = prizeSecond.trim().take(60)
                if (prizeThird.isNotBlank()) updates["prizeThird"] = prizeThird.trim().take(60)
                docRef.update(updates).await()
                if (status == TournamentStatus.CANCELLED) {
                    sendBroadcastNotification(
                        title = "Tournament Cancelled: $cleanTitle",
                        body = "This tournament has been cancelled by the organizer.",
                        type = NotificationType.CANCELLATION,
                        targetUserId = "ALL",
                        tournamentId = docId
                    )
                }
                writeAudit("UPDATE_TOURNAMENT", "TOURNAMENT", docId, "Updated $cleanTitle ($status)")
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTournament(tournamentId: String, title: String): Result<Unit> {
        val path = "tournaments/$tournamentId"
        return try {
            requireUserId()
            db.collection("tournaments").document(tournamentId).delete().await()
            writeAudit("DELETE_TOURNAMENT", "TOURNAMENT", tournamentId, "Deleted $title")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserSuspended(user: UserProfile, suspended: Boolean): Result<Unit> {
        val path = "users/${user.userId}"
        return try {
            requireUserId()
            db.collection("users").document(user.userId).update(
                mapOf(
                    "suspended" to suspended,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit(
                if (suspended) "SUSPEND_PLAYER" else "UNSUSPEND_PLAYER",
                "USER",
                user.userId,
                "${if (suspended) "Suspended" else "Restored"} ${user.freeFireName.ifBlank { user.displayName }}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRegistrationStatus(reg: Registration, status: RegistrationStatus): Result<Unit> {
        val path = "registrations/${reg.id}"
        return try {
            requireUserId()
            db.collection("registrations").document(reg.id).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit("UPDATE_REGISTRATION", "REGISTRATION", reg.id, "Set ${reg.freeFireName} to ${status.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMatchAndRoomCredentials(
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
        notifyPlayers: Boolean
    ): Result<String> {
        val matchDocId = existingMatchId?.takeIf { it.isNotBlank() }
            ?: "match_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val path = "matches/$matchDocId"
        return try {
            requireUserId()
            val hasRoom = roomId.isNotBlank() && roomPassword.isNotBlank()
            val matchRef = db.collection("matches").document(matchDocId)
            if (existingMatchId.isNullOrBlank()) {
                matchRef.set(
                    mapOf(
                        "tournamentId" to tournament.id,
                        "tournamentTitle" to tournament.title,
                        "matchNumber" to matchNumber.coerceIn(1L, 50L),
                        "roundName" to roundName.trim().ifBlank { "Match $matchNumber" }.take(50),
                        "mapName" to mapName.trim().ifBlank { tournament.mapName }.take(30),
                        "mode" to tournament.mode,
                        "scheduledTimeMillis" to scheduledTimeMillis,
                        "roomReleaseTimeMillis" to roomReleaseTimeMillis,
                        "status" to status.name,
                        "instructions" to instructions.trim().take(2000),
                        "roomConfigured" to hasRoom,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                matchRef.update(
                    mapOf(
                        "tournamentTitle" to tournament.title,
                        "matchNumber" to matchNumber.coerceIn(1L, 50L),
                        "roundName" to roundName.trim().ifBlank { "Match $matchNumber" }.take(50),
                        "mapName" to mapName.trim().ifBlank { tournament.mapName }.take(30),
                        "mode" to tournament.mode,
                        "scheduledTimeMillis" to scheduledTimeMillis,
                        "roomReleaseTimeMillis" to roomReleaseTimeMillis,
                        "status" to status.name,
                        "instructions" to instructions.trim().take(2000),
                        "roomConfigured" to hasRoom,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (hasRoom) {
                matchRef.collection("roomCredentials").document("secret").set(
                    mapOf(
                        "tournamentId" to tournament.id,
                        "matchId" to matchDocId,
                        "roomId" to roomId.trim().take(40),
                        "roomPassword" to roomPassword.trim().take(40),
                        "instructions" to instructions.trim().take(2000),
                        "releaseTimeMillis" to roomReleaseTimeMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (notifyPlayers && status == MatchStatus.ROOM_LIVE) {
                sendBroadcastNotification(
                    title = "Room Live: ${tournament.title}",
                    body = "$roundName Room ID & Password are now unlocked for registered players!",
                    type = NotificationType.ROOM_RELEASE,
                    targetUserId = "ALL",
                    tournamentId = tournament.id
                )
            }
            writeAudit("SAVE_MATCH", "MATCH", matchDocId, "Configured $roundName for ${tournament.title}")
            Result.success(matchDocId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMatch(matchId: String, roundName: String): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            db.collection("matches").document(matchId).delete().await()
            writeAudit("DELETE_MATCH", "MATCH", matchId, "Deleted match schedule $roundName")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMatchResult(
        tournament: Tournament,
        matchId: String,
        participantId: String,
        participantName: String,
        freeFireUid: String,
        placement: Long,
        kills: Long,
        published: Boolean
    ): Result<Unit> {
        val resultId = "res_${matchId}_${participantId.take(24)}"
        val path = "results/$resultId"
        return try {
            requireUserId()
            val safePlacement = placement.coerceIn(1L, 100L)
            val safeKills = kills.coerceIn(0L, 100L)
            val (placementPts, killPts, totalPts) = calculateMatchScore(
                placement = safePlacement,
                kills = safeKills,
                killPointsPerKill = tournament.killPoints,
                booyahBonus = tournament.booyahBonus,
                topThreeBonus = tournament.topThreeBonus
            )
            val booyah = safePlacement == 1L

            val resultRef = db.collection("results").document(resultId)
            val userRef = db.collection("users").document(participantId)
            var shouldNotify = false

            db.runTransaction { tx ->
                val previousResult = tx.get(resultRef)
                val userSnapshot = tx.get(userRef)
                val wasPublished = previousResult.getBoolean("published") == true
                val previousKills = if (wasPublished) previousResult.getLong("kills") ?: 0L else 0L
                val previousPoints = if (wasPublished) previousResult.getLong("totalPoints") ?: 0L else 0L
                val previousWin = wasPublished && previousResult.getBoolean("booyah") == true
                val previousMatches = if (wasPublished) 1L else 0L

                val resultPayload = mapOf(
                    "tournamentId" to tournament.id,
                    "tournamentTitle" to tournament.title,
                    "matchId" to matchId,
                    "mode" to tournament.mode,
                    "participantId" to participantId,
                    "participantName" to participantName.trim().take(60),
                    "freeFireUid" to freeFireUid.trim().take(20),
                    "placement" to safePlacement,
                    "kills" to safeKills,
                    "placementPoints" to placementPts,
                    "killPoints" to killPts,
                    "totalPoints" to totalPts,
                    "booyah" to booyah,
                    "published" to published,
                    "createdAt" to (previousResult.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.set(resultRef, resultPayload)

                if (userSnapshot.exists() && (wasPublished || published)) {
                    val currentMatches = userSnapshot.getLong("matchesPlayed") ?: 0L
                    val currentKills = userSnapshot.getLong("totalKills") ?: 0L
                    val currentWins = userSnapshot.getLong("wins") ?: 0L
                    val currentPoints = userSnapshot.getLong("totalPoints") ?: 0L
                    val nextMatches = (currentMatches + (if (published) 1L else 0L) - previousMatches).coerceAtLeast(0L)
                    val nextKills = (currentKills + (if (published) safeKills else 0L) - previousKills).coerceAtLeast(0L)
                    val nextWins = (currentWins + (if (published && booyah) 1L else 0L) - (if (previousWin) 1L else 0L)).coerceAtLeast(0L)
                    val nextPoints = (currentPoints + (if (published) totalPts else 0L) - previousPoints).coerceAtLeast(0L)
                    tx.update(
                        userRef,
                        mapOf(
                            "matchesPlayed" to nextMatches,
                            "totalKills" to nextKills,
                            "wins" to nextWins,
                            "totalPoints" to nextPoints,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                shouldNotify = published && !wasPublished
                null
            }.await()

            if (shouldNotify) {
                sendBroadcastNotification(
                    title = "Results Published: ${tournament.title}",
                    body = "$participantName scored $totalPts pts ($safeKills kills, #$safePlacement).",
                    type = NotificationType.RESULTS,
                    targetUserId = "ALL",
                    tournamentId = tournament.id
                )
            }
            writeAudit("SAVE_RESULT", "RESULT", resultId, "$participantName: $totalPts pts (#$safePlacement)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAnnouncement(
        title: String,
        body: String,
        category: AnnouncementCategory,
        pinned: Boolean,
        published: Boolean
    ): Result<Unit> {
        val id = "ann_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val path = "announcements/$id"
        return try {
            val uid = requireUserId()
            db.collection("announcements").document(id).set(
                mapOf(
                    "title" to title.trim().take(100),
                    "body" to body.trim().take(2000),
                    "category" to category.name,
                    "pinned" to pinned,
                    "published" to published,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (published) {
                sendBroadcastNotification(title.trim(), body.trim(), NotificationType.ANNOUNCEMENT, "ALL", null)
            }
            writeAudit("PUBLISH_ANNOUNCEMENT", "ANNOUNCEMENT", id, title.trim())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendBroadcastNotification(
        title: String,
        body: String,
        type: NotificationType,
        targetUserId: String,
        tournamentId: String?
    ): Result<Unit> {
        val id = "ntf_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "notifications/$id"
        return try {
            requireUserId()
            val payload = mapOf(
                "title" to title.trim().take(100),
                "body" to body.trim().take(1000),
                "type" to type.name,
                "targetUserId" to targetUserId,
                "tournamentId" to tournamentId,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("notifications").document(id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertAdminPermission(
        targetUser: UserProfile,
        manageTournaments: Boolean,
        managePlayers: Boolean,
        manageMatches: Boolean,
        manageResults: Boolean,
        manageContent: Boolean,
        managePayments: Boolean,
        manageSupport: Boolean
    ): Result<Unit> {
        val path = "admins/${targetUser.userId}"
        return try {
            val uid = requireUserId()
            val adminRef = db.collection("admins").document(targetUser.userId)
            val existing = adminRef.get().await()
            if (existing.exists()) {
                adminRef.update(
                    mapOf(
                        "email" to targetUser.email,
                        "displayName" to targetUser.displayName,
                        "manageTournaments" to manageTournaments,
                        "managePlayers" to managePlayers,
                        "manageMatches" to manageMatches,
                        "manageResults" to manageResults,
                        "manageContent" to manageContent,
                        "managePayments" to managePayments,
                        "manageSupport" to manageSupport,
                        "grantedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                adminRef.set(
                    mapOf(
                        "uid" to targetUser.userId,
                        "email" to targetUser.email,
                        "displayName" to targetUser.displayName,
                        "role" to "ADMIN",
                        "manageTournaments" to manageTournaments,
                        "managePlayers" to managePlayers,
                        "manageMatches" to manageMatches,
                        "manageResults" to manageResults,
                        "manageContent" to manageContent,
                        "managePayments" to managePayments,
                        "manageSupport" to manageSupport,
                        "grantedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            db.collection("users").document(targetUser.userId).update(
                mapOf("role" to "ADMIN", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAudit("GRANT_ADMIN", "ADMIN", targetUser.userId, "Updated staff permissions for ${targetUser.email}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeAdmin(adminUid: String, email: String): Result<Unit> {
        val path = "admins/$adminUid"
        return try {
            requireUserId()
            db.collection("admins").document(adminUid).delete().await()
            db.collection("users").document(adminUid).update(
                mapOf("role" to "PLAYER", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            writeAudit("REVOKE_ADMIN", "ADMIN", adminUid, "Revoked staff role for $email")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun savePaymentAccountSettings(
        accountHolderName: String,
        onboardingStatus: String,
        adultDeclarationVerified: Boolean,
        settlementSchedule: String
    ): Result<Unit> {
        val path = "paymentAccounts/primary"
        return try {
            val uid = requireUserId()
            db.collection("paymentAccounts").document("primary").set(
                mapOf(
                    "accountHolderName" to accountHolderName.trim().take(80),
                    "onboardingStatus" to onboardingStatus,
                    "adultDeclarationVerified" to adultDeclarationVerified,
                    "settlementSchedule" to settlementSchedule,
                    "paymentsEnabled" to false, // Strictly disabled until verified gateway onboarding
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit("UPDATE_PAYMENT_CONFIG", "PAYMENT_ACCOUNT", "primary", "Updated gateway onboarding metadata (payments disabled)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRefundStatus(tx: PaymentTransaction, status: RefundStatus): Result<Unit> {
        val path = "paymentTransactions/${tx.id}"
        return try {
            requireUserId()
            db.collection("paymentTransactions").document(tx.id).update(
                mapOf(
                    "refundStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit("UPDATE_REFUND", "PAYMENT_TX", tx.id, "Set refund status to ${status.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun replySupportTicket(ticket: SupportTicket, status: TicketStatus, reply: String): Result<Unit> {
        val path = "supportTickets/${ticket.id}"
        return try {
            requireUserId()
            db.collection("supportTickets").document(ticket.id).update(
                mapOf(
                    "status" to status.name,
                    "adminReply" to reply.trim().take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAudit("REPLY_TICKET", "SUPPORT", ticket.id, "Updated ticket to ${status.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
