package com.example.data

import android.content.Context
import com.example.R
import com.example.chess.ChessPosition
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs
import kotlin.random.Random

class ChessClubRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Musisz być zalogowany przez Google.")

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val defaultNick = user.displayName
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?.take(24)
                    ?: "Szachista"
                val payload = mapOf(
                    "userId" to uid,
                    "nickname" to defaultNick,
                    "avatarKey" to AvatarPreset.KNIGHT.key,
                    "elo" to 1000L,
                    "bulletElo" to 1000L,
                    "blitzElo" to 1000L,
                    "rapidElo" to 1000L,
                    "rank" to ChessRank.NONE.code,
                    "isRankManual" to false,
                    "wins" to 0L,
                    "losses" to 0L,
                    "draws" to 0L,
                    "boardTheme" to "WALNUT",
                    "pieceStyle" to "CLASSIC",
                    "banned" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeIsAdmin(user: FirebaseUser): Flow<Boolean> = callbackFlow {
        val matchesAdminEmail = user.email?.equals(ADMIN_EMAIL, ignoreCase = true) == true ||
            user.providerData.any { it.email?.equals(ADMIN_EMAIL, ignoreCase = true) == true }
        if (matchesAdminEmail && user.isEmailVerified) {
            trySend(true)
            awaitClose { }
            return@callbackFlow
        }
        val docRef = db.collection("admins").document(user.uid)
        val reg = docRef.addSnapshotListener { snap, err ->
            if (err != null) {
                trySend(false)
                return@addSnapshotListener
            }
            trySend(snap?.exists() == true)
        }
        awaitClose { reg.remove() }
    }

    fun observeAdminUids(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "admins"
        emitAll(
            db.collection("admins")
                .whereGreaterThan("createdAt", Timestamp(0, 0))
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeLeaderboard(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .whereGreaterThanOrEqualTo("elo", 0L)
                .orderBy("elo", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeOpenMatches(): Flow<List<ChessMatch>> = flow {
        val uid = requireUserId()
        val path = "matches"
        emitAll(
            db.collection("matches")
                .whereEqualTo("status", "WAITING")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChessMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyMatches(uid: String): Flow<List<ChessMatch>> = flow {
        val path = "matches"
        emitAll(
            db.collection("matches")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChessMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMatch(matchId: String): Flow<ChessMatch?> = flow {
        val uid = requireUserId()
        val path = "matches/$matchId"
        emitAll(
            db.collection("matches").document(matchId)
                .snapshots()
                .map { it.toObject(ChessMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeMatchChat(matchId: String): Flow<List<MatchChatMessage>> = flow {
        val uid = requireUserId()
        val path = "matches/$matchId/chat"
        emitAll(
            db.collection("matches").document(matchId)
                .collection("chat")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTournaments(): Flow<List<Tournament>> = flow {
        val uid = requireUserId()
        val path = "tournaments"
        emitAll(
            db.collection("tournaments")
                .whereGreaterThanOrEqualTo("maxPlayers", 2L)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTournament(tournamentId: String): Flow<Tournament?> = flow {
        val uid = requireUserId()
        val path = "tournaments/$tournamentId"
        emitAll(
            db.collection("tournaments").document(tournamentId)
                .snapshots()
                .map { it.toObject(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeTournamentStandings(tournamentId: String): Flow<List<TournamentStanding>> = flow {
        val uid = requireUserId()
        val path = "tournaments/$tournamentId/standings"
        emitAll(
            db.collection("tournaments").document(tournamentId)
                .collection("standings")
                .whereEqualTo("tournamentId", tournamentId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentStanding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<TournamentStanding> { it.pointsHalf }
                                .thenByDescending { it.wins }
                                .thenByDescending { it.eloSnapshot }
                        )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTournamentPairings(tournamentId: String): Flow<List<TournamentPairing>> = flow {
        val uid = requireUserId()
        val path = "tournaments/$tournamentId/pairings"
        emitAll(
            db.collection("tournaments").document(tournamentId)
                .collection("pairings")
                .whereEqualTo("tournamentId", tournamentId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentPairing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.round }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeIrlLogs(): Flow<List<IrlLog>> = flow {
        val uid = requireUserId()
        val path = "irl_logs"
        emitAll(
            db.collection("irl_logs")
                .whereGreaterThan("createdAt", Timestamp(0, 0))
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(IrlLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun updateProfile(
        nickname: String,
        avatarKey: String,
        avatarBase64: String?
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val trimmed = nickname.trim()
            require(trimmed.length in 1..24) { "Nick musi mieć od 1 do 24 znaków." }
            path = "users/$uid"
            val payload = mutableMapOf<String, Any>(
                "nickname" to trimmed,
                "avatarKey" to avatarKey,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarBase64 != null && avatarBase64.length <= 80000) {
                payload["avatarBase64"] = avatarBase64
            } else if (avatarBase64 == "") {
                payload["avatarBase64"] = ""
            }
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCustomization(boardTheme: String, pieceStyle: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "boardTheme" to boardTheme,
                    "pieceStyle" to pieceStyle,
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

    suspend fun recordPuzzleSolved(currentCount: Long): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "puzzlesSolved" to (currentCount.coerceAtLeast(0L) + 1L),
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

    suspend fun createMatch(
        creator: UserProfile,
        playAsWhite: Boolean,
        timeControlMinutes: Long,
        incrementSeconds: Long = 0L,
        timeCategory: TimeCategory = TimeCategory.fromMinutes(timeControlMinutes),
        challengedUser: UserProfile? = null,
        rematchFromId: String? = null
    ): Result<String> {
        var path = "matches"
        return try {
            val uid = requireUserId()
            check(uid == creator.userId)
            val docRef = db.collection("matches").document()
            path = docRef.path
            val code = generateCode(if (challengedUser != null) "WZ" else "SZ")
            val initialMs = timeControlMinutes * 60_000L
            val creatorModeElo = creator.eloFor(timeCategory)
            val challengedModeElo = challengedUser?.eloFor(timeCategory) ?: 1000L
            val waitingLabel = if (challengedUser != null) {
                "Wyzwany: ${challengedUser.nickname}".take(40)
            } else {
                "Oczekiwanie..."
            }
            val payload = mutableMapOf<String, Any>(
                "inviteCode" to code,
                "createdBy" to uid,
                "whiteId" to if (playAsWhite) uid else "",
                "blackId" to if (playAsWhite) "" else uid,
                "whiteName" to if (playAsWhite) creator.nickname else waitingLabel,
                "blackName" to if (playAsWhite) waitingLabel else creator.nickname,
                "whiteElo" to if (playAsWhite) creatorModeElo else challengedModeElo,
                "blackElo" to if (playAsWhite) challengedModeElo else creatorModeElo,
                "whiteRank" to if (playAsWhite) creator.rank else (challengedUser?.rank ?: ChessRank.NONE.code),
                "blackRank" to if (playAsWhite) (challengedUser?.rank ?: ChessRank.NONE.code) else creator.rank,
                "participantUids" to listOf(uid),
                "status" to "WAITING",
                "fen" to ChessPosition.INITIAL_FEN,
                "turn" to "w",
                "moves" to emptyList<String>(),
                "lastMove" to "",
                "timeCategory" to timeCategory.code,
                "timeControlMinutes" to timeControlMinutes,
                "incrementSeconds" to incrementSeconds.coerceIn(0L, 120L),
                "whiteTimeMs" to initialMs,
                "blackTimeMs" to initialMs,
                "result" to "NONE",
                "resultReason" to "NONE",
                "eloApplied" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (challengedUser != null) {
                payload["challengedUid"] = challengedUser.userId
                payload["challengedName"] = challengedUser.nickname.take(40)
            }
            if (!rematchFromId.isNullOrBlank()) {
                payload["rematchFromId"] = rematchFromId
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun findOrCreateEloMatchedGame(
        player: UserProfile,
        timeCategory: TimeCategory = TimeCategory.BLITZ,
        maxEloDiff: Long = 250L
    ): Result<Pair<String, Boolean>> {
        return try {
            val uid = requireUserId()
            check(uid == player.userId)
            val playerCatElo = player.eloFor(timeCategory)
            val snap = db.collection("matches")
                .whereEqualTo("status", "WAITING")
                .get()
                .await()
            val candidates = snap.documents
                .mapNotNull { it.toObject(ChessMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .filter {
                    uid !in it.participantUids &&
                        it.challengedUid.isNullOrBlank() &&
                        it.resolvedTimeCategory() == timeCategory
                }
                .map { match ->
                    val hostElo = if (match.whiteId.isNotBlank()) match.whiteElo else match.blackElo
                    match to abs(hostElo - playerCatElo)
                }
                .sortedBy { it.second }

            val best = candidates.firstOrNull { it.second <= maxEloDiff }?.first
            if (best != null) {
                val joinedId = joinMatch(best, player).getOrThrow()
                Result.success(joinedId to true)
            } else {
                val playAsWhite = Random.nextBoolean()
                val createdId = createMatch(
                    creator = player,
                    playAsWhite = playAsWhite,
                    timeControlMinutes = timeCategory.defaultMinutes,
                    incrementSeconds = timeCategory.defaultIncrementSeconds,
                    timeCategory = timeCategory
                ).getOrThrow()
                Result.success(createdId to false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "matches")
            Result.failure(e)
        }
    }

    suspend fun joinMatchByCode(code: String, joiner: UserProfile): Result<String> {
        val clean = code.trim().uppercase()
        return try {
            requireUserId()
            require(clean.length >= 4) { "Podaj poprawny kod partii." }
            val querySnap = db.collection("matches")
                .whereEqualTo("status", "WAITING")
                .whereEqualTo("inviteCode", clean)
                .limit(1)
                .get()
                .await()
            val match = querySnap.documents.firstOrNull()
                ?.toObject(ChessMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Nie znaleziono otwartej partii o kodzie $clean."))
            joinMatch(match, joiner)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "matches")
            Result.failure(e)
        }
    }

    suspend fun joinMatch(match: ChessMatch, joiner: UserProfile): Result<String> {
        val path = "matches/${match.id}"
        return try {
            val uid = requireUserId()
            if (uid in match.participantUids) return Result.success(match.id)
            require(match.status == "WAITING") { "Ta partia nie jest już otwarta." }
            val joinAsWhite = match.whiteId.isBlank()
            val catElo = joiner.eloFor(match.resolvedTimeCategory())
            val updates = mutableMapOf<String, Any>(
                "participantUids" to (match.participantUids + uid).distinct().take(2),
                "status" to "ACTIVE",
                "lastMoveAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (joinAsWhite) {
                updates["whiteId"] = uid
                updates["whiteName"] = joiner.nickname
                updates["whiteElo"] = catElo
                updates["whiteRank"] = joiner.rank
            } else {
                updates["blackId"] = uid
                updates["blackName"] = joiner.nickname
                updates["blackElo"] = catElo
                updates["blackRank"] = joiner.rank
            }
            db.collection("matches").document(match.id).update(updates).await()
            Result.success(match.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelWaitingMatch(matchId: String): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            db.collection("matches").document(matchId).update(
                mapOf(
                    "status" to "CANCELLED",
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

    suspend fun submitMove(
        match: ChessMatch,
        newFen: String,
        nextTurn: String,
        sanMove: String,
        uciMove: String,
        whiteTimeMs: Long,
        blackTimeMs: Long,
        terminalResult: String?, // null if game continues; otherwise WHITE_WIN / BLACK_WIN / DRAW
        terminalReason: String?
    ): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            requireUserId()
            if (terminalResult != null && terminalReason != null) {
                return finishMatchAndSettleElo(
                    match = match,
                    newFen = newFen,
                    nextTurn = nextTurn,
                    updatedMoves = (match.moves + sanMove).takeLast(500),
                    lastMove = uciMove,
                    whiteTimeMs = whiteTimeMs,
                    blackTimeMs = blackTimeMs,
                    result = terminalResult,
                    reason = terminalReason
                )
            }
            db.collection("matches").document(match.id).update(
                mapOf(
                    "fen" to newFen,
                    "turn" to nextTurn,
                    "moves" to (match.moves + sanMove).takeLast(500),
                    "lastMove" to uciMove,
                    "whiteTimeMs" to whiteTimeMs.coerceAtLeast(0L),
                    "blackTimeMs" to blackTimeMs.coerceAtLeast(0L),
                    "lastMoveAt" to FieldValue.serverTimestamp(),
                    "drawOfferedBy" to "",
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

    suspend fun offerDraw(matchId: String): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            val uid = requireUserId()
            db.collection("matches").document(matchId).update(
                mapOf(
                    "drawOfferedBy" to uid,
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

    suspend fun declineDraw(matchId: String): Result<Unit> {
        val path = "matches/$matchId"
        return try {
            requireUserId()
            db.collection("matches").document(matchId).update(
                mapOf(
                    "drawOfferedBy" to "",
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

    suspend fun sendMatchChat(
        match: ChessMatch,
        sender: UserProfile,
        text: String
    ): Result<Unit> {
        val path = "matches/${match.id}/chat"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(80)
            require(cleanText.isNotEmpty()) { "Wiadomość nie może być pusta." }
            require(uid in match.participantUids) { "Tylko uczestnicy mogą pisać na czacie." }
            db.collection("matches").document(match.id).collection("chat").document().set(
                mapOf(
                    "matchId" to match.id,
                    "senderId" to uid,
                    "senderName" to sender.nickname.take(40).ifBlank { "Szachista" },
                    "text" to cleanText,
                    "participantUids" to match.participantUids,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun finishMatchAndSettleElo(
        match: ChessMatch,
        newFen: String = match.fen,
        nextTurn: String = match.turn,
        updatedMoves: List<String> = match.moves,
        lastMove: String = match.lastMove,
        whiteTimeMs: Long = match.whiteTimeMs,
        blackTimeMs: Long = match.blackTimeMs,
        result: String,
        reason: String
    ): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            requireUserId()
            if (match.eloApplied) return Result.success(Unit)
            val whiteSnap = db.collection("users").document(match.whiteId).get().await()
            val blackSnap = db.collection("users").document(match.blackId).get().await()
            val whiteUser = whiteSnap.toObject(UserProfile::class.java)
                ?: return Result.failure(IllegalStateException("Brak profilu białych."))
            val blackUser = blackSnap.toObject(UserProfile::class.java)
                ?: return Result.failure(IllegalStateException("Brak profilu czarnych."))

            val batch = db.batch()
            val matchRef = db.collection("matches").document(match.id)
            batch.update(
                matchRef,
                mapOf(
                    "fen" to newFen,
                    "turn" to nextTurn,
                    "moves" to updatedMoves,
                    "lastMove" to lastMove,
                    "whiteTimeMs" to whiteTimeMs.coerceAtLeast(0L),
                    "blackTimeMs" to blackTimeMs.coerceAtLeast(0L),
                    "drawOfferedBy" to "",
                    "status" to "FINISHED",
                    "result" to result,
                    "resultReason" to reason,
                    "eloApplied" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val category = match.resolvedTimeCategory()
            if (whiteUser.userId != blackUser.userId) {
                batch.update(
                    db.collection("users").document(whiteUser.userId),
                    buildSettlementMap(whiteUser, result == "WHITE_WIN", result == "BLACK_WIN", result == "DRAW", match.id, category)
                )
                batch.update(
                    db.collection("users").document(blackUser.userId),
                    buildSettlementMap(blackUser, result == "BLACK_WIN", result == "WHITE_WIN", result == "DRAW", match.id, category)
                )
            }
            batch.commit().await()

            // Sync tournament pairing & standings if part of a tournament
            val tid = match.tournamentId
            val pid = match.pairingId
            if (!tid.isNullOrBlank() && !pid.isNullOrBlank()) {
                syncTournamentAfterMatch(tid, pid, match.whiteId, match.blackId, result)
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun buildSettlementMap(
        user: UserProfile,
        won: Boolean,
        lost: Boolean,
        draw: Boolean,
        matchId: String,
        category: TimeCategory
    ): Map<String, Any> {
        val newElo = when {
            won -> user.elo + 9L
            lost -> (user.elo - 6L).coerceAtLeast(0L)
            else -> user.elo
        }
        val currentCatElo = user.eloFor(category)
        val newCatElo = when {
            won -> currentCatElo + 9L
            lost -> (currentCatElo - 6L).coerceAtLeast(0L)
            else -> currentCatElo
        }
        val catField = when (category) {
            TimeCategory.BULLET -> "bulletElo"
            TimeCategory.BLITZ -> "blitzElo"
            TimeCategory.RAPID -> "rapidElo"
        }
        val newRank = if (user.isRankManual) {
            user.rank
        } else {
            ChessRank.forElo(newElo).code
        }
        return mapOf(
            "elo" to newElo,
            catField to newCatElo,
            "rank" to newRank,
            "wins" to if (won) user.wins + 1L else user.wins,
            "losses" to if (lost) user.losses + 1L else user.losses,
            "draws" to if (draw) user.draws + 1L else user.draws,
            "lastMatchId" to matchId,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private suspend fun syncTournamentAfterMatch(
        tournamentId: String,
        pairingId: String,
        whiteId: String,
        blackId: String,
        result: String
    ) {
        try {
            val tourRef = db.collection("tournaments").document(tournamentId)
            val pairingRef = tourRef.collection("pairings").document(pairingId)
            val whiteStRef = tourRef.collection("standings").document(whiteId)
            val blackStRef = tourRef.collection("standings").document(blackId)

            val whiteSt = whiteStRef.get().await().toObject(TournamentStanding::class.java)
            val blackSt = blackStRef.get().await().toObject(TournamentStanding::class.java)
            val pairingSnap = pairingRef.get().await().toObject(TournamentPairing::class.java)
            if (pairingSnap?.status == "FINISHED") return

            val batch = db.batch()
            batch.update(
                pairingRef,
                mapOf(
                    "status" to "FINISHED",
                    "result" to result,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (whiteSt != null) {
                val won = result == "WHITE_WIN"
                val lost = result == "BLACK_WIN"
                val draw = result == "DRAW"
                batch.update(
                    whiteStRef,
                    mapOf(
                        "pointsHalf" to whiteSt.pointsHalf + when {
                            won -> 2L
                            draw -> 1L
                            else -> 0L
                        },
                        "wins" to if (won) whiteSt.wins + 1L else whiteSt.wins,
                        "draws" to if (draw) whiteSt.draws + 1L else whiteSt.draws,
                        "losses" to if (lost) whiteSt.losses + 1L else whiteSt.losses,
                        "eliminated" to (whiteSt.eliminated || lost),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (blackSt != null) {
                val won = result == "BLACK_WIN"
                val lost = result == "WHITE_WIN"
                val draw = result == "DRAW"
                batch.update(
                    blackStRef,
                    mapOf(
                        "pointsHalf" to blackSt.pointsHalf + when {
                            won -> 2L
                            draw -> 1L
                            else -> 0L
                        },
                        "wins" to if (won) blackSt.wins + 1L else blackSt.wins,
                        "draws" to if (draw) blackSt.draws + 1L else blackSt.draws,
                        "losses" to if (lost) blackSt.losses + 1L else blackSt.losses,
                        "eliminated" to (blackSt.eliminated || lost),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "tournaments/$tournamentId/pairings/$pairingId")
        }
    }

    suspend fun createTournament(
        creator: UserProfile,
        name: String,
        format: String,
        timeControlMinutes: Long,
        maxPlayers: Long
    ): Result<String> {
        var path = "tournaments"
        return try {
            val uid = requireUserId()
            val trimmed = name.trim()
            require(trimmed.length in 2..40) { "Nazwa turnieju musi mieć 2–40 znaków." }
            val tourRef = db.collection("tournaments").document()
            path = tourRef.path
            val code = generateCode("TR")
            val batch = db.batch()
            batch.set(
                tourRef,
                mapOf(
                    "name" to trimmed,
                    "code" to code,
                    "creatorId" to uid,
                    "creatorName" to creator.nickname,
                    "format" to format,
                    "timeControlMinutes" to timeControlMinutes,
                    "maxPlayers" to maxPlayers.coerceIn(2L, 16L),
                    "status" to "REGISTRATION",
                    "currentRound" to 0L,
                    "totalRounds" to 0L,
                    "participantUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                tourRef.collection("standings").document(uid),
                mapOf(
                    "tournamentId" to tourRef.id,
                    "userId" to uid,
                    "nickname" to creator.nickname,
                    "avatarKey" to creator.avatarKey,
                    "eloSnapshot" to creator.elo,
                    "rankSnapshot" to creator.rank,
                    "pointsHalf" to 0L,
                    "wins" to 0L,
                    "draws" to 0L,
                    "losses" to 0L,
                    "eliminated" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(tourRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinTournament(tournament: Tournament, user: UserProfile): Result<Unit> {
        val path = "tournaments/${tournament.id}"
        return try {
            val uid = requireUserId()
            if (uid in tournament.participantUids) return Result.success(Unit)
            require(tournament.status == "REGISTRATION") { "Zapisy zostały już zamknięte." }
            require(tournament.participantUids.size < tournament.maxPlayers) { "Turniej jest pełny." }
            val tourRef = db.collection("tournaments").document(tournament.id)
            val batch = db.batch()
            batch.update(
                tourRef,
                mapOf(
                    "participantUids" to (tournament.participantUids + uid).distinct(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                tourRef.collection("standings").document(uid),
                mapOf(
                    "tournamentId" to tournament.id,
                    "userId" to uid,
                    "nickname" to user.nickname,
                    "avatarKey" to user.avatarKey,
                    "eloSnapshot" to user.elo,
                    "rankSnapshot" to user.rank,
                    "pointsHalf" to 0L,
                    "wins" to 0L,
                    "draws" to 0L,
                    "losses" to 0L,
                    "eliminated" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinTournamentByCode(code: String, user: UserProfile): Result<String> {
        val clean = code.trim().uppercase()
        return try {
            requireUserId()
            val snap = db.collection("tournaments")
                .whereEqualTo("code", clean)
                .limit(1)
                .get()
                .await()
            val tour = snap.documents.firstOrNull()
                ?.toObject(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Nie znaleziono turnieju o kodzie $clean."))
            joinTournament(tour, user).getOrThrow()
            Result.success(tour.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "tournaments")
            Result.failure(e)
        }
    }

    suspend fun startTournament(
        tournament: Tournament,
        standings: List<TournamentStanding>
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}"
        return try {
            requireUserId()
            require(standings.size >= 2) { "Potrzeba co najmniej 2 graczy, aby rozpocząć turniej." }
            val tourRef = db.collection("tournaments").document(tournament.id)
            val batch = db.batch()
            val pairings = mutableListOf<Map<String, Any>>()
            var totalRounds = 1L

            if (tournament.format == "ROUND_ROBIN") {
                val players = standings.sortedByDescending { it.eloSnapshot }.toMutableList()
                val hasBye = players.size % 2 != 0
                val n = if (hasBye) players.size + 1 else players.size
                val rounds = n - 1
                totalRounds = rounds.toLong()
                val fixed = players.first()
                val rotating = players.drop(1).toMutableList()
                if (hasBye) {
                    rotating.add(TournamentStanding(userId = "BYE", nickname = "Pauza"))
                }
                for (r in 1..rounds) {
                    val order = listOf(fixed) + rotating
                    for (i in 0 until (n / 2)) {
                        val p1 = order[i]
                        val p2 = order[n - 1 - i]
                        if (p1.userId == "BYE" || p2.userId == "BYE") continue
                        val white = if ((r + i) % 2 == 0) p1 else p2
                        val black = if (white == p1) p2 else p1
                        pairings.add(
                            mapOf(
                                "tournamentId" to tournament.id,
                                "round" to r.toLong(),
                                "whiteId" to white.userId,
                                "whiteName" to white.nickname,
                                "blackId" to black.userId,
                                "blackName" to black.nickname,
                                "status" to "PENDING",
                                "result" to "NONE",
                                "participantUids" to listOf(white.userId, black.userId),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    val last = rotating.removeAt(rotating.lastIndex)
                    rotating.add(0, last)
                }
            } else {
                // KNOCKOUT round 1
                val seeded = standings.sortedByDescending { it.eloSnapshot }
                var size = 2
                while (size < seeded.size) size *= 2
                var rounds = 0L
                var temp = size
                while (temp > 1) {
                    temp /= 2
                    rounds++
                }
                totalRounds = rounds
                for (i in 0 until seeded.size step 2) {
                    if (i + 1 >= seeded.size) {
                        // Odd player gets bye -> +1 point for round 1 advancement
                        val byePlayer = seeded[i]
                        batch.update(
                            tourRef.collection("standings").document(byePlayer.userId),
                            mapOf(
                                "pointsHalf" to byePlayer.pointsHalf + 2L,
                                "wins" to byePlayer.wins + 1L,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val white = seeded[i]
                        val black = seeded[i + 1]
                        pairings.add(
                            mapOf(
                                "tournamentId" to tournament.id,
                                "round" to 1L,
                                "whiteId" to white.userId,
                                "whiteName" to white.nickname,
                                "blackId" to black.userId,
                                "blackName" to black.nickname,
                                "status" to "PENDING",
                                "result" to "NONE",
                                "participantUids" to listOf(white.userId, black.userId),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            batch.update(
                tourRef,
                mapOf(
                    "status" to "ACTIVE",
                    "currentRound" to 1L,
                    "totalRounds" to totalRounds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            pairings.forEach { p ->
                val pRef = tourRef.collection("pairings").document()
                batch.set(pRef, p)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun launchTournamentMatch(
        tournament: Tournament,
        pairing: TournamentPairing,
        standings: List<TournamentStanding>
    ): Result<String> {
        val path = "tournaments/${tournament.id}/pairings/${pairing.id}"
        return try {
            val uid = requireUserId()
            if (!pairing.matchId.isNullOrBlank()) return Result.success(pairing.matchId)
            val whiteSt = standings.firstOrNull { it.userId == pairing.whiteId }
            val blackSt = standings.firstOrNull { it.userId == pairing.blackId }
            val matchRef = db.collection("matches").document()
            val initialMs = tournament.timeControlMinutes * 60_000L

            val batch = db.batch()
            batch.set(
                matchRef,
                mapOf(
                    "inviteCode" to tournament.code,
                    "createdBy" to uid,
                    "whiteId" to pairing.whiteId,
                    "blackId" to pairing.blackId,
                    "whiteName" to pairing.whiteName,
                    "blackName" to pairing.blackName,
                    "whiteElo" to (whiteSt?.eloSnapshot ?: 1000L),
                    "blackElo" to (blackSt?.eloSnapshot ?: 1000L),
                    "whiteRank" to (whiteSt?.rankSnapshot ?: ChessRank.NONE.code),
                    "blackRank" to (blackSt?.rankSnapshot ?: ChessRank.NONE.code),
                    "participantUids" to listOf(pairing.whiteId, pairing.blackId),
                    "status" to "ACTIVE",
                    "fen" to ChessPosition.INITIAL_FEN,
                    "turn" to "w",
                    "moves" to emptyList<String>(),
                    "lastMove" to "",
                    "timeCategory" to TimeCategory.fromMinutes(tournament.timeControlMinutes).code,
                    "timeControlMinutes" to tournament.timeControlMinutes,
                    "whiteTimeMs" to initialMs,
                    "blackTimeMs" to initialMs,
                    "lastMoveAt" to FieldValue.serverTimestamp(),
                    "result" to "NONE",
                    "resultReason" to "NONE",
                    "eloApplied" to false,
                    "tournamentId" to tournament.id,
                    "pairingId" to pairing.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("tournaments").document(tournament.id)
                    .collection("pairings").document(pairing.id),
                mapOf(
                    "matchId" to matchRef.id,
                    "status" to "IN_PROGRESS",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(matchRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun advanceOrFinishTournament(
        tournament: Tournament,
        standings: List<TournamentStanding>,
        pairings: List<TournamentPairing>
    ): Result<Unit> {
        val path = "tournaments/${tournament.id}"
        return try {
            requireUserId()
            val tourRef = db.collection("tournaments").document(tournament.id)
            if (tournament.format == "ROUND_ROBIN") {
                val winner = standings.maxWithOrNull(
                    compareBy<TournamentStanding> { it.pointsHalf }
                        .thenBy { it.wins }
                        .thenBy { it.eloSnapshot }
                ) ?: return Result.failure(IllegalStateException("Brak graczy"))
                tourRef.update(
                    mapOf(
                        "status" to "FINISHED",
                        "winnerId" to winner.userId,
                        "winnerName" to winner.nickname,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(Unit)
            }

            // Knockout: check survivors
            val currentRoundPairings = pairings.filter { it.round == tournament.currentRound }
            if (currentRoundPairings.any { it.status != "FINISHED" }) {
                return Result.failure(IllegalStateException("Najpierw zakończ wszystkie partie bieżącej rundy."))
            }
            val survivors = standings
                .filter { !it.eliminated }
                .sortedWith(
                    compareByDescending<TournamentStanding> { it.pointsHalf }
                        .thenByDescending { it.eloSnapshot }
                )
            if (survivors.size <= 1) {
                val champ = survivors.firstOrNull() ?: standings.first()
                tourRef.update(
                    mapOf(
                        "status" to "FINISHED",
                        "winnerId" to champ.userId,
                        "winnerName" to champ.nickname,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(Unit)
            }

            val nextRound = tournament.currentRound + 1L
            val batch = db.batch()
            batch.update(
                tourRef,
                mapOf(
                    "currentRound" to nextRound,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            for (i in 0 until survivors.size step 2) {
                if (i + 1 >= survivors.size) {
                    val byePlayer = survivors[i]
                    batch.update(
                        tourRef.collection("standings").document(byePlayer.userId),
                        mapOf(
                            "pointsHalf" to byePlayer.pointsHalf + 2L,
                            "wins" to byePlayer.wins + 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val white = survivors[i]
                    val black = survivors[i + 1]
                    batch.set(
                        tourRef.collection("pairings").document(),
                        mapOf(
                            "tournamentId" to tournament.id,
                            "round" to nextRound,
                            "whiteId" to white.userId,
                            "whiteName" to white.nickname,
                            "blackId" to black.userId,
                            "blackName" to black.nickname,
                            "status" to "PENDING",
                            "result" to "NONE",
                            "participantUids" to listOf(white.userId, black.userId),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- DEVELOPER CONSOLE (ADMIN) ACTIONS ---

    suspend fun adminRecordIrlMatch(
        actor: UserProfile,
        winner: UserProfile,
        loser: UserProfile,
        isDraw: Boolean,
        category: TimeCategory = TimeCategory.RAPID,
        note: String
    ): Result<Unit> {
        val path = "irl_logs"
        return try {
            requireUserId()
            require(winner.userId != loser.userId) { "Wybierz dwóch różnych graczy." }
            val batch = db.batch()
            val logRef = db.collection("irl_logs").document()
            val catField = when (category) {
                TimeCategory.BULLET -> "bulletElo"
                TimeCategory.BLITZ -> "blitzElo"
                TimeCategory.RAPID -> "rapidElo"
            }

            if (isDraw) {
                batch.update(
                    db.collection("users").document(winner.userId),
                    mapOf(
                        "draws" to winner.draws + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("users").document(loser.userId),
                    mapOf(
                        "draws" to loser.draws + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    logRef,
                    mapOf(
                        "type" to "IRL_DRAW",
                        "actorId" to actor.userId,
                        "actorName" to actor.nickname,
                        "winnerId" to winner.userId,
                        "winnerName" to winner.nickname,
                        "loserId" to loser.userId,
                        "loserName" to loser.nickname,
                        "delta" to 0L,
                        "note" to note.trim().take(140).ifEmpty { "Remis IRL (${category.labelPl}, 0 Elo)" },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val wNewElo = winner.elo + 9L
                val lNewElo = (loser.elo - 6L).coerceAtLeast(0L)
                val wNewCatElo = winner.eloFor(category) + 9L
                val lNewCatElo = (loser.eloFor(category) - 6L).coerceAtLeast(0L)
                val wNewRank = if (winner.isRankManual) winner.rank else ChessRank.forElo(wNewElo).code
                val lNewRank = if (loser.isRankManual) loser.rank else ChessRank.forElo(lNewElo).code

                batch.update(
                    db.collection("users").document(winner.userId),
                    mapOf(
                        "elo" to wNewElo,
                        catField to wNewCatElo,
                        "rank" to wNewRank,
                        "wins" to winner.wins + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("users").document(loser.userId),
                    mapOf(
                        "elo" to lNewElo,
                        catField to lNewCatElo,
                        "rank" to lNewRank,
                        "losses" to loser.losses + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    logRef,
                    mapOf(
                        "type" to "IRL_MATCH",
                        "actorId" to actor.userId,
                        "actorName" to actor.nickname,
                        "winnerId" to winner.userId,
                        "winnerName" to winner.nickname,
                        "loserId" to loser.userId,
                        "loserName" to loser.nickname,
                        "delta" to 9L,
                        "note" to note.trim().take(140).ifEmpty { "Partia IRL (${category.labelPl}, +9 / -6 Elo)" },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetPlayerEloAndRank(
        actor: UserProfile,
        target: UserProfile,
        newElo: Long,
        newBulletElo: Long,
        newBlitzElo: Long,
        newRapidElo: Long,
        manualRank: ChessRank?, // null = AUTO wg Elo
        note: String
    ): Result<Unit> {
        val path = "users/${target.userId}"
        return try {
            requireUserId()
            val clampedElo = newElo.coerceIn(0L, 5000L)
            val clampedBullet = newBulletElo.coerceIn(0L, 5000L)
            val clampedBlitz = newBlitzElo.coerceIn(0L, 5000L)
            val clampedRapid = newRapidElo.coerceIn(0L, 5000L)
            val isManual = manualRank != null
            val finalRank = manualRank?.code ?: ChessRank.forElo(clampedElo).code
            val delta = clampedElo - target.elo

            val batch = db.batch()
            batch.update(
                db.collection("users").document(target.userId),
                mapOf(
                    "elo" to clampedElo,
                    "bulletElo" to clampedBullet,
                    "blitzElo" to clampedBlitz,
                    "rapidElo" to clampedRapid,
                    "rank" to finalRank,
                    "isRankManual" to isManual,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("irl_logs").document(),
                mapOf(
                    "type" to if (isManual && delta == 0L) "RANK_EDIT" else "ELO_EDIT",
                    "actorId" to actor.userId,
                    "actorName" to actor.nickname,
                    "targetId" to target.userId,
                    "targetName" to target.nickname,
                    "delta" to delta,
                    "note" to note.trim().take(140).ifEmpty {
                        val rLabel = if (isManual) "$finalRank (ręcznie)" else "$finalRank (auto)"
                        "Elo $clampedElo (B:$clampedBullet Bl:$clampedBlitz R:$clampedRapid), Ranga: $rLabel"
                    },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminGrantCoAdmin(actor: UserProfile, target: UserProfile): Result<Unit> {
        val path = "admins/${target.userId}"
        return try {
            requireUserId()
            val clean = target.userId.trim()
            require(clean.isNotEmpty()) { "Podaj UID gracza." }
            val batch = db.batch()
            batch.set(
                db.collection("admins").document(clean),
                mapOf(
                    "userId" to clean,
                    "grantedBy" to actor.userId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("irl_logs").document(),
                mapOf(
                    "type" to "ADMIN_EDIT",
                    "actorId" to actor.userId,
                    "actorName" to actor.nickname,
                    "targetId" to target.userId,
                    "targetName" to target.nickname,
                    "delta" to 0L,
                    "note" to "Nadano uprawnienia administratora",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminRevokeCoAdmin(actor: UserProfile, target: UserProfile): Result<Unit> {
        val path = "admins/${target.userId}"
        return try {
            requireUserId()
            require(target.userId != actor.userId) { "Nie możesz odebrać uprawnień samemu sobie." }
            val batch = db.batch()
            batch.delete(db.collection("admins").document(target.userId))
            batch.set(
                db.collection("irl_logs").document(),
                mapOf(
                    "type" to "ADMIN_EDIT",
                    "actorId" to actor.userId,
                    "actorName" to actor.nickname,
                    "targetId" to target.userId,
                    "targetName" to target.nickname,
                    "delta" to 0L,
                    "note" to "Odebrano uprawnienia administratora",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetPlayerBan(
        actor: UserProfile,
        target: UserProfile,
        banned: Boolean,
        reason: String
    ): Result<Unit> {
        val path = "users/${target.userId}"
        return try {
            requireUserId()
            require(target.userId != actor.userId) { "Nie możesz zbanować własnego konta." }
            val cleanReason = reason.trim().take(140)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(target.userId),
                mapOf(
                    "banned" to banned,
                    "banReason" to if (banned) cleanReason.ifEmpty { "Blokada nałożona przez administratora" } else "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("irl_logs").document(),
                mapOf(
                    "type" to "BAN_EDIT",
                    "actorId" to actor.userId,
                    "actorName" to actor.nickname,
                    "targetId" to target.userId,
                    "targetName" to target.nickname,
                    "delta" to 0L,
                    "note" to if (banned) {
                        "Zbanowano gracza" + if (cleanReason.isNotEmpty()) ": $cleanReason" else ""
                    } else {
                        "Odbanowano gracza"
                    },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdatePlayerNickname(
        actor: UserProfile,
        target: UserProfile,
        newNickname: String
    ): Result<Unit> {
        val path = "users/${target.userId}"
        return try {
            requireUserId()
            val trimmed = newNickname.trim()
            require(trimmed.length in 1..24) { "Nick musi mieć od 1 do 24 znaków." }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(target.userId),
                mapOf(
                    "nickname" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("irl_logs").document(),
                mapOf(
                    "type" to "NICK_EDIT",
                    "actorId" to actor.userId,
                    "actorName" to actor.nickname,
                    "targetId" to target.userId,
                    "targetName" to trimmed,
                    "delta" to 0L,
                    "note" to "Zmiana nicku: ${target.nickname} → $trimmed",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResetPlayerStats(actor: UserProfile, target: UserProfile): Result<Unit> {
        val path = "users/${target.userId}"
        return try {
            requireUserId()
            val delta = 1000L - target.elo
            val batch = db.batch()
            batch.update(
                db.collection("users").document(target.userId),
                mapOf(
                    "elo" to 1000L,
                    "bulletElo" to 1000L,
                    "blitzElo" to 1000L,
                    "rapidElo" to 1000L,
                    "rank" to ChessRank.NONE.code,
                    "isRankManual" to false,
                    "wins" to 0L,
                    "losses" to 0L,
                    "draws" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("irl_logs").document(),
                mapOf(
                    "type" to "STATS_RESET",
                    "actorId" to actor.userId,
                    "actorName" to actor.nickname,
                    "targetId" to target.userId,
                    "targetName" to target.nickname,
                    "delta" to delta,
                    "note" to "Reset statystyk i Elo do 1000 (było ${target.elo})",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCancelMatch(actor: UserProfile, match: ChessMatch): Result<Unit> {
        val path = "matches/${match.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("matches").document(match.id),
                mapOf(
                    "status" to "CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("irl_logs").document(),
                mapOf(
                    "type" to "MATCH_CANCEL",
                    "actorId" to actor.userId,
                    "actorName" to actor.nickname,
                    "delta" to 0L,
                    "note" to "Zamknięto stół #${match.inviteCode} (${match.whiteName.ifBlank { match.blackName }})",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    private fun generateCode(prefix: String): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..4).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "$prefix$suffix"
    }

    companion object {
        const val ADMIN_EMAIL = "kedais591@gmail.com"
    }
}
