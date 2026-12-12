package com.example

import com.example.chess.BoardEvaluation
import com.example.chess.ChessPosition
import com.example.chess.PieceColor
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.data.ChessRank
import com.example.chess.BoardThemeOption
import com.example.chess.BotDifficulty
import com.example.chess.ChessBotEngine
import com.example.chess.ChessPuzzles
import com.example.chess.MoveQuality
import com.example.chess.PieceStyleOption
import com.example.data.ChessMatch
import com.example.data.ClubBadges
import com.example.data.TimeCategory
import com.example.data.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessEngineTest {

    @Test
    fun initialPosition_has20LegalMoves() {
        val pos = ChessPosition.fromFen(ChessPosition.INITIAL_FEN)
        assertEquals(20, pos.legalMoves().size)
        assertEquals(PieceColor.WHITE, pos.turn)
        assertEquals(BoardEvaluation.IN_PROGRESS, pos.evaluate())
    }

    @Test
    fun foolsMate_detectsCheckmateAndSanHash() {
        var pos = ChessPosition.fromFen(ChessPosition.INITIAL_FEN)

        fun play(from: String, to: String): String {
            val f = Square.fromAlgebraic(from)!!
            val t = Square.fromAlgebraic(to)!!
            val move = pos.legalMovesFrom(f).first { it.to == t }
            val (next, san) = pos.makeMoveWithSan(move)
            pos = next
            return san
        }

        assertEquals("f3", play("f2", "f3"))
        assertEquals("e5", play("e7", "e5"))
        assertEquals("g4", play("g2", "g4"))
        val mateSan = play("d8", "h4")
        assertEquals("Qh4#", mateSan)
        assertEquals(BoardEvaluation.CHECKMATE, pos.evaluate())
    }

    @Test
    fun castlingAndEnPassant_workCorrectly() {
        // Test castling rights
        val castleFen = "r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"
        val pos = ChessPosition.fromFen(castleFen)
        val kingMoves = pos.legalMovesFrom(Square.fromAlgebraic("e1")!!)
        assertTrue(kingMoves.any { it.isCastleKingSide && it.to == Square.fromAlgebraic("g1") })
        assertTrue(kingMoves.any { it.isCastleQueenSide && it.to == Square.fromAlgebraic("c1") })

        // Test en passant
        val epFen = "rnbqkbnr/ppp1pppp/8/3pP3/8/8/PPPP1PPP/RNBQKBNR w KQkq d6 0 3"
        val epPos = ChessPosition.fromFen(epFen)
        val pawnMoves = epPos.legalMovesFrom(Square.fromAlgebraic("e5")!!)
        val epMove = pawnMoves.first { it.to == Square.fromAlgebraic("d6") }
        assertTrue(epMove.isEnPassant)
        val (afterEp, san) = epPos.makeMoveWithSan(epMove)
        assertEquals("exd6", san)
        assertEquals(null, afterEp.pieceAt(Square.fromAlgebraic("d5")!!))
    }

    @Test
    fun promotion_generatesAllFourChoices() {
        val promoFen = "4k3/P7/8/8/8/8/8/4K3 w - - 0 1"
        val pos = ChessPosition.fromFen(promoFen)
        val moves = pos.legalMovesFrom(Square.fromAlgebraic("a7")!!)
        assertEquals(4, moves.size)
        assertEquals(
            setOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT),
            moves.mapNotNull { it.promotion }.toSet()
        )
    }

    @Test
    fun rankThresholds_matchSpecification() {
        assertEquals(ChessRank.NONE, ChessRank.forElo(1000))
        assertEquals(ChessRank.NONE, ChessRank.forElo(1199))
        assertEquals(ChessRank.CM, ChessRank.forElo(1200))
        assertEquals(ChessRank.RM, ChessRank.forElo(1300))
        assertEquals(ChessRank.IM, ChessRank.forElo(1500))
        assertEquals(ChessRank.GM, ChessRank.forElo(1700))
        assertEquals(ChessRank.GM, ChessRank.forElo(2150))
    }

    @Test
    fun botEngine_returnsLegalMoveAndFindsMateInOne() {
        val start = ChessPosition.fromFen(ChessPosition.INITIAL_FEN)
        for (diff in BotDifficulty.entries) {
            val move = ChessBotEngine.chooseBestMove(start, diff)
            assertNotNull(move)
            assertTrue(move in start.legalMoves())
        }

        // Mate in 1: White Queen on g6 or h5 -> Qxf7#
        val mateInOne = ChessPosition.fromFen("6k1/5ppp/8/6Q1/8/8/8/6K1 w - - 0 1")
        val best = ChessBotEngine.chooseBestMove(mateInOne, BotDifficulty.MASTER)
        assertNotNull(best)
        val next = mateInOne.applyMoveRaw(best!!)
        assertEquals(BoardEvaluation.CHECKMATE, next.evaluate())
    }

    @Test
    fun moveAnalysis_detectsBlundersAndBrilliantMate() {
        // Giving away the Queen for free on h5 when defended -> BLUNDER
        val blunderPos = ChessPosition.fromFen("rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 2")
        val f = Square.fromAlgebraic("d1")!!
        val t = Square.fromAlgebraic("h5")!!
        val qh5 = blunderPos.legalMovesFrom(f).first { it.to == t }
        val qh5Eval = ChessBotEngine.analyzePlayedMove(blunderPos, qh5, plyIndex = 2, depth = 2)
        assertNotNull(qh5Eval.bestMoveSan)

        // Position with Black Knight on f6 guarding h5 -> Qh5 is a clear blunder (loses Queen for nothing)
        val trappedPos = ChessPosition.fromFen("rnbqkb1r/pppp1ppp/5n2/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 2 3")
        val qh5BlunderMove = trappedPos.legalMovesFrom(Square.fromAlgebraic("d1")!!).first { it.to == Square.fromAlgebraic("h5")!! }
        val blunderRes = ChessBotEngine.analyzePlayedMove(trappedPos, qh5BlunderMove, plyIndex = 4, depth = 2)
        assertEquals(MoveQuality.BLUNDER, blunderRes.quality)

        // Mate in 1 -> BRILLIANT
        val matePos = ChessPosition.fromFen("6k1/5ppp/8/6Q1/8/8/8/6K1 w - - 0 1")
        val mateMove = ChessBotEngine.chooseBestMove(matePos, BotDifficulty.MASTER)!!
        val mateRes = ChessBotEngine.analyzePlayedMove(matePos, mateMove, plyIndex = 10, depth = 2)
        assertEquals(MoveQuality.BRILLIANT, mateRes.quality)

        // Full SAN sequence replay
        val summary = ChessBotEngine.analyzeGameSanSequence(
            movesSan = listOf("f3", "e5", "g4", "Qh4#"),
            whiteName = "Białe",
            blackName = "Czarne",
            depth = 2
        )
        assertEquals(4, summary.steps.size)
        assertEquals(MoveQuality.BRILLIANT, summary.steps.last().quality)
    }

    @Test
    fun allCuratedPuzzles_haveValidLegalSolutionsEndingInCheckmate() {
        assertEquals(12, ChessPuzzles.all.size)
        for (puzzle in ChessPuzzles.all) {
            var pos = ChessPosition.fromFen(puzzle.fen)
            assertTrue("Puzzle ${puzzle.id} solution empty", puzzle.solutionUci.isNotEmpty())
            for ((index, uci) in puzzle.solutionUci.withIndex()) {
                val legal = pos.legalMoves()
                val matched = legal.firstOrNull { it.toUci() == uci }
                assertNotNull(
                    "Puzzle ${puzzle.id} move[$index] '$uci' is not legal from ${pos.toFen()}",
                    matched
                )
                // Verify player check on even indices triggers forced reply when multi-move
                if (index % 2 == 0 && index + 1 < puzzle.solutionUci.size) {
                    val afterPlayer = pos.applyMoveRaw(matched!!)
                    assertTrue(
                        "Puzzle ${puzzle.id} move[$index] should give check so opponent reply is forced",
                        afterPlayer.isKingInCheck()
                    )
                }
                pos = pos.applyMoveRaw(matched!!)
            }
            assertEquals(
                "Puzzle ${puzzle.id} (${puzzle.title}) did not end in CHECKMATE",
                BoardEvaluation.CHECKMATE,
                pos.evaluate()
            )
        }
    }

    @Test
    fun premoveDestinations_includePawnCapturesAndCastling() {
        val pos = ChessPosition.fromFen("r3k2r/8/8/8/8/8/4P3/R3K2R w KQkq - 0 1")
        val pawnTargets = pos.premoveDestinationsFrom(Square.fromAlgebraic("e2")!!, PieceColor.WHITE)
        assertTrue(Square.fromAlgebraic("e3")!! in pawnTargets)
        assertTrue(Square.fromAlgebraic("e4")!! in pawnTargets)
        assertTrue(Square.fromAlgebraic("d3")!! in pawnTargets)
        assertTrue(Square.fromAlgebraic("f3")!! in pawnTargets)

        val kingTargets = pos.premoveDestinationsFrom(Square.fromAlgebraic("e1")!!, PieceColor.WHITE)
        assertTrue(Square.fromAlgebraic("g1")!! in kingTargets)
        assertTrue(Square.fromAlgebraic("c1")!! in kingTargets)
    }

    @Test
    fun clubBadgesAndPieceSkins_matchExpectedThresholds() {
        assertEquals(11, PieceStyleOption.entries.size)
        assertEquals(6, BoardThemeOption.entries.size)
        assertEquals(PieceStyleOption.CBURNETT_INK, PieceStyleOption.fromKey("CBURNETT_INK"))
        assertEquals(PieceStyleOption.NEO_SATIN, PieceStyleOption.fromKey("NEO_SATIN"))
        assertEquals(BoardThemeOption.CLASSIC_WOOD, BoardThemeOption.fromKey("CLASSIC_WOOD"))

        val novice = UserProfile(elo = 1000L, wins = 0L, draws = 0L, losses = 0L, puzzlesSolved = 0L)
        assertTrue(ClubBadges.computeFor(novice).none { it.unlocked })

        val master = UserProfile(elo = 1710L, wins = 12L, draws = 2L, losses = 1L, puzzlesSolved = 10L)
        val badges = ClubBadges.computeFor(master)
        assertEquals(7, badges.size)
        assertTrue(badges.all { it.unlocked })
        assertFalse(ClubBadges.computeFor(novice.copy(wins = 1L)).first { it.id == "first_win" }.unlocked.not())
    }

    @Test
    fun timeCategory_resolutionAndPerModeElo_workAsExpected() {
        assertEquals(TimeCategory.BULLET, TimeCategory.fromMinutes(1L))
        assertEquals(TimeCategory.BLITZ, TimeCategory.fromMinutes(3L))
        assertEquals(TimeCategory.BLITZ, TimeCategory.fromMinutes(5L))
        assertEquals(TimeCategory.RAPID, TimeCategory.fromMinutes(10L))
        assertEquals(TimeCategory.RAPID, TimeCategory.fromMinutes(0L))

        val explicitBullet = ChessMatch(timeControlMinutes = 3L, timeCategory = "BULLET")
        assertEquals(TimeCategory.BULLET, explicitBullet.resolvedTimeCategory())

        val legacyRapid = ChessMatch(timeControlMinutes = 10L, timeCategory = null)
        assertEquals(TimeCategory.RAPID, legacyRapid.resolvedTimeCategory())

        val player = UserProfile(
            elo = 1150L,
            bulletElo = 1045L,
            blitzElo = 1220L,
            rapidElo = 1310L
        )
        assertEquals(1045L, player.eloFor(TimeCategory.BULLET))
        assertEquals(1220L, player.eloFor(TimeCategory.BLITZ))
        assertEquals(1310L, player.eloFor(TimeCategory.RAPID))
    }
}
