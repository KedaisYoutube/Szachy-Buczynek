package com.example.chess

import androidx.compose.ui.graphics.Color

enum class PieceColor {
    WHITE, BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
    fun fenChar(): Char = if (this == WHITE) 'w' else 'b'
}

enum class PieceType(val fenLetter: Char, val sanLetter: String, val materialValue: Int) {
    PAWN('p', "", 1),
    KNIGHT('n', "N", 3),
    BISHOP('b', "B", 3),
    ROOK('r', "R", 5),
    QUEEN('q', "Q", 9),
    KING('k', "K", 0)
}

data class ChessPiece(
    val color: PieceColor,
    val type: PieceType
) {
    fun toFenChar(): Char {
        val c = type.fenLetter
        return if (color == PieceColor.WHITE) c.uppercaseChar() else c
    }

    companion object {
        fun fromFenChar(c: Char): ChessPiece? {
            val color = if (c.isUpperCase()) PieceColor.WHITE else PieceColor.BLACK
            val type = when (c.lowercaseChar()) {
                'p' -> PieceType.PAWN
                'n' -> PieceType.KNIGHT
                'b' -> PieceType.BISHOP
                'r' -> PieceType.ROOK
                'q' -> PieceType.QUEEN
                'k' -> PieceType.KING
                else -> return null
            }
            return ChessPiece(color, type)
        }
    }
}

data class Square(val row: Int, val col: Int) {
    fun isValid(): Boolean = row in 0..7 && col in 0..7

    fun toAlgebraic(): String {
        val file = ('a' + col)
        val rank = (8 - row)
        return "$file$rank"
    }

    companion object {
        fun fromAlgebraic(s: String): Square? {
            if (s.length < 2) return null
            val col = s[0] - 'a'
            val rank = s[1].digitToIntOrNull() ?: return null
            val row = 8 - rank
            return Square(row, col).takeIf { it.isValid() }
        }
    }
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
) {
    fun toFen(): String {
        val sb = StringBuilder()
        if (whiteKingSide) sb.append('K')
        if (whiteQueenSide) sb.append('Q')
        if (blackKingSide) sb.append('k')
        if (blackQueenSide) sb.append('q')
        return if (sb.isEmpty()) "-" else sb.toString()
    }

    companion object {
        fun fromFen(s: String): CastlingRights {
            if (s == "-") return CastlingRights(false, false, false, false)
            return CastlingRights(
                whiteKingSide = 'K' in s,
                whiteQueenSide = 'Q' in s,
                blackKingSide = 'k' in s,
                blackQueenSide = 'q' in s
            )
        }
    }
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val promotion: PieceType? = null,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false,
    val isEnPassant: Boolean = false,
    val isCapture: Boolean = false
) {
    fun toUci(): String {
        val promo = promotion?.fenLetter?.toString() ?: ""
        return "${from.toAlgebraic()}${to.toAlgebraic()}$promo"
    }
}

enum class BoardEvaluation {
    IN_PROGRESS,
    CHECK,
    CHECKMATE,
    STALEMATE,
    INSUFFICIENT_MATERIAL,
    FIFTY_MOVE_RULE
}

enum class BoardThemeOption(
    val key: String,
    val displayName: String,
    val lightSquare: Color,
    val darkSquare: Color,
    val accentHighlight: Color,
    val coordinateColor: Color
) {
    WALNUT(
        key = "WALNUT",
        displayName = "Orzech Królewski",
        lightSquare = Color(0xFFEBD7B5),
        darkSquare = Color(0xFF8B5E3C),
        accentHighlight = Color(0xFFD4AF37),
        coordinateColor = Color(0xFF5A3921)
    ),
    EMERALD(
        key = "EMERALD",
        displayName = "Szmaragd Turniejowy",
        lightSquare = Color(0xFFEEEED2),
        darkSquare = Color(0xFF4F7D56),
        accentHighlight = Color(0xFFF6F669),
        coordinateColor = Color(0xFF2F5334)
    ),
    OBSIDIAN(
        key = "OBSIDIAN",
        displayName = "Czarny Obsydian",
        lightSquare = Color(0xFF56504A),
        darkSquare = Color(0xFF282420),
        accentHighlight = Color(0xFFE6C260),
        coordinateColor = Color(0xFFD4AF37)
    ),
    MARBLE(
        key = "MARBLE",
        displayName = "Marmur Alpejski",
        lightSquare = Color(0xFFF2F0EC),
        darkSquare = Color(0xFF7B8894),
        accentHighlight = Color(0xFF5FA8D3),
        coordinateColor = Color(0xFF3E4A56)
    ),
    MIDNIGHT(
        key = "MIDNIGHT",
        displayName = "Błękit Północy",
        lightSquare = Color(0xFFDCE3EC),
        darkSquare = Color(0xFF3D5A80),
        accentHighlight = Color(0xFF72B5E8),
        coordinateColor = Color(0xFF22354D)
    ),
    CLASSIC_WOOD(
        key = "CLASSIC_WOOD",
        displayName = "Drewno Turniejowe",
        lightSquare = Color(0xFFF0D9B5),
        darkSquare = Color(0xFFB58863),
        accentHighlight = Color(0xFFCDD26A),
        coordinateColor = Color(0xFF8A6343)
    );

    companion object {
        fun fromKey(key: String): BoardThemeOption =
            entries.firstOrNull { it.key == key } ?: WALNUT
    }
}

