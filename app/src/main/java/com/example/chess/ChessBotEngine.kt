package com.example.chess

import com.example.data.ChessRank
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.tanh
import kotlin.random.Random

enum class MoveQuality(
    val symbol: String,
    val labelPl: String
) {
    BRILLIANT("!!", "Wspaniały"),
    GREAT("!", "Świetny"),
    GOOD("✓", "Dobry"),
    INACCURACY("?!", "Niedokładność"),
    MISTAKE("?", "Błąd"),
    BLUNDER("??", "Wpadka")
}

data class PositionEvalResult(
    val whiteCp: Int,
    val mateInMoves: Int?,
    val bestMove: ChessMove?,
    val bestMoveSan: String?,
    val bestUci: String?
)

data class MoveAnalysisResult(
    val plyIndex: Int,
    val moveNumber: Int,
    val movedByWhite: Boolean,
    val san: String,
    val uci: String,
    val quality: MoveQuality,
    val evalBeforeWhiteCp: Int,
    val evalAfterWhiteCp: Int,
    val mateInMovesAfter: Int?,
    val bestMoveSan: String?,
    val bestMoveUci: String?,
    val fenBefore: String,
    val fenAfter: String
)

data class GameAnalysisSummary(
    val whiteName: String,
    val blackName: String,
    val steps: List<MoveAnalysisResult>
) {
    fun countFor(white: Boolean, quality: MoveQuality): Int =
        steps.count { it.movedByWhite == white && it.quality == quality }
}

enum class BotDifficulty(
    val key: String,
    val botName: String,
    val levelLabel: String,
    val rank: ChessRank,
    val elo: Long,
    val depth: Int,
    val noiseCp: Int,
    val description: String
) {
    EASY(
        key = "EASY",
        botName = "Franek Bot",
        levelLabel = "Łatwy",
        rank = ChessRank.NONE,
        elo = 750L,
        depth = 1,
        noiseCp = 160,
        description = "Idealny na rozgrzewkę — czasem przeoczy figurę."
    ),
    MEDIUM(
        key = "MEDIUM",
        botName = "Borys Bot",
        levelLabel = "Średni",
        rank = ChessRank.CM,
        elo = 1250L,
        depth = 2,
        noiseCp = 45,
        description = "Liczy proste kombinacje i walczy o centrum."
    ),
    HARD(
        key = "HARD",
        botName = "Zofia Bot",
        levelLabel = "Trudny",
        rank = ChessRank.IM,
        elo = 1550L,
        depth = 3,
        noiseCp = 12,
        description = "Taktyczna gra z przewidywaniem 3 półruchów."
    ),
    MASTER(
        key = "MASTER",
        botName = "Magnus Bot",
        levelLabel = "Mistrz",
        rank = ChessRank.GM,
        elo = 1800L,
        depth = 3,
        noiseCp = 0,
        description = "Bezlitośnie karze błędy i gra końcówki po mistrzowsku."
    );

    companion object {
        fun fromKey(key: String): BotDifficulty =
            entries.firstOrNull { it.key == key } ?: MEDIUM
    }
}

object ChessBotEngine {

    private const val INF = 1_000_000
    private const val MATE_SCORE = 100_000

