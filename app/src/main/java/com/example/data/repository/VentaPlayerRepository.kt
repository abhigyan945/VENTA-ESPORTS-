package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Announcement
import com.example.data.model.AppNotification
import com.example.data.model.MatchResult
import com.example.data.model.MatchSchedule
import com.example.data.model.NotificationType
import com.example.data.model.PaymentTransaction
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.RoomCredential
import com.example.data.model.SupportTicket
import com.example.data.model.Team
import com.example.data.model.TeamStatus
import com.example.data.model.TicketCategory
import com.example.data.model.TicketStatus
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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

class VentaPlayerRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> safeSnapshotsErrorHandler(
        flow: Flow<T>,
        path: String,
        uid: String
    ): Flow<T> = flow.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile stream." }
        val path = "users/$userId"
        emitAll(
            safeSnapshotsErrorHandler(
                db.collection("users").document(userId)
                    .snapshots()
                    .map { snap ->
                        if (snap.exists()) {
                            snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                        } else null
                    },
                path,
                uid
            )
        )
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<UserProfile> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val shouldBeOwner = com.example.data.firebase.isBootstrapOwnerUser(user)
            if (existing.exists()) {
                var profile = existing.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid)
                if (shouldBeOwner && profile.role != UserRole.OWNER.name) {
                    runCatching {
                        docRef.update(
                            mapOf(
                                "role" to UserRole.OWNER.name,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        profile = profile.copy(role = UserRole.OWNER.name)
                    }
                }
                Result.success(profile)
            } else {
                val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "VentaPlayer").take(60)
                val safeEmail = (user.email?.takeIf { it.isNotBlank() } ?: "${uid}@users.venta").take(160)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to user.photoUrl?.toString()?.take(600),
                    "freeFireName" to "",
                    "freeFireUid" to "",
                    "role" to UserRole.PLAYER.name,
                    "suspended" to false,
                    "notificationsEnabled" to true,
                    "matchAlertsEnabled" to true,
                    "promoAlertsEnabled" to true,
                    "matchesPlayed" to 0L,
                    "totalKills" to 0L,
                    "wins" to 0L,
                    "totalPoints" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
                if (shouldBeOwner) {
                    runCatching {
                        docRef.update(
                            mapOf(
                                "role" to UserRole.OWNER.name,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
                val created = docRef.get().await()
                    .toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(
                        userId = uid,
                        displayName = safeName,
                        email = safeEmail,
                        role = if (shouldBeOwner) UserRole.OWNER.name else UserRole.PLAYER.name
                    )
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlayerProfile(
        displayName: String,
        freeFireName: String,
        freeFireUid: String,
        photoUrl: String?
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val trimmedName = displayName.trim()
            val trimmedFfName = freeFireName.trim()
            val trimmedFfUid = freeFireUid.trim()
            require(trimmedName.length in 1..60) { "Display name must be 1 to 60 characters" }
            require(trimmedFfName.length in 2..32) { "Free Fire IGN must be 2 to 32 characters" }
            require(trimmedFfUid.length in 5..20 && trimmedFfUid.all { it.isDigit() }) {
                "Free Fire UID must be 5 to 20 digits"
            }
            val updates = mutableMapOf<String, Any>(
                "displayName" to trimmedName,
                "freeFireName" to trimmedFfName,
                "freeFireUid" to trimmedFfUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoUrl.isNullOrBlank()) {
                updates["photoUrl"] = photoUrl.take(600)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationSettings(
        notificationsEnabled: Boolean,
        matchAlertsEnabled: Boolean,
        promoAlertsEnabled: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "notificationsEnabled" to notificationsEnabled,
                    "matchAlertsEnabled" to matchAlertsEnabled,
                    "promoAlertsEnabled" to promoAlertsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observePublishedTournaments(): Flow<List<Tournament>> = flow {
        val uid = requireUserId()
        val path = "tournaments"
        emitAll(
            safeSnapshotsErrorHandler(
                db.collection(path)
                    .whereEqualTo("published", true)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(Tournament::class.java, ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.startTimeMillis }
                    },
                path,
                uid
            )
        )
    }

    fun observeMyRegistrations(): Flow<List<Registration>> = flow {
        val uid = requireUserId()
        val path = "registrations"
        emitAll(
            safeSnapshotsErrorHandler(
                db.collection(path)
                    .whereArrayContains("memberUids", uid)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(Registration::class.java, ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    },
                path,
                uid
            )
        )
    }

    fun observeMyTeams(): Flow<List<Team>> = flow {
        val uid = requireUserId()
        val path = "teams"
        emitAll(
            safeSnapshotsErrorHandler(
                db.collection(path)
                    .whereArrayContains("memberUids", uid)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(Team::class.java, ServerTimestampBehavior.ESTIMATE)
                    },
                path,
                uid
            )
        )
    }

    suspend fun createTeam(
        teamName: String,
        tag: String,
        mode: TournamentMode,
        profile: UserProfile
    ): Result<Team> {
        var path = "teams"
        return try {
            val uid = requireUserId()
            require(mode == TournamentMode.DUO || mode == TournamentMode.SQUAD) {
                "Teams are only for Duo or Squad mode"
            }
            require(profile.freeFireName.length >= 2 && profile.freeFireUid.length >= 5) {
                "Complete your Free Fire IGN and UID in Profile first"
            }
            val cleanName = teamName.trim()
            val cleanTag = tag.trim().uppercase()
            require(cleanName.length in 2..40) { "Team name must be 2 to 40 characters" }
            require(cleanTag.length in 2..8) { "Team tag must be 2 to 8 characters" }

            val code = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
            val teamId = "team_$code"
            path = "teams/$teamId"

            val payload = mapOf(
                "teamName" to cleanName,
                "tag" to cleanTag,
                "mode" to mode.name,
                "leaderUid" to uid,
                "leaderName" to profile.freeFireName,
                "leaderFfUid" to profile.freeFireUid,
                "inviteCode" to code,
                "memberUids" to listOf(uid),
                "memberNames" to listOf(profile.freeFireName),
                "memberFfUids" to listOf(profile.freeFireUid),
                "status" to TeamStatus.FORMING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("teams").document(teamId).set(payload).await()
            val created = db.collection("teams").document(teamId).get().await()
                .toObject(Team::class.java, ServerTimestampBehavior.ESTIMATE)
                ?: Team(id = teamId, teamName = cleanName, tag = cleanTag, inviteCode = code)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinTeamByInviteCode(inviteCode: String, profile: UserProfile): Result<Team> {
        val code = inviteCode.trim().uppercase().removePrefix("TEAM_")
        val teamId = "team_$code"
        val path = "teams/$teamId"
        return try {
            val uid = requireUserId()
            require(code.length in 4..16 && code.all { it.isLetterOrDigit() }) {
                "Enter a valid team invite code"
            }
            require(profile.freeFireName.length >= 2 && profile.freeFireUid.length >= 5) {
                "Set your Free Fire IGN and UID in Profile before joining a team"
            }
            val teamRef = db.collection("teams").document(teamId)
            val updated = db.runTransaction { tx ->
                val snap = tx.get(teamRef)
                if (!snap.exists()) throw IllegalStateException("Team code not found")
                val team = snap.toObject(Team::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Invalid team record")
                if (uid in team.memberUids) throw IllegalStateException("You are already in this team")
                val maxSize = team.modeEnum.teamSize
                if (team.memberUids.size >= maxSize || team.statusEnum != TeamStatus.FORMING) {
                    throw IllegalStateException("This team roster is already full or locked")
                }
                val newUids = team.memberUids + uid
                val newNames = team.memberNames + profile.freeFireName
                val newFfUids = team.memberFfUids + profile.freeFireUid
                val newStatus = if (newUids.size >= maxSize) TeamStatus.READY.name else TeamStatus.FORMING.name

                tx.update(
                    teamRef,
                    mapOf(
                        "memberUids" to newUids,
                        "memberNames" to newNames,
                        "memberFfUids" to newFfUids,
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                team.copy(
                    memberUids = newUids,
                    memberNames = newNames,
                    memberFfUids = newFfUids,
                    status = newStatus
                )
            }.await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun registerForTournamentTransaction(
        tournament: Tournament,
        profile: UserProfile,
        team: Team?
    ): Result<Registration> {
        var path = "registrations"
        return try {
            val uid = requireUserId()
            if (profile.suspended) {
                throw IllegalStateException("Your account is currently suspended from tournaments.")
            }
            require(profile.freeFireName.length >= 2 && profile.freeFireUid.length >= 5) {
                "Complete your Free Fire IGN and UID in Profile before registering"
            }

            val mode = tournament.modeEnum
            if (mode == TournamentMode.DUO || mode == TournamentMode.SQUAD) {
                requireNotNull(team) { "Select or form a ${mode.label} team first" }
                require(team.modeEnum == mode) { "Selected team mode must match ${mode.label}" }
                require(team.leaderUid == uid) { "Only the Team Leader can register the ${mode.label} team" }
                require(team.memberUids.size == mode.teamSize) {
                    "${mode.label} registration requires exactly ${mode.teamSize} players (${team.memberUids.size}/${mode.teamSize})"
                }
            }

            val regId = "${uid}_${tournament.id}"
            path = "registrations/$regId"
            val tournamentRef = db.collection("tournaments").document(tournament.id)
            val regRef = db.collection("registrations").document(regId)
            val memberUids = if (mode == TournamentMode.SOLO) listOf(uid) else team!!.memberUids

            val resultReg = db.runTransaction { tx ->
                val tourSnap = tx.get(tournamentRef)
                if (!tourSnap.exists()) throw IllegalStateException("Tournament not found")
                val liveTour = tourSnap.toObject(Tournament::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Invalid tournament data")

                if (!liveTour.published || liveTour.status != "OPEN") {
                    throw IllegalStateException("Tournament registration is not open (${liveTour.status})")
                }
                if (liveTour.registrationDeadlineMillis > 0 &&
                    System.currentTimeMillis() > liveTour.registrationDeadlineMillis
                ) {
                    throw IllegalStateException("Registration deadline has passed")
                }
                if (liveTour.filledSlots >= liveTour.maxSlots) {
                    throw IllegalStateException("All tournament slots are full")
                }
                val existingReg = tx.get(regRef)
                if (existingReg.exists()) {
                    throw IllegalStateException("Duplicate registration blocked: you already registered")
                }

                val newFilled = liveTour.filledSlots + 1L
                val nextStatus = if (newFilled >= liveTour.maxSlots) "FULL" else "OPEN"

                val regPayload = mutableMapOf<String, Any>(
                    "tournamentId" to liveTour.id,
                    "tournamentTitle" to liveTour.title,
                    "mode" to liveTour.mode,
                    "userId" to uid,
                    "playerName" to profile.displayName,
                    "freeFireName" to profile.freeFireName,
                    "freeFireUid" to profile.freeFireUid,
                    "memberUids" to memberUids,
                    "slotNumber" to newFilled,
                    "status" to RegistrationStatus.CONFIRMED.name,
                    "entryType" to "FREE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (team != null) {
                    regPayload["teamId"] = team.id
                    regPayload["teamName"] = "[${team.tag}] ${team.teamName}"
                }

                tx.set(regRef, regPayload)

                memberUids.forEach { memberUid ->
                    val eligibleRef = tournamentRef.collection("eligiblePlayers").document(memberUid)
                    tx.set(
                        eligibleRef,
                        mapOf(
                            "userId" to memberUid,
                            "tournamentId" to liveTour.id,
                            "registrationId" to regId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.update(
                    tournamentRef,
                    mapOf(
                        "filledSlots" to newFilled,
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                Registration(
                    id = regId,
                    tournamentId = liveTour.id,
                    tournamentTitle = liveTour.title,
                    mode = liveTour.mode,
                    userId = uid,
                    playerName = profile.displayName,
                    freeFireName = profile.freeFireName,
                    freeFireUid = profile.freeFireUid,
                    teamId = team?.id,
                    teamName = team?.let { "[${it.tag}] ${it.teamName}" },
                    memberUids = memberUids,
                    slotNumber = newFilled,
                    status = RegistrationStatus.CONFIRMED.name,
                    entryType = "FREE"
                )
            }.await()

            // Create confirmation notification (best-effort)
            val notifId = "reg_${regId}_${System.currentTimeMillis()}"
            runCatching {
                db.collection("notifications").document(notifId).set(
                    mapOf(
                        "title" to "Slot #${resultReg.slotNumber} Confirmed",
                        "body" to "You are registered for ${tournament.title} (${tournament.mode}). Check Match Details for Room ID release.",
                        "type" to NotificationType.REGISTRATION.name,
                        "targetUserId" to uid,
                        "tournamentId" to tournament.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(resultReg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelRegistration(registration: Registration): Result<Unit> {
        val path = "registrations/${registration.id}"
        return try {
            val uid = requireUserId()
            check(registration.userId == uid) { "Only the registration owner can cancel" }
            val regRef = db.collection("registrations").document(registration.id)
            val tourRef = db.collection("tournaments").document(registration.tournamentId)
            db.runTransaction { tx ->
                val tourSnap = tx.get(tourRef)
                val regSnap = tx.get(regRef)
                if (!regSnap.exists()) throw IllegalStateException("Registration not found")
                val liveTour = tourSnap.toObject(Tournament::class.java, ServerTimestampBehavior.ESTIMATE)
                tx.update(
                    regRef,
                    mapOf(
                        "status" to RegistrationStatus.CANCELLED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (liveTour != null && (liveTour.status == "OPEN" || liveTour.status == "FULL")) {
                    val newFilled = (liveTour.filledSlots - 1L).coerceAtLeast(0L)
                    tx.update(
                        tourRef,
                        mapOf(
                            "filledSlots" to newFilled,
                            "status" to "OPEN",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.delete(tourRef.collection("eligiblePlayers").document(uid))
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMatches(): Flow<List<MatchSchedule>> = flow {
        val uid = requireUserId()
        val path = "matches"
        emitAll(
            safeSnapshotsErrorHandler(
                db.collection(path)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(MatchSchedule::class.java, ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.scheduledTimeMillis }
                    },
                path,
                uid
            )
        )
    }

    suspend fun fetchRoomCredentials(matchId: String): Result<RoomCredential?> {
        val path = "matches/$matchId/roomCredentials/secret"
        return try {
            requireUserId()
            val snap = db.collection("matches")
                .document(matchId)
                .collection("roomCredentials")
                .document("secret")
                .get()
                .await()
            val cred = if (snap.exists()) {
                snap.toObject(RoomCredential::class.java, ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(cred)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observePublishedResults(): Flow<List<MatchResult>> = flow {
        val uid = requireUserId()
        val path = "results"
        emitAll(
            safeSnapshotsErrorHandler(
                db.collection(path)
                    .whereEqualTo("published", true)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(MatchResult::class.java, ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.totalPoints }
                    },
                path,
                uid
            )
        )
    }

    fun observePublishedAnnouncements(): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        val path = "announcements"
        emitAll(
            safeSnapshotsErrorHandler(
                db.collection(path)
                    .whereEqualTo("published", true)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(Announcement::class.java, ServerTimestampBehavior.ESTIMATE)
                            .sortedWith(compareByDescending<Announcement> { it.pinned }.thenByDescending { it.createdAt?.seconds ?: 0L })
                    },
                path,
                uid
            )
        )
    }

    fun observeNotifications(): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        val path = "notifications"
        emitAll(
            safeSnapshotsErrorHandler(
                db.collection(path)
                    .whereIn("targetUserId", listOf(uid, "ALL"))
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    },
                path,
                uid
            )
        )
    }

    fun observeMyPaymentTransactions(): Flow<List<PaymentTransaction>> = flow {
        val uid = requireUserId()
        val path = "paymentTransactions"
        emitAll(
            safeSnapshotsErrorHandler(
                db.collection(path)
                    .whereEqualTo("userId", uid)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(PaymentTransaction::class.java, ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    },
                path,
                uid
            )
        )
    }

    fun observeMySupportTickets(): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        val path = "supportTickets"
        emitAll(
            safeSnapshotsErrorHandler(
                db.collection(path)
                    .whereEqualTo("userId", uid)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(SupportTicket::class.java, ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    },
                path,
                uid
            )
        )
    }

    suspend fun submitSupportTicket(
        profile: UserProfile,
        category: TicketCategory,
        subject: String,
        message: String
    ): Result<Unit> {
        val ticketId = "tkt_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "supportTickets/$ticketId"
        return try {
            val uid = requireUserId()
            val cleanSubject = subject.trim()
            val cleanMessage = message.trim()
            require(cleanSubject.length in 3..120) { "Subject must be 3 to 120 characters" }
            require(cleanMessage.length in 5..2000) { "Message must be 5 to 2000 characters" }
            val payload = mapOf(
                "userId" to uid,
                "playerName" to (profile.freeFireName.ifBlank { profile.displayName }).take(60),
                "email" to profile.email.take(160),
                "category" to category.name,
                "subject" to cleanSubject,
                "message" to cleanMessage,
                "status" to TicketStatus.OPEN.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("supportTickets").document(ticketId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
