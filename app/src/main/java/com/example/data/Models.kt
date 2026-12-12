package com.example.data

import androidx.annotation.Keep
import com.example.chess.BoardThemeOption
import com.example.chess.PieceStyleOption
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ChessRank(
    val code: String,
    val titlePl: String,
    val minElo: Int
) {
    NONE("NONE", "Gracz", 0),
    CM("CM", "Candidate Master", 1200),
    RM("RM", "Regional Master", 1300),
    IM("IM", "International Master", 1500),
    GM("GM", "Grandmaster", 1700);

    companion object {
        fun fromCode(code: String): ChessRank =
            entries.firstOrNull { it.code == code } ?: NONE

        fun forElo(elo: Long): ChessRank = when {
            elo >= 1700 -> GM
            elo >= 1500 -> IM
            elo >= 1300 -> RM
            elo >= 1200 -> CM
            else -> NONE
        }
    }
}

enum class TimeCategory(
    val code: String,
    val labelPl: String,
    val defaultMinutes: Long,
    val defaultIncrementSeconds: Long,
    val shortSpec: String
) {
    BULLET("BULLET", "Bullet", 1L, 0L, "1 min"),
    BLITZ("BLITZ", "Blitz", 3L, 0L, "3 min"),
    RAPID("RAPID", "Rapid", 10L, 0L, "10 min");

    companion object {
        fun fromCode(code: String?): TimeCategory? =
            entries.firstOrNull { it.code == code }

        fun fromMinutes(minutes: Long): TimeCategory = when {
            minutes in 1L..2L -> BULLET
            minutes in 3L..5L -> BLITZ
            else -> RAPID
        }

        fun resolve(code: String?, minutes: Long): TimeCategory =
            fromCode(code) ?: fromMinutes(minutes)
    }
}

enum class AvatarPreset(val key: String, val labelPl: String) {
    KNIGHT("KNIGHT", "Skoczek"),
    KING("KING", "Król"),
    QUEEN("QUEEN", "Hetman"),
    ROOK("ROOK", "Wieża"),
    BISHOP("BISHOP", "Goniec"),
    PAWN("PAWN", "Pion"),
    CROWN("CROWN", "Korona"),
    SHIELD("SHIELD", "Tarcza");

    companion object {
        fun fromKey(key: String): AvatarPreset =
            entries.firstOrNull { it.key == key } ?: KNIGHT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "Szachista",
    val avatarKey: String = AvatarPreset.KNIGHT.key,
    val avatarBase64: String? = null,
    val elo: Long = 1000L,
    val bulletElo: Long = 1000L,
    val blitzElo: Long = 1000L,
    val rapidElo: Long = 1000L,
    val rank: String = ChessRank.NONE.code,
    @get:PropertyName("isRankManual")
    @PropertyName("isRankManual")
    val isRankManual: Boolean = false,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val draws: Long = 0L,
    val boardTheme: String = BoardThemeOption.WALNUT.key,
    val pieceStyle: String = PieceStyleOption.CLASSIC.key,
    val lastMatchId: String? = null,
    val puzzlesSolved: Long = 0L,
    val banned: Boolean = false,
    val banReason: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedRank(): ChessRank = ChessRank.fromCode(rank)
    fun resolvedBoardTheme(): BoardThemeOption = BoardThemeOption.fromKey(boardTheme)
    fun resolvedPieceStyle(): PieceStyleOption = PieceStyleOption.fromKey(pieceStyle)
    fun eloFor(category: TimeCategory): Long = when (category) {
        TimeCategory.BULLET -> bulletElo
        TimeCategory.BLITZ -> blitzElo
        TimeCategory.RAPID -> rapidElo
    }
}

@Keep
@IgnoreExtraProperties
data class ChessMatch(
    @DocumentId val id: String = "",
    val inviteCode: String = "",
    val createdBy: String = "",
    val whiteId: String = "",
    val blackId: String = "",
    val whiteName: String = "",
    val blackName: String = "",
    val whiteElo: Long = 1000L,
    val blackElo: Long = 1000L,
    val whiteRank: String = ChessRank.NONE.code,
    val blackRank: String = ChessRank.NONE.code,
    val participantUids: List<String> = emptyList(),
    val status: String = "WAITING", // WAITING, ACTIVE, FINISHED, CANCELLED
    val fen: String = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
    val turn: String = "w",
    val moves: List<String> = emptyList(),
    val lastMove: String = "",
    val timeControlMinutes: Long = 3L,
    val incrementSeconds: Long = 0L,
    val timeCategory: String? = null,
    val whiteTimeMs: Long = 180_000L,
    val blackTimeMs: Long = 180_000L,
    val lastMoveAt: Timestamp? = null,
    val drawOfferedBy: String? = null,
    val challengedUid: String? = null,
    val challengedName: String? = null,
    val rematchFromId: String? = null,
    val result: String = "NONE", // NONE, WHITE_WIN, BLACK_WIN, DRAW
    val resultReason: String = "NONE", // NONE, CHECKMATE, RESIGN, DRAW_AGREED, STALEMATE, TIMEOUT, INSUFFICIENT_MATERIAL, FIFTY_MOVE
    val eloApplied: Boolean = false,
    val tournamentId: String? = null,
    val pairingId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedTimeCategory(): TimeCategory =
        TimeCategory.resolve(timeCategory, timeControlMinutes)
}

@Keep
@IgnoreExtraProperties
data class MatchChatMessage(
    @DocumentId val id: String = "",
    val matchId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val name: String = "",
    val code: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val format: String = "ROUND_ROBIN", // ROUND_ROBIN, KNOCKOUT
    val timeControlMinutes: Long = 5L,
    val maxPlayers: Long = 8L,
    val status: String = "REGISTRATION", // REGISTRATION, ACTIVE, FINISHED
    val currentRound: Long = 0L,
    val totalRounds: Long = 0L,
    val participantUids: List<String> = emptyList(),
    val winnerId: String? = null,
    val winnerName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentStanding(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val userId: String = "",
    val nickname: String = "",
    val avatarKey: String = AvatarPreset.KNIGHT.key,
    val eloSnapshot: Long = 1000L,
    val rankSnapshot: String = ChessRank.NONE.code,
    val pointsHalf: Long = 0L,
    val wins: Long = 0L,
    val draws: Long = 0L,
    val losses: Long = 0L,
    val eliminated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun formattedPoints(): String {
        val whole = pointsHalf / 2
        val half = pointsHalf % 2
        return if (half == 1L) "$whole.5" else "$whole"
    }
}

@Keep
@IgnoreExtraProperties
data class TournamentPairing(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val round: Long = 1L,
    val whiteId: String = "",
    val whiteName: String = "",
    val blackId: String = "",
    val blackName: String = "",
    val matchId: String? = null,
    val status: String = "PENDING", // PENDING, IN_PROGRESS, FINISHED
    val result: String = "NONE", // NONE, WHITE_WIN, BLACK_WIN, DRAW
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IrlLog(
    @DocumentId val id: String = "",
    val type: String = "IRL_MATCH", // IRL_MATCH, IRL_DRAW, ELO_EDIT, RANK_EDIT, BAN_EDIT, NICK_EDIT, STATS_RESET, ADMIN_EDIT, MATCH_CANCEL
    val actorId: String = "",
    val actorName: String = "",
    val winnerId: String? = null,
    val winnerName: String? = null,
    val loserId: String? = null,
    val loserName: String? = null,
    val targetId: String? = null,
    val targetName: String? = null,
    val delta: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
