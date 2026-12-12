package com.example.chess

import kotlin.math.abs

data class ChessPosition(
    val board: List<List<ChessPiece?>>,
    val turn: PieceColor = PieceColor.WHITE,
    val castling: CastlingRights = CastlingRights(),
    val enPassant: Square? = null,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1
) {
    fun pieceAt(square: Square): ChessPiece? =
        if (square.isValid()) board[square.row][square.col] else null

    fun toFen(): String {
        val sb = StringBuilder()
        for (r in 0..7) {
            var empty = 0
            for (c in 0..7) {
                val p = board[r][c]
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.toFenChar())
                }
            }
            if (empty > 0) sb.append(empty)
            if (r < 7) sb.append('/')
        }
        sb.append(' ').append(turn.fenChar())
        sb.append(' ').append(castling.toFen())
        sb.append(' ').append(enPassant?.toAlgebraic() ?: "-")
        sb.append(' ').append(halfMoveClock)
        sb.append(' ').append(fullMoveNumber)
        return sb.toString()
    }

    fun legalMoves(): List<ChessMove> {
        val pseudo = generatePseudoLegalMoves(turn)
        return pseudo.filter { move ->
            val next = applyMoveRaw(move)
            !next.isKingInCheck(turn)
        }
    }

    fun legalMovesFrom(square: Square): List<ChessMove> {
        val piece = pieceAt(square) ?: return emptyList()
        if (piece.color != turn) return emptyList()
        return legalMoves().filter { it.from == square }
    }

    fun premoveDestinationsFrom(square: Square, color: PieceColor): Set<Square> {
        val piece = pieceAt(square) ?: return emptySet()
        if (piece.color != color) return emptySet()
        val dests = mutableSetOf<Square>()
        when (piece.type) {
            PieceType.PAWN -> {
                val dir = if (color == PieceColor.WHITE) -1 else 1
                val startRow = if (color == PieceColor.WHITE) 6 else 1
                val one = Square(square.row + dir, square.col)
                if (one.isValid()) dests.add(one)
                if (square.row == startRow) {
                    val two = Square(square.row + dir * 2, square.col)
                    if (two.isValid()) dests.add(two)
                }
                for (dc in listOf(-1, 1)) {
                    val diag = Square(square.row + dir, square.col + dc)
                    if (diag.isValid()) dests.add(diag)
                }
            }
            PieceType.KNIGHT -> {
                val offsets = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
                for ((dr, dc) in offsets) {
                    val to = Square(square.row + dr, square.col + dc)
                    if (to.isValid()) dests.add(to)
                }
            }
            PieceType.BISHOP -> addPremoveSliding(square, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1), dests)
            PieceType.ROOK -> addPremoveSliding(square, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1), dests)
            PieceType.QUEEN -> addPremoveSliding(
                square,
                listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1),
                dests
            )
            PieceType.KING -> {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr == 0 && dc == 0) continue
                        val to = Square(square.row + dr, square.col + dc)
                        if (to.isValid()) dests.add(to)
                    }
                }
                if (color == PieceColor.WHITE && square == Square(7, 4)) {
                    if (castling.whiteKingSide) dests.add(Square(7, 6))
                    if (castling.whiteQueenSide) dests.add(Square(7, 2))
                } else if (color == PieceColor.BLACK && square == Square(0, 4)) {
                    if (castling.blackKingSide) dests.add(Square(0, 6))
                    if (castling.blackQueenSide) dests.add(Square(0, 2))
                }
            }
        }
        return dests
    }

    private fun addPremoveSliding(from: Square, dirs: List<Pair<Int, Int>>, out: MutableSet<Square>) {
        for ((dr, dc) in dirs) {
            var r = from.row + dr
            var c = from.col + dc
            while (r in 0..7 && c in 0..7) {
                out.add(Square(r, c))
                r += dr
                c += dc
            }
        }
    }

    fun isKingInCheck(color: PieceColor = turn): Boolean {
        val kingSq = findKing(color) ?: return false
        return isSquareAttackedBy(kingSq, color.opposite())
    }

    fun evaluate(): BoardEvaluation {
        val moves = legalMoves()
        val inCheck = isKingInCheck(turn)
        if (moves.isEmpty()) {
            return if (inCheck) BoardEvaluation.CHECKMATE else BoardEvaluation.STALEMATE
        }
        if (halfMoveClock >= 100) return BoardEvaluation.FIFTY_MOVE_RULE
        if (hasInsufficientMaterial()) return BoardEvaluation.INSUFFICIENT_MATERIAL
        if (inCheck) return BoardEvaluation.CHECK
        return BoardEvaluation.IN_PROGRESS
    }

    fun makeMoveWithSan(move: ChessMove): Pair<ChessPosition, String> {
        val movingPiece = pieceAt(move.from)
        val sanBase = buildSanPrefix(move, movingPiece)
        val next = applyMoveRaw(move)
        val eval = next.evaluate()
        val suffix = when (eval) {
            BoardEvaluation.CHECKMATE -> "#"
            BoardEvaluation.CHECK -> "+"
            else -> ""
        }
        return next to "$sanBase$suffix"
    }

    fun capturedPiecesByColor(): Pair<List<PieceType>, List<PieceType>> {
        val initialCounts = mapOf(
            PieceType.QUEEN to 1,
            PieceType.ROOK to 2,
            PieceType.BISHOP to 2,
            PieceType.KNIGHT to 2,
            PieceType.PAWN to 8
        )
        val whitePresent = mutableMapOf<PieceType, Int>()
        val blackPresent = mutableMapOf<PieceType, Int>()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c] ?: continue
                if (p.type == PieceType.KING) continue
                val map = if (p.color == PieceColor.WHITE) whitePresent else blackPresent
                map[p.type] = (map[p.type] ?: 0) + 1
            }
        }
        val capturedBlack = mutableListOf<PieceType>() // pieces captured by White
        val capturedWhite = mutableListOf<PieceType>() // pieces captured by Black
        for ((type, count) in initialCounts) {
            repeat((count - (blackPresent[type] ?: 0)).coerceAtLeast(0)) { capturedBlack.add(type) }
            repeat((count - (whitePresent[type] ?: 0)).coerceAtLeast(0)) { capturedWhite.add(type) }
        }
        return capturedBlack to capturedWhite
    }

    fun materialAdvantage(): Int {
        var score = 0
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c] ?: continue
                if (p.color == PieceColor.WHITE) score += p.type.materialValue
                else score -= p.type.materialValue
            }
        }
        return score
    }

    private fun buildSanPrefix(move: ChessMove, piece: ChessPiece?): String {
        if (piece == null) return move.toUci()
        if (move.isCastleKingSide) return "O-O"
        if (move.isCastleQueenSide) return "O-O-O"
        val dest = move.to.toAlgebraic()
        if (piece.type == PieceType.PAWN) {
            val capturePrefix = if (move.isCapture) "${'a' + move.from.col}x" else ""
            val promoSuffix = move.promotion?.let { "=${it.sanLetter}" } ?: ""
            return "$capturePrefix$dest$promoSuffix"
        }
        val others = legalMoves().filter {
            it.to == move.to &&
                it.from != move.from &&
                pieceAt(it.from)?.type == piece.type
        }
        val disambig = when {
            others.isEmpty() -> ""
            others.none { it.from.col == move.from.col } -> "${'a' + move.from.col}"
            others.none { it.from.row == move.from.row } -> "${8 - move.from.row}"
            else -> move.from.toAlgebraic()
        }
        val capture = if (move.isCapture) "x" else ""
        return "${piece.type.sanLetter}$disambig$capture$dest"
    }

    private fun findKing(color: PieceColor): Square? {
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p?.color == color && p.type == PieceType.KING) {
                    return Square(r, c)
                }
            }
        }
        return null
    }

    private fun hasInsufficientMaterial(): Boolean {
        val whiteMinors = mutableListOf<Pair<PieceType, Square>>()
        val blackMinors = mutableListOf<Pair<PieceType, Square>>()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c] ?: continue
                when (p.type) {
                    PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return false
                    PieceType.KNIGHT, PieceType.BISHOP -> {
                        val list = if (p.color == PieceColor.WHITE) whiteMinors else blackMinors
                        list.add(p.type to Square(r, c))
                    }
                    PieceType.KING -> Unit
                }
            }
        }
        if (whiteMinors.isEmpty() && blackMinors.isEmpty()) return true
        if (whiteMinors.size <= 1 && blackMinors.isEmpty()) return true
        if (blackMinors.size <= 1 && whiteMinors.isEmpty()) return true
        if (whiteMinors.size == 1 && blackMinors.size == 1 &&
            whiteMinors[0].first == PieceType.BISHOP && blackMinors[0].first == PieceType.BISHOP
        ) {
            val wSq = whiteMinors[0].second
            val bSq = blackMinors[0].second
            return ((wSq.row + wSq.col) % 2) == ((bSq.row + bSq.col) % 2)
        }
        return false
    }

    private fun isSquareAttackedBy(sq: Square, attacker: PieceColor): Boolean {
        // Pawn attacks
        val pawnSourceRow = if (attacker == PieceColor.WHITE) sq.row + 1 else sq.row - 1
        for (dc in listOf(-1, 1)) {
            val ps = Square(pawnSourceRow, sq.col + dc)
            if (ps.isValid()) {
                val p = pieceAt(ps)
                if (p?.color == attacker && p.type == PieceType.PAWN) return true
            }
        }
        // Knight attacks
        val knightOffsets = listOf(
            -2 to -1, -2 to 1, -1 to -2, -1 to 2,
            1 to -2, 1 to 2, 2 to -1, 2 to 1
        )
        for ((dr, dc) in knightOffsets) {
            val ks = Square(sq.row + dr, sq.col + dc)
            if (ks.isValid()) {
                val p = pieceAt(ks)
                if (p?.color == attacker && p.type == PieceType.KNIGHT) return true
            }
        }
        // King attacks
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val ks = Square(sq.row + dr, sq.col + dc)
                if (ks.isValid()) {
                    val p = pieceAt(ks)
                    if (p?.color == attacker && p.type == PieceType.KING) return true
                }
            }
        }
        // Orthogonal sliders (Rook / Queen)
        val orthoDirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for ((dr, dc) in orthoDirs) {
            var r = sq.row + dr
            var c = sq.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r][c]
                if (p != null) {
                    if (p.color == attacker && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
        // Diagonal sliders (Bishop / Queen)
        val diagDirs = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
        for ((dr, dc) in diagDirs) {
            var r = sq.row + dr
            var c = sq.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r][c]
                if (p != null) {
                    if (p.color == attacker && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
        return false
    }

    private fun generatePseudoLegalMoves(color: PieceColor): List<ChessMove> {
        val result = mutableListOf<ChessMove>()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c] ?: continue
                if (p.color != color) continue
                val from = Square(r, c)
                when (p.type) {
                    PieceType.PAWN -> addPawnMoves(from, color, result)
                    PieceType.KNIGHT -> addKnightMoves(from, color, result)
                    PieceType.BISHOP -> addSlidingMoves(from, color, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1), result)
                    PieceType.ROOK -> addSlidingMoves(from, color, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1), result)
                    PieceType.QUEEN -> addSlidingMoves(
                        from,
                        color,
                        listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1),
                        result
                    )
                    PieceType.KING -> addKingMoves(from, color, result)
                }
            }
        }
        return result
    }

    private fun addPawnMoves(from: Square, color: PieceColor, out: MutableList<ChessMove>) {
        val dir = if (color == PieceColor.WHITE) -1 else 1
        val startRow = if (color == PieceColor.WHITE) 6 else 1
        val promoRow = if (color == PieceColor.WHITE) 0 else 7
        val promos = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

        // Forward 1
        val one = Square(from.row + dir, from.col)
        if (one.isValid() && pieceAt(one) == null) {
            if (one.row == promoRow) {
                promos.forEach { out.add(ChessMove(from, one, promotion = it)) }
            } else {
                out.add(ChessMove(from, one))
                // Forward 2
                val two = Square(from.row + dir * 2, from.col)
                if (from.row == startRow && two.isValid() && pieceAt(two) == null) {
                    out.add(ChessMove(from, two))
                }
            }
        }

        // Captures + En Passant
        for (dc in listOf(-1, 1)) {
            val target = Square(from.row + dir, from.col + dc)
            if (!target.isValid()) continue
            val occupant = pieceAt(target)
            if (occupant != null && occupant.color != color) {
                if (target.row == promoRow) {
                    promos.forEach { out.add(ChessMove(from, target, promotion = it, isCapture = true)) }
                } else {
                    out.add(ChessMove(from, target, isCapture = true))
                }
            } else if (enPassant != null && target == enPassant) {
                val epPawn = pieceAt(Square(from.row, target.col))
                if (epPawn != null && epPawn.color != color && epPawn.type == PieceType.PAWN) {
                    out.add(ChessMove(from, target, isEnPassant = true, isCapture = true))
                }
            }
        }
    }

    private fun addKnightMoves(from: Square, color: PieceColor, out: MutableList<ChessMove>) {
        val offsets = listOf(
            -2 to -1, -2 to 1, -1 to -2, -1 to 2,
            1 to -2, 1 to 2, 2 to -1, 2 to 1
        )
        for ((dr, dc) in offsets) {
            val to = Square(from.row + dr, from.col + dc)
            if (!to.isValid()) continue
            val occ = pieceAt(to)
            if (occ == null) {
                out.add(ChessMove(from, to))
            } else if (occ.color != color) {
                out.add(ChessMove(from, to, isCapture = true))
            }
        }
    }

    private fun addSlidingMoves(
        from: Square,
        color: PieceColor,
        dirs: List<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        for ((dr, dc) in dirs) {
            var r = from.row + dr
            var c = from.col + dc
            while (r in 0..7 && c in 0..7) {
                val to = Square(r, c)
                val occ = board[r][c]
                if (occ == null) {
                    out.add(ChessMove(from, to))
                } else {
                    if (occ.color != color) {
                        out.add(ChessMove(from, to, isCapture = true))
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
    }

    private fun addKingMoves(from: Square, color: PieceColor, out: MutableList<ChessMove>) {
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val to = Square(from.row + dr, from.col + dc)
                if (!to.isValid()) continue
                val occ = pieceAt(to)
                if (occ == null) {
                    out.add(ChessMove(from, to))
                } else if (occ.color != color) {
                    out.add(ChessMove(from, to, isCapture = true))
                }
            }
        }

        // Castling
        val enemy = color.opposite()
        if (color == PieceColor.WHITE && from == Square(7, 4) && !isSquareAttackedBy(from, enemy)) {
            if (castling.whiteKingSide &&
                board[7][5] == null && board[7][6] == null &&
                board[7][7] == ChessPiece(PieceColor.WHITE, PieceType.ROOK) &&
                !isSquareAttackedBy(Square(7, 5), enemy) &&
                !isSquareAttackedBy(Square(7, 6), enemy)
            ) {
                out.add(ChessMove(from, Square(7, 6), isCastleKingSide = true))
            }
            if (castling.whiteQueenSide &&
                board[7][3] == null && board[7][2] == null && board[7][1] == null &&
                board[7][0] == ChessPiece(PieceColor.WHITE, PieceType.ROOK) &&
                !isSquareAttackedBy(Square(7, 3), enemy) &&
                !isSquareAttackedBy(Square(7, 2), enemy)
            ) {
                out.add(ChessMove(from, Square(7, 2), isCastleQueenSide = true))
            }
        } else if (color == PieceColor.BLACK && from == Square(0, 4) && !isSquareAttackedBy(from, enemy)) {
            if (castling.blackKingSide &&
                board[0][5] == null && board[0][6] == null &&
                board[0][7] == ChessPiece(PieceColor.BLACK, PieceType.ROOK) &&
                !isSquareAttackedBy(Square(0, 5), enemy) &&
                !isSquareAttackedBy(Square(0, 6), enemy)
            ) {
                out.add(ChessMove(from, Square(0, 6), isCastleKingSide = true))
            }
            if (castling.blackQueenSide &&
                board[0][3] == null && board[0][2] == null && board[0][1] == null &&
                board[0][0] == ChessPiece(PieceColor.BLACK, PieceType.ROOK) &&
                !isSquareAttackedBy(Square(0, 3), enemy) &&
                !isSquareAttackedBy(Square(0, 2), enemy)
            ) {
                out.add(ChessMove(from, Square(0, 2), isCastleQueenSide = true))
            }
        }
    }

    internal fun applyMoveRaw(move: ChessMove): ChessPosition {
        val grid = Array(8) { r -> Array(8) { c -> board[r][c] } }
        val moving = grid[move.from.row][move.from.col] ?: return this
        val captured = grid[move.to.row][move.to.col]

        grid[move.from.row][move.from.col] = null
        grid[move.to.row][move.to.col] = if (move.promotion != null) {
            ChessPiece(moving.color, move.promotion)
        } else {
            moving
        }

        if (move.isEnPassant) {
            grid[move.from.row][move.to.col] = null
        }

        if (move.isCastleKingSide) {
            val rook = grid[move.from.row][7]
            grid[move.from.row][7] = null
            grid[move.from.row][5] = rook
        } else if (move.isCastleQueenSide) {
            val rook = grid[move.from.row][0]
            grid[move.from.row][0] = null
            grid[move.from.row][3] = rook
        }

        val newCastling = CastlingRights(
            whiteKingSide = castling.whiteKingSide &&
                !(moving.color == PieceColor.WHITE && moving.type == PieceType.KING) &&
                move.from != Square(7, 7) && move.to != Square(7, 7),
            whiteQueenSide = castling.whiteQueenSide &&
                !(moving.color == PieceColor.WHITE && moving.type == PieceType.KING) &&
                move.from != Square(7, 0) && move.to != Square(7, 0),
            blackKingSide = castling.blackKingSide &&
                !(moving.color == PieceColor.BLACK && moving.type == PieceType.KING) &&
                move.from != Square(0, 7) && move.to != Square(0, 7),
            blackQueenSide = castling.blackQueenSide &&
                !(moving.color == PieceColor.BLACK && moving.type == PieceType.KING) &&
                move.from != Square(0, 0) && move.to != Square(0, 0)
        )

        val newEnPassant = if (moving.type == PieceType.PAWN && abs(move.to.row - move.from.row) == 2) {
            Square((move.from.row + move.to.row) / 2, move.from.col)
        } else {
            null
        }

        val newHalfMove = if (moving.type == PieceType.PAWN || captured != null || move.isEnPassant) {
            0
        } else {
            halfMoveClock + 1
        }
        val newFullMove = if (turn == PieceColor.BLACK) fullMoveNumber + 1 else fullMoveNumber

        return ChessPosition(
            board = grid.map { it.toList() },
            turn = turn.opposite(),
            castling = newCastling,
            enPassant = newEnPassant,
            halfMoveClock = newHalfMove,
            fullMoveNumber = newFullMove
        )
    }

    companion object {
        const val INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        fun fromFen(fen: String): ChessPosition {
            val parts = fen.trim().split(" ")
            val rows = parts.getOrNull(0)?.split("/") ?: return fromFen(INITIAL_FEN)
            if (rows.size != 8) return fromFen(INITIAL_FEN)

            val grid = List(8) { r ->
                val line = rows[r]
                val rowList = MutableList<ChessPiece?>(8) { null }
                var col = 0
                for (ch in line) {
                    if (ch.isDigit()) {
                        col += ch.digitToInt()
                    } else if (col in 0..7) {
                        rowList[col] = ChessPiece.fromFenChar(ch)
                        col++
                    }
                }
                rowList.toList()
            }

            val turn = if (parts.getOrNull(1) == "b") PieceColor.BLACK else PieceColor.WHITE
            val castling = CastlingRights.fromFen(parts.getOrNull(2) ?: "-")
            val ep = parts.getOrNull(3)?.takeIf { it != "-" }?.let { Square.fromAlgebraic(it) }
            val half = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val full = parts.getOrNull(5)?.toIntOrNull() ?: 1
            return ChessPosition(grid, turn, castling, ep, half, full)
        }
    }
}