enum class PieceStyleOption(
    val key: String,
    val displayName: String,
    val description: String,
    val whiteFill: Color,
    val whiteStroke: Color,
    val blackFill: Color,
    val blackStroke: Color
) {
    CLASSIC(
        key = "CLASSIC",
        displayName = "Klasyczne Staunton",
        description = "Kość słoniowa i heban",
        whiteFill = Color(0xFFFDF8EE),
        whiteStroke = Color(0xFF2C221A),
        blackFill = Color(0xFF241E1A),
        blackStroke = Color(0xFFD8CBB8)
    ),
    CBURNETT_INK(
        key = "CBURNETT_INK",
        displayName = "Turniejowy Tusz",
        description = "Kontrastowy styl szachowy z białymi akcentami",
        whiteFill = Color(0xFFFFFFFF),
        whiteStroke = Color(0xFF0E0E0E),
        blackFill = Color(0xFF0E0E0E),
        blackStroke = Color(0xFF0E0E0E)
    ),
    NEO_SATIN(
        key = "NEO_SATIN",
        displayName = "Neo Satynowe",
        description = "Gładkie figury 2.5D w perle i graficie",
        whiteFill = Color(0xFFF8F9FA),
        whiteStroke = Color(0xFF3B3E42),
        blackFill = Color(0xFF4F5357),
        blackStroke = Color(0xFF232528)
    ),
    MODERN(
        key = "MODERN",
        displayName = "Minimalistyczne",
        description = "Czysta geometria Bauhaus",
        whiteFill = Color(0xFFFFFFFF),
        whiteStroke = Color(0xFF1F242B),
        blackFill = Color(0xFF1F242B),
        blackStroke = Color(0xFFE0E6ED)
    ),
    ROYAL_GOLD(
        key = "ROYAL_GOLD",
        displayName = "Królewskie Złoto",
        description = "Szczotkowane złoto i brąz",
        whiteFill = Color(0xFFF5D46B),
        whiteStroke = Color(0xFF4D3408),
        blackFill = Color(0xFF3B2418),
        blackStroke = Color(0xFFE0B856)
    ),
    NEON(
        key = "NEON",
        displayName = "Cyber Neon",
        description = "Błękitny i rubinowy blask",
        whiteFill = Color(0xFF56F0E8),
        whiteStroke = Color(0xFF0A2A33),
        blackFill = Color(0xFFD93B6B),
        blackStroke = Color(0xFFFFD1DF)
    ),
    EMERALD_JADE(
        key = "EMERALD_JADE",
        displayName = "Szmaragdowy Jadeit",
        description = "Królewski nefryt i leśny onyks",
        whiteFill = Color(0xFFDDF8EB),
        whiteStroke = Color(0xFF144530),
        blackFill = Color(0xFF17412F),
        blackStroke = Color(0xFF7DE0B4)
    ),
    CRIMSON_RUBY(
        key = "CRIMSON_RUBY",
        displayName = "Rubinowy Dwór",
        description = "Perłowa biel i głęboki karmin",
        whiteFill = Color(0xFFFFEFEA),
        whiteStroke = Color(0xFF691824),
        blackFill = Color(0xFF5B141E),
        blackStroke = Color(0xFFFFADA4)
    ),
    FROST_CRYSTAL(
        key = "FROST_CRYSTAL",
        displayName = "Lodowy Kryształ",
        description = "Mroźny błękit i granat północy",
        whiteFill = Color(0xFFE6F4FF),
        whiteStroke = Color(0xFF183A5E),
        blackFill = Color(0xFF1A3256),
        blackStroke = Color(0xFF97D2FF)
    ),
    OBSIDIAN_IRON(
        key = "OBSIDIAN_IRON",
        displayName = "Kuta Stal",
        description = "Szczotkowany tytan i czarny żeliw",
        whiteFill = Color(0xFFD8DEE8),
        whiteStroke = Color(0xFF1E242D),
        blackFill = Color(0xFF191D24),
        blackStroke = Color(0xFFA6B2C2)
    ),
    WOOD_CARVED(
        key = "WOOD_CARVED",
        displayName = "Rzeźbione Drewno",
        description = "Szlachetny klon i palisander",
        whiteFill = Color(0xFFECC998),
        whiteStroke = Color(0xFF4F2D14),
        blackFill = Color(0xFF542914),
        blackStroke = Color(0xFFDDB07E)
    );

    companion object {
        fun fromKey(key: String): PieceStyleOption =
            entries.firstOrNull { it.key == key } ?: CLASSIC
    }
}