    private val pawnTable = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        50, 50, 50, 50, 50, 50, 50, 50,
        10, 10, 20, 30, 30, 20, 10, 10,
        5,  5, 10, 27, 27, 10,  5,  5,
        0,  0,  0, 24, 24,  0,  0,  0,
        5, -5,-10,  0,  0,-10, -5,  5,
        5, 10, 10,-22,-22, 10, 10,  5,
        0,  0,  0,  0,  0,  0,  0,  0
    )

    private val knightTable = intArrayOf(
        -50,-40,-30,-30,-30,-30,-40,-50,
        -40,-20,  0,  0,  0,  0,-20,-40,
        -30,  0, 12, 16, 16, 12,  0,-30,
        -30,  5, 16, 22, 22, 16,  5,-30,
        -30,  0, 16, 22, 22, 16,  0,-30,
        -30,  5, 12, 16, 16, 12,  5,-30,
        -40,-20,  0,  5,  5,  0,-20,-40,
        -50,-40,-30,-30,-30,-30,-40,-50
    )

    private val bishopTable = intArrayOf(
        -20,-10,-10,-10,-10,-10,-10,-20,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -10,  0,  8, 12, 12,  8,  0,-10,
        -10,  6,  6, 12, 12,  6,  6,-10,
        -10,  0, 12, 12, 12, 12,  0,-10,
        -10, 10, 10, 10, 10, 10, 10,-10,
        -10,  6,  0,  0,  0,  0,  6,-10,
        -20,-10,-10,-10,-10,-10,-10,-20
    )

    private val rookTable = intArrayOf(
        0,  0,  0,  0,  0,  0,  0,  0,
        6, 12, 12, 12, 12, 12, 12,  6,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        -5,  0,  0,  0,  0,  0,  0, -5,
        0,  0,  0,  6,  6,  0,  0,  0
    )

    private val queenTable = intArrayOf(
        -20,-10,-10, -5, -5,-10,-10,-20,
        -10,  0,  0,  0,  0,  0,  0,-10,
        -10,  0,  5,  5,  5,  5,  0,-10,
        -5,  0,  5,  5,  5,  5,  0, -5,
        0,  0,  5,  5,  5,  5,  0, -5,
        -10,  5,  5,  5,  5,  5,  0,-10,
        -10,  0,  5,  0,  0,  0,  0,-10,
        -20,-10,-10, -5, -5,-10,-10,-20
    )

    private val kingMidTable = intArrayOf(
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -30,-40,-40,-50,-50,-40,-40,-30,
        -20,-30,-30,-40,-40,-30,-30,-20,
        -10,-20,-20,-20,-20,-20,-20,-10,
        20, 20,  0,  0,  0,  0, 20, 20,
        20, 30, 10,  0,  0, 10, 30, 20
    )

    fun chooseBestMove(
        position: ChessPosition,
        difficulty: BotDifficulty,
        random: Random = Random.Default
    ): ChessMove? {
        val legal = orderMoves(position, position.legalMoves())
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        // Slight blunder chance for EASY bot to feel natural
        if (difficulty == BotDifficulty.EASY && random.nextDouble() < 0.22) {
            return legal[random.nextInt(legal.size)]
        }

        val depth = difficulty.depth
        var bestMove = legal.first()
        var bestScore = -INF
        var alpha = -INF
        val beta = INF

        for (move in legal) {
            val next = position.applyMoveRaw(move)
            val baseScore = -negamax(
                position = next,
                depth = depth - 1,
                alpha = -beta,
                beta = -alpha,
                ply = 1,
                enableQuiescence = difficulty == BotDifficulty.MASTER
            )
            val noise = if (difficulty.noiseCp > 0) {
                random.nextInt(-difficulty.noiseCp, difficulty.noiseCp + 1)
            } else {
                0
            }
            val score = baseScore + noise
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
            if (baseScore > alpha && difficulty.noiseCp == 0) {
                alpha = baseScore
            }
        }
        return bestMove
    }

    fun evaluatePosition(position: ChessPosition, depth: Int = 2): PositionEvalResult {
        val legal = orderMoves(position, position.legalMoves())
        if (legal.isEmpty()) {
            val inCheck = position.isKingInCheck(position.turn)
            val turnScore = if (inCheck) -MATE_SCORE else 0
            val whiteScore = if (position.turn == PieceColor.WHITE) turnScore else -turnScore
            return PositionEvalResult(
                whiteCp = whiteScore,
                mateInMoves = if (inCheck) 0 else null,
                bestMove = null,
                bestMoveSan = null,
                bestUci = null
            )
        }

        var bestMove = legal.first()
        var bestScore = -INF
        var alpha = -INF
        val beta = INF

        for (move in legal) {
            val next = position.applyMoveRaw(move)
            val score = -negamax(
                position = next,
                depth = (depth - 1).coerceAtLeast(0),
                alpha = -beta,
                beta = -alpha,
                ply = 1,
                enableQuiescence = true
            )
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
            alpha = max(alpha, score)
        }

        val whiteCp = if (position.turn == PieceColor.WHITE) bestScore else -bestScore
        val matePlies = mateDistanceFromScore(whiteCp)
        val (_, san) = position.makeMoveWithSan(bestMove)
        return PositionEvalResult(
            whiteCp = whiteCp,
            mateInMoves = matePlies?.let { (it + 1) / 2 },
            bestMove = bestMove,
            bestMoveSan = san,
            bestUci = bestMove.toUci()
        )
    }

    fun analyzePlayedMove(
        before: ChessPosition,
        played: ChessMove,
        plyIndex: Int = 0,
        depth: Int = 2
    ): MoveAnalysisResult {
        val legal = orderMoves(before, before.legalMoves())
        val (nextPos, playedSan) = before.makeMoveWithSan(played)

        val scoredMoves = mutableListOf<Pair<ChessMove, Int>>()
        var bestMove = legal.firstOrNull() ?: played
        var bestScore = -INF
        var secondBestScore = -INF
        var playedScore = -INF

        for (candidate in legal) {
            val candNext = before.applyMoveRaw(candidate)
            val candScore = -negamax(
                position = candNext,
                depth = (depth - 1).coerceAtLeast(0),
                alpha = -INF,
                beta = INF,
                ply = 1,
                enableQuiescence = true
            )
            scoredMoves.add(candidate to candScore)
            if (candScore > bestScore) {
                secondBestScore = bestScore
                bestScore = candScore
                bestMove = candidate
            } else if (candScore > secondBestScore) {
                secondBestScore = candScore
            }
            if (candidate == played) {
                playedScore = candScore
            }
        }

        val movedByWhite = before.turn == PieceColor.WHITE
        val evalBeforeWhiteCp = if (movedByWhite) bestScore else -bestScore
        val evalAfterWhiteCp = if (movedByWhite) playedScore else -playedScore
        val (_, bestMoveSan) = before.makeMoveWithSan(bestMove)
        val afterEval = nextPos.evaluate()

        val mateAfter = mateDistanceFromScore(evalAfterWhiteCp)?.let { (it + 1) / 2 }
        val lossCp = (bestScore - playedScore).coerceAtLeast(0)
        val bestMargin = if (scoredMoves.size > 1) (bestScore - secondBestScore).coerceAtLeast(0) else 0

        val quality = classifyMoveQuality(
            before = before,
            played = played,
            nextPos = nextPos,
            isMateDelivered = afterEval == BoardEvaluation.CHECKMATE,
            bestScore = bestScore,
            playedScore = playedScore,
            lossCp = lossCp,
            bestMargin = bestMargin
        )

        return MoveAnalysisResult(
            plyIndex = plyIndex,
            moveNumber = (plyIndex / 2) + 1,
            movedByWhite = movedByWhite,
            san = playedSan,
            uci = played.toUci(),
            quality = quality,
            evalBeforeWhiteCp = evalBeforeWhiteCp,
            evalAfterWhiteCp = evalAfterWhiteCp,
            mateInMovesAfter = mateAfter,
            bestMoveSan = bestMoveSan,
            bestMoveUci = bestMove.toUci(),
            fenBefore = before.toFen(),
            fenAfter = nextPos.toFen()
        )
    }

    fun analyzeGameSanSequence(
        movesSan: List<String>,
        whiteName: String,
        blackName: String,
        initialFen: String = ChessPosition.INITIAL_FEN,
        depth: Int = 2
    ): GameAnalysisSummary {
        var pos = ChessPosition.fromFen(initialFen)
        val results = mutableListOf<MoveAnalysisResult>()
        movesSan.forEachIndexed { idx, san ->
            val move = findMoveBySan(pos, san) ?: return@forEachIndexed
            val res = analyzePlayedMove(pos, move, plyIndex = idx, depth = depth)
            results.add(res)
            pos = pos.applyMoveRaw(move)
        }
        return GameAnalysisSummary(
            whiteName = whiteName,
            blackName = blackName,
            steps = results
        )
    }

    fun findMoveBySan(position: ChessPosition, targetSan: String): ChessMove? {
        val trimmed = targetSan.trim()
        val legal = position.legalMoves()
        legal.firstOrNull { position.makeMoveWithSan(it).second == trimmed }?.let { return it }
        val normalized = trimmed.trimEnd('+', '#')
        return legal.firstOrNull {
            position.makeMoveWithSan(it).second.trimEnd('+', '#') == normalized
        }
    }

    fun formatEval(whiteCp: Int, mateInMoves: Int? = mateDistanceFromScore(whiteCp)?.let { (it + 1) / 2 }): String {
        if (mateInMoves != null) {
            return if (whiteCp >= 0) "+M$mateInMoves" else "-M$mateInMoves"
        }
        val pawns = whiteCp / 100.0
        val sign = if (pawns > 0.05) "+" else ""
        return String.format(java.util.Locale.US, "%s%.1f", sign, pawns)
    }

    fun evalToWhiteFraction(whiteCp: Int): Float {
        if (abs(whiteCp) >= MATE_SCORE - 500) {
            return if (whiteCp > 0) 0.96f else 0.04f
        }
        val scaled = tanh(whiteCp / 420.0).toFloat()
        return (0.5f + scaled * 0.45f).coerceIn(0.05f, 0.95f)
    }

    private fun classifyMoveQuality(
        before: ChessPosition,
        played: ChessMove,
        nextPos: ChessPosition,
        isMateDelivered: Boolean,
        bestScore: Int,
        playedScore: Int,
        lossCp: Int,
        bestMargin: Int
    ): MoveQuality {
        if (isMateDelivered) return MoveQuality.BRILLIANT

        val oppMateAfter = playedScore <= -(MATE_SCORE - 500) && bestScore > -(MATE_SCORE - 500)
        if (oppMateAfter || lossCp >= 280) return MoveQuality.BLUNDER
        if (lossCp >= 135) return MoveQuality.MISTAKE
        if (lossCp >= 60) return MoveQuality.INACCURACY

        // Check for tactical/sacrificial brilliant shot (top move by a wide margin or winning sacrifice)
        val movedPieceVal = before.pieceAt(played.from)?.type?.let { pieceValue(it) } ?: 0
        val capturedVal = if (played.isCapture) {
            before.pieceAt(played.to)?.type?.let { pieceValue(it) } ?: 100
        } else 0
        val destAttacked = nextPos.legalMoves().any { it.to == played.to }
        val isSacrifice = destAttacked && movedPieceVal > capturedVal + 120

        if (lossCp <= 12 && ((isSacrifice && playedScore >= -40) || (bestMargin >= 180 && playedScore >= 120))) {
            return MoveQuality.BRILLIANT
        }
        if (lossCp <= 15 && (bestMargin >= 65 || playedScore >= MATE_SCORE - 500)) {
            return MoveQuality.GREAT
        }
        return MoveQuality.GOOD
    }

    private fun mateDistanceFromScore(whiteCp: Int): Int? {
        val absScore = abs(whiteCp)
        return if (absScore >= MATE_SCORE - 500) {
            (MATE_SCORE - absScore).coerceAtLeast(1)
        } else {
            null
        }
    }

    private fun negamax(
        position: ChessPosition,
        depth: Int,
        alpha: Int,
        beta: Int,
        ply: Int,
        enableQuiescence: Boolean
    ): Int {
        val moves = position.legalMoves()
        if (moves.isEmpty()) {
            return if (position.isKingInCheck(position.turn)) {
                -MATE_SCORE + ply
            } else {
                0
            }
        }
        if (position.halfMoveClock >= 100) return 0

        if (depth <= 0) {
            return if (enableQuiescence) {
                quiescence(position, alpha, beta, qDepth = 2)
            } else {
                evaluateForTurn(position)
            }
        }

        var localAlpha = alpha
        var best = -INF
        val ordered = orderMoves(position, moves)
        for (move in ordered) {
            val next = position.applyMoveRaw(move)
            val score = -negamax(
                position = next,
                depth = depth - 1,
                alpha = -beta,
                beta = -localAlpha,
                ply = ply + 1,
                enableQuiescence = enableQuiescence
            )
            if (score > best) best = score
            localAlpha = max(localAlpha, score)
            if (localAlpha >= beta) break
        }
        return best
    }

    private fun quiescence(
        position: ChessPosition,
        alpha: Int,
        beta: Int,
        qDepth: Int
    ): Int {
        val standPat = evaluateForTurn(position)
        if (qDepth <= 0) return standPat
        if (standPat >= beta) return beta
        var localAlpha = max(alpha, standPat)

        val tacticalMoves = orderMoves(
            position,
            position.legalMoves().filter { it.isCapture || it.promotion != null }
        )
        for (move in tacticalMoves) {
            val next = position.applyMoveRaw(move)
            val score = -quiescence(next, -beta, -localAlpha, qDepth - 1)
            if (score >= beta) return beta
            if (score > localAlpha) localAlpha = score
        }
        return localAlpha
    }

    private fun orderMoves(position: ChessPosition, moves: List<ChessMove>): List<ChessMove> {
        return moves.sortedByDescending { moveScoreHint(position, it) }
    }

    private fun moveScoreHint(position: ChessPosition, move: ChessMove): Int {
        var score = 0
        if (move.isCapture) {
            val victim = position.pieceAt(move.to)?.type?.let { pieceValue(it) } ?: 100
            val attacker = position.pieceAt(move.from)?.type?.let { pieceValue(it) } ?: 100
            score += 10_000 + victim * 10 - attacker
        }
        if (move.promotion != null) {
            score += 9_000 + pieceValue(move.promotion)
        }
        if (move.isCastleKingSide || move.isCastleQueenSide) {
            score += 500
        }
        // Slight center bias
        if (move.to.row in 3..4 && move.to.col in 3..4) {
            score += 40
        }
        return score
    }

    private fun evaluateForTurn(position: ChessPosition): Int {
        var whiteScore = 0
        for (r in 0..7) {
            for (c in 0..7) {
                val p = position.board[r][c] ?: continue
                val baseVal = pieceValue(p.type)
                val pstIndex = if (p.color == PieceColor.WHITE) r * 8 + c else (7 - r) * 8 + c
                val pst = when (p.type) {
                    PieceType.PAWN -> pawnTable[pstIndex]
                    PieceType.KNIGHT -> knightTable[pstIndex]
                    PieceType.BISHOP -> bishopTable[pstIndex]
                    PieceType.ROOK -> rookTable[pstIndex]
                    PieceType.QUEEN -> queenTable[pstIndex]
                    PieceType.KING -> kingMidTable[pstIndex]
                }
                val total = baseVal + pst
                if (p.color == PieceColor.WHITE) whiteScore += total else whiteScore -= total
            }
        }
        return if (position.turn == PieceColor.WHITE) whiteScore else -whiteScore
    }

    private fun pieceValue(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 100
        PieceType.KNIGHT -> 320
        PieceType.BISHOP -> 330
        PieceType.ROOK -> 500
        PieceType.QUEEN -> 900
        PieceType.KING -> 20_000
    }
}

