package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceType

/**
 * Renders the stark high-contrast tournament ink style (Lichess cburnett-inspired):
 * bold pure black/white fills with crisp interior bands and dots on black pieces.
 */
internal fun DrawScope.drawCburnettInkPiece(
    piece: ChessPiece,
    topLeft: Offset,
    squareSize: Float
) {
    fun px(x: Float) = topLeft.x + squareSize * x
    fun py(y: Float) = topLeft.y + squareSize * y

    val isWhite = piece.color == PieceColor.WHITE
    val ink = Color(0xFF0E0E0E)
    val ivory = Color(0xFFFFFFFF)
    val fill = if (isWhite) ivory else ink
    val outerStroke = ink
    val innerAccent = if (isWhite) ink else ivory
    val sw = (squareSize * 0.052f).coerceAtLeast(1.6f)
    val fineSw = (squareSize * 0.038f).coerceAtLeast(1.2f)

    when (piece.type) {
        PieceType.PAWN -> {
            val base = Path().apply {
                moveTo(px(0.24f), py(0.86f))
                lineTo(px(0.76f), py(0.86f))
                quadraticTo(px(0.75f), py(0.73f), px(0.62f), py(0.67f))
                quadraticTo(px(0.62f), py(0.55f), px(0.55f), py(0.46f))
                lineTo(px(0.45f), py(0.46f))
                quadraticTo(px(0.38f), py(0.55f), px(0.38f), py(0.67f))
                quadraticTo(px(0.25f), py(0.73f), px(0.24f), py(0.86f))
                close()
            }
            drawPath(base, color = fill, style = Fill)
            drawPath(base, color = outerStroke, style = Stroke(sw, join = StrokeJoin.Round))

            // Rounded collar bulge
            drawOval(
                color = fill,
                topLeft = Offset(px(0.36f), py(0.40f)),
                size = Size(squareSize * 0.28f, squareSize * 0.11f)
            )
            drawOval(
                color = outerStroke,
                topLeft = Offset(px(0.36f), py(0.40f)),
                size = Size(squareSize * 0.28f, squareSize * 0.11f),
                style = Stroke(sw)
            )

            // Smooth plump head
            drawCircle(color = fill, radius = squareSize * 0.145f, center = Offset(px(0.50f), py(0.29f)))
            drawCircle(
                color = outerStroke,
                radius = squareSize * 0.145f,
                center = Offset(px(0.50f), py(0.29f)),
                style = Stroke(sw)
            )
        }

        PieceType.ROOK -> {
            val path = Path().apply {
                moveTo(px(0.20f), py(0.86f))
                lineTo(px(0.80f), py(0.86f))
                lineTo(px(0.80f), py(0.78f))
                lineTo(px(0.73f), py(0.72f))
                lineTo(px(0.66f), py(0.66f))
                lineTo(px(0.66f), py(0.37f))
                lineTo(px(0.75f), py(0.30f))
                lineTo(px(0.75f), py(0.17f))
                lineTo(px(0.63f), py(0.17f))
                lineTo(px(0.63f), py(0.24f))
                lineTo(px(0.56f), py(0.24f))
                lineTo(px(0.56f), py(0.17f))
                lineTo(px(0.44f), py(0.17f))
                lineTo(px(0.44f), py(0.24f))
                lineTo(px(0.37f), py(0.24f))
                lineTo(px(0.37f), py(0.17f))
                lineTo(px(0.25f), py(0.17f))
                lineTo(px(0.25f), py(0.30f))
                lineTo(px(0.34f), py(0.37f))
                lineTo(px(0.34f), py(0.66f))
                lineTo(px(0.27f), py(0.72f))
                lineTo(px(0.20f), py(0.78f))
                close()
            }
            drawPath(path, color = fill, style = Fill)
            drawPath(path, color = outerStroke, style = Stroke(sw, join = StrokeJoin.Round))
            drawLine(innerAccent, Offset(px(0.34f), py(0.37f)), Offset(px(0.66f), py(0.37f)), fineSw)
            drawLine(innerAccent, Offset(px(0.33f), py(0.67f)), Offset(px(0.67f), py(0.67f)), fineSw)
            drawLine(innerAccent, Offset(px(0.25f), py(0.77f)), Offset(px(0.75f), py(0.77f)), fineSw)
        }

        PieceType.KNIGHT -> {
            val body = Path().apply {
                moveTo(px(0.21f), py(0.86f))
                lineTo(px(0.79f), py(0.86f))
                quadraticTo(px(0.79f), py(0.42f), px(0.65f), py(0.22f))
                lineTo(px(0.59f), py(0.13f))
                lineTo(px(0.52f), py(0.20f))
                lineTo(px(0.45f), py(0.12f))
                lineTo(px(0.42f), py(0.22f))
                quadraticTo(px(0.23f), py(0.35f), px(0.20f), py(0.52f))
                quadraticTo(px(0.21f), py(0.61f), px(0.31f), py(0.60f))
                quadraticTo(px(0.40f), py(0.56f), px(0.49f), py(0.48f))
                quadraticTo(px(0.44f), py(0.63f), px(0.32f), py(0.73f))
                lineTo(px(0.24f), py(0.79f))
                close()
            }
            drawPath(body, color = fill, style = Fill)
            drawPath(body, color = outerStroke, style = Stroke(sw, join = StrokeJoin.Round))
            // Crisp eye & nostril & mane highlight
            drawOval(
                color = innerAccent,
                topLeft = Offset(px(0.34f), py(0.34f)),
                size = Size(squareSize * 0.065f, squareSize * 0.042f)
            )
            drawCircle(color = innerAccent, radius = squareSize * 0.022f, center = Offset(px(0.255f), py(0.535f)))
            val mane = Path().apply {
                moveTo(px(0.63f), py(0.27f))
                quadraticTo(px(0.72f), py(0.48f), px(0.71f), py(0.77f))
            }
            drawPath(mane, color = innerAccent, style = Stroke(fineSw * 0.9f, cap = StrokeCap.Round))
            drawLine(innerAccent, Offset(px(0.23f), py(0.80f)), Offset(px(0.76f), py(0.80f)), fineSw)
        }

        PieceType.BISHOP -> {
            // Sweeping bishop pedestal ribbons
            val ribbons = Path().apply {
                moveTo(px(0.16f), py(0.85f))
                quadraticTo(px(0.32f), py(0.78f), px(0.50f), py(0.83f))
                quadraticTo(px(0.68f), py(0.78f), px(0.84f), py(0.85f))
                lineTo(px(0.80f), py(0.75f))
                quadraticTo(px(0.66f), py(0.70f), px(0.50f), py(0.74f))
                quadraticTo(px(0.34f), py(0.70f), px(0.20f), py(0.75f))
                close()
            }
            val mitre = Path().apply {
                moveTo(px(0.32f), py(0.68f))
                quadraticTo(px(0.26f), py(0.44f), px(0.50f), py(0.22f))
                quadraticTo(px(0.74f), py(0.44f), px(0.68f), py(0.68f))
                close()
            }
            drawPath(mitre, color = fill, style = Fill)
            drawPath(mitre, color = outerStroke, style = Stroke(sw, join = StrokeJoin.Round))
            drawPath(ribbons, color = fill, style = Fill)
            drawPath(ribbons, color = outerStroke, style = Stroke(sw, join = StrokeJoin.Round))

            // Top finial orb
            drawCircle(color = fill, radius = squareSize * 0.055f, center = Offset(px(0.50f), py(0.16f)))
            drawCircle(color = outerStroke, radius = squareSize * 0.055f, center = Offset(px(0.50f), py(0.16f)), style = Stroke(sw))
            if (!isWhite) {
                drawCircle(color = ivory, radius = squareSize * 0.023f, center = Offset(px(0.50f), py(0.16f)))
            }

            // Crisp interior '+' cross + curved base bands
            drawLine(innerAccent, Offset(px(0.50f), py(0.34f)), Offset(px(0.50f), py(0.51f)), fineSw * 1.05f, StrokeCap.Round)
            drawLine(innerAccent, Offset(px(0.42f), py(0.42f)), Offset(px(0.58f), py(0.42f)), fineSw * 1.05f, StrokeCap.Round)
            val collar = Path().apply {
                moveTo(px(0.34f), py(0.62f))
                quadraticTo(px(0.50f), py(0.58f), px(0.66f), py(0.62f))
                moveTo(px(0.33f), py(0.69f))
                quadraticTo(px(0.50f), py(0.65f), px(0.67f), py(0.69f))
            }
            drawPath(collar, color = innerAccent, style = Stroke(fineSw, cap = StrokeCap.Round))
        }

        PieceType.QUEEN -> {
            val crown = Path().apply {
                moveTo(px(0.24f), py(0.83f))
                quadraticTo(px(0.50f), py(0.88f), px(0.76f), py(0.83f))
                lineTo(px(0.73f), py(0.66f))
                lineTo(px(0.86f), py(0.30f))
                lineTo(px(0.65f), py(0.49f))
                lineTo(px(0.64f), py(0.22f))
                lineTo(px(0.53f), py(0.46f))
                lineTo(px(0.50f), py(0.18f))
                lineTo(px(0.47f), py(0.46f))
                lineTo(px(0.36f), py(0.22f))
                lineTo(px(0.35f), py(0.49f))
                lineTo(px(0.14f), py(0.30f))
                lineTo(px(0.27f), py(0.66f))
                close()
            }
            drawPath(crown, color = fill, style = Fill)
            drawPath(crown, color = outerStroke, style = Stroke(sw, join = StrokeJoin.Round))

            val tips = listOf(
                Offset(px(0.14f), py(0.29f)),
                Offset(px(0.36f), py(0.20f)),
                Offset(px(0.50f), py(0.16f)),
                Offset(px(0.64f), py(0.20f)),
                Offset(px(0.86f), py(0.29f))
            )
            tips.forEach { pt ->
                drawCircle(color = fill, radius = squareSize * 0.044f, center = pt)
                drawCircle(color = outerStroke, radius = squareSize * 0.044f, center = pt, style = Stroke(sw * 0.9f))
                if (!isWhite) {
                    drawCircle(color = ivory, radius = squareSize * 0.021f, center = pt)
                }
            }

            // Two curved base bands (distinctive cburnett queen look)
            val bands = Path().apply {
                moveTo(px(0.28f), py(0.67f))
                quadraticTo(px(0.50f), py(0.62f), px(0.72f), py(0.67f))
                moveTo(px(0.26f), py(0.75f))
                quadraticTo(px(0.50f), py(0.70f), px(0.74f), py(0.75f))
            }
            drawPath(bands, color = innerAccent, style = Stroke(fineSw, cap = StrokeCap.Round))
        }

        PieceType.KING -> {
            drawLine(outerStroke, Offset(px(0.50f), py(0.09f)), Offset(px(0.50f), py(0.28f)), sw * 1.25f, StrokeCap.Round)
            drawLine(outerStroke, Offset(px(0.41f), py(0.17f)), Offset(px(0.59f), py(0.17f)), sw * 1.25f, StrokeCap.Round)

            val body = Path().apply {
                moveTo(px(0.24f), py(0.83f))
                quadraticTo(px(0.50f), py(0.88f), px(0.76f), py(0.83f))
                lineTo(px(0.73f), py(0.66f))
                quadraticTo(px(0.90f), py(0.44f), px(0.72f), py(0.32f))
                quadraticTo(px(0.60f), py(0.28f), px(0.50f), py(0.37f))
                quadraticTo(px(0.40f), py(0.28f), px(0.28f), py(0.32f))
                quadraticTo(px(0.10f), py(0.44f), px(0.27f), py(0.66f))
                close()
            }
            drawPath(body, color = fill, style = Fill)
            drawPath(body, color = outerStroke, style = Stroke(sw, join = StrokeJoin.Round))

            // Central crown stem + inner lobe curves + two base bands
            drawLine(innerAccent, Offset(px(0.50f), py(0.37f)), Offset(px(0.50f), py(0.63f)), fineSw)
            val accents = Path().apply {
                moveTo(px(0.31f), py(0.61f))
                quadraticTo(px(0.22f), py(0.44f), px(0.36f), py(0.37f))
                moveTo(px(0.69f), py(0.61f))
                quadraticTo(px(0.78f), py(0.44f), px(0.64f), py(0.37f))
                moveTo(px(0.28f), py(0.68f))
                quadraticTo(px(0.50f), py(0.63f), px(0.72f), py(0.68f))
                moveTo(px(0.26f), py(0.76f))
                quadraticTo(px(0.50f), py(0.71f), px(0.74f), py(0.76f))
            }
            drawPath(accents, color = innerAccent, style = Stroke(fineSw, cap = StrokeCap.Round))
        }
    }
}

/**
 * Renders the smooth 2.5D satin style (Chess.com Neo-inspired):
 * soft pearl white / matte charcoal-slate with subtle right-edge shading and rounded curves.
 */
internal fun DrawScope.drawNeoSatinPiece(
    piece: ChessPiece,
    topLeft: Offset,
    squareSize: Float
) {
    fun px(x: Float) = topLeft.x + squareSize * x
    fun py(y: Float) = topLeft.y + squareSize * y

    val isWhite = piece.color == PieceColor.WHITE
    val fill = if (isWhite) Color(0xFFF8F9FA) else Color(0xFF4F5358)
    val shade = if (isWhite) Color(0xFFD2D8E0) else Color(0xFF36393D)
    val stroke = if (isWhite) Color(0xFF393C40) else Color(0xFF212326)
    val groove = if (isWhite) Color(0xFF565B62) else Color(0xFF282B2F)
    val sw = (squareSize * 0.044f).coerceAtLeast(1.4f)

    when (piece.type) {
        PieceType.PAWN -> {
            val body = Path().apply {
                moveTo(px(0.27f), py(0.84f))
                lineTo(px(0.73f), py(0.84f))
                quadraticTo(px(0.74f), py(0.73f), px(0.62f), py(0.68f))
                quadraticTo(px(0.59f), py(0.53f), px(0.56f), py(0.45f))
                lineTo(px(0.44f), py(0.45f))
                quadraticTo(px(0.41f), py(0.53f), px(0.38f), py(0.68f))
                quadraticTo(px(0.26f), py(0.73f), px(0.27f), py(0.84f))
                close()
            }
            drawPath(body, color = fill)
            val rightShade = Path().apply {
                moveTo(px(0.54f), py(0.46f))
                quadraticTo(px(0.57f), py(0.55f), px(0.60f), py(0.69f))
                quadraticTo(px(0.71f), py(0.74f), px(0.71f), py(0.83f))
                lineTo(px(0.60f), py(0.83f))
                quadraticTo(px(0.56f), py(0.65f), px(0.51f), py(0.46f))
                close()
            }
            drawPath(rightShade, color = shade)
            drawPath(body, color = stroke, style = Stroke(sw, join = StrokeJoin.Round))

            // Smooth flared collar
            drawRoundRect(
                color = fill,
                topLeft = Offset(px(0.34f), py(0.39f)),
                size = Size(squareSize * 0.32f, squareSize * 0.08f),
                cornerRadius = CornerRadius(squareSize * 0.04f)
            )
            drawRoundRect(
                color = stroke,
                topLeft = Offset(px(0.34f), py(0.39f)),
                size = Size(squareSize * 0.32f, squareSize * 0.08f),
                cornerRadius = CornerRadius(squareSize * 0.04f),
                style = Stroke(sw)
            )
            // Plump spherical head + subtle right crescent shade
            drawCircle(fill, squareSize * 0.145f, Offset(px(0.50f), py(0.28f)))
            drawArc(
                color = shade,
                startAngle = -40f,
                sweepAngle = 140f,
                useCenter = true,
                topLeft = Offset(px(0.355f), py(0.135f)),
                size = Size(squareSize * 0.29f, squareSize * 0.29f)
            )
            drawCircle(stroke, squareSize * 0.145f, Offset(px(0.50f), py(0.28f)), style = Stroke(sw))
        }

        PieceType.ROOK -> {
            val body = Path().apply {
                moveTo(px(0.23f), py(0.84f))
                lineTo(px(0.77f), py(0.84f))
                quadraticTo(px(0.77f), py(0.76f), px(0.68f), py(0.71f))
                lineTo(px(0.64f), py(0.65f))
                lineTo(px(0.64f), py(0.37f))
                lineTo(px(0.71f), py(0.31f))
                lineTo(px(0.71f), py(0.19f))
                lineTo(px(0.61f), py(0.19f))
                lineTo(px(0.61f), py(0.26f))
                lineTo(px(0.55f), py(0.26f))
                lineTo(px(0.55f), py(0.19f))
                lineTo(px(0.45f), py(0.19f))
                lineTo(px(0.45f), py(0.26f))
                lineTo(px(0.39f), py(0.26f))
                lineTo(px(0.39f), py(0.19f))
                lineTo(px(0.29f), py(0.19f))
                lineTo(px(0.29f), py(0.31f))
                lineTo(px(0.36f), py(0.37f))
                lineTo(px(0.36f), py(0.65f))
                lineTo(px(0.32f), py(0.71f))
                quadraticTo(px(0.23f), py(0.76f), px(0.23f), py(0.84f))
                close()
            }
            drawPath(body, color = fill)
            val rookShade = Path().apply {
                moveTo(px(0.57f), py(0.37f))
                lineTo(px(0.63f), py(0.37f))
                lineTo(px(0.63f), py(0.66f))
                lineTo(px(0.72f), py(0.75f))
                lineTo(px(0.74f), py(0.83f))
                lineTo(px(0.60f), py(0.83f))
                close()
            }
            drawPath(rookShade, color = shade)
            drawPath(body, color = stroke, style = Stroke(sw, join = StrokeJoin.Round))
            drawLine(groove, Offset(px(0.36f), py(0.37f)), Offset(px(0.64f), py(0.37f)), sw * 0.75f)
            drawLine(groove, Offset(px(0.33f), py(0.71f)), Offset(px(0.67f), py(0.71f)), sw * 0.75f)
        }

        PieceType.KNIGHT -> {
            val body = Path().apply {
                moveTo(px(0.23f), py(0.84f))
                lineTo(px(0.77f), py(0.84f))
                quadraticTo(px(0.76f), py(0.40f), px(0.62f), py(0.23f))
                lineTo(px(0.49f), py(0.14f))
                lineTo(px(0.44f), py(0.21f))
                quadraticTo(px(0.27f), py(0.31f), px(0.21f), py(0.49f))
                quadraticTo(px(0.22f), py(0.58f), px(0.32f), py(0.58f))
                quadraticTo(px(0.42f), py(0.55f), px(0.48f), py(0.48f))
                quadraticTo(px(0.44f), py(0.62f), px(0.30f), py(0.72f))
                quadraticTo(px(0.24f), py(0.76f), px(0.23f), py(0.84f))
                close()
            }
            drawPath(body, color = fill)
            val knightShade = Path().apply {
                moveTo(px(0.58f), py(0.25f))
                quadraticTo(px(0.74f), py(0.44f), px(0.74f), py(0.82f))
                lineTo(px(0.62f), py(0.82f))
                quadraticTo(px(0.63f), py(0.50f), px(0.53f), py(0.27f))
                close()
            }
            drawPath(knightShade, color = shade)
            drawPath(body, color = stroke, style = Stroke(sw, join = StrokeJoin.Round))
            drawCircle(color = groove, radius = squareSize * 0.027f, center = Offset(px(0.38f), py(0.35f)))
            drawLine(groove, Offset(px(0.29f), py(0.74f)), Offset(px(0.72f), py(0.74f)), sw * 0.75f, StrokeCap.Round)
        }

        PieceType.BISHOP -> {
            // Plump rounded teardrop mitre + smooth oval base
            val body = Path().apply {
                moveTo(px(0.26f), py(0.84f))
                lineTo(px(0.74f), py(0.84f))
                quadraticTo(px(0.75f), py(0.72f), px(0.63f), py(0.68f))
                quadraticTo(px(0.72f), py(0.43f), px(0.50f), py(0.21f))
                quadraticTo(px(0.28f), py(0.43f), px(0.37f), py(0.68f))
                quadraticTo(px(0.25f), py(0.72f), px(0.26f), py(0.84f))
                close()
            }
            drawPath(body, color = fill)
            val bShade = Path().apply {
                moveTo(px(0.51f), py(0.24f))
                quadraticTo(px(0.69f), py(0.44f), px(0.61f), py(0.68f))
                quadraticTo(px(0.72f), py(0.73f), px(0.72f), py(0.82f))
                lineTo(px(0.56f), py(0.82f))
                quadraticTo(px(0.59f), py(0.54f), px(0.51f), py(0.24f))
                close()
            }
            drawPath(bShade, color = shade)
            drawPath(body, color = stroke, style = Stroke(sw, join = StrokeJoin.Round))

            // Smooth rounded top orb
            drawCircle(color = fill, radius = squareSize * 0.055f, center = Offset(px(0.50f), py(0.165f)))
            drawCircle(color = stroke, radius = squareSize * 0.055f, center = Offset(px(0.50f), py(0.165f)), style = Stroke(sw))

            // Characteristic Chess.com Neo diagonal slit notch (no cross)
            drawLine(
                color = stroke,
                start = Offset(px(0.50f), py(0.45f)),
                end = Offset(px(0.61f), py(0.32f)),
                strokeWidth = sw * 1.15f,
                cap = StrokeCap.Round
            )
            drawLine(groove, Offset(px(0.36f), py(0.69f)), Offset(px(0.64f), py(0.69f)), sw * 0.8f, StrokeCap.Round)
        }

        PieceType.QUEEN -> {
            val crown = Path().apply {
                moveTo(px(0.24f), py(0.84f))
                lineTo(px(0.76f), py(0.84f))
                quadraticTo(px(0.77f), py(0.73f), px(0.67f), py(0.69f))
                lineTo(px(0.81f), py(0.33f))
                lineTo(px(0.64f), py(0.49f))
                lineTo(px(0.61f), py(0.24f))
                lineTo(px(0.50f), py(0.45f))
                lineTo(px(0.39f), py(0.24f))
                lineTo(px(0.36f), py(0.49f))
                lineTo(px(0.19f), py(0.33f))
                lineTo(px(0.33f), py(0.69f))
                quadraticTo(px(0.23f), py(0.73f), px(0.24f), py(0.84f))
                close()
            }
            drawPath(crown, color = fill)
            val qShade = Path().apply {
                moveTo(px(0.61f), py(0.26f))
                lineTo(px(0.64f), py(0.49f))
                lineTo(px(0.79f), py(0.35f))
                lineTo(px(0.66f), py(0.69f))
                quadraticTo(px(0.75f), py(0.74f), px(0.74f), py(0.83f))
                lineTo(px(0.56f), py(0.83f))
                close()
            }
            drawPath(qShade, color = shade)
            drawPath(crown, color = stroke, style = Stroke(sw, join = StrokeJoin.Round))

            val tips = listOf(
                Offset(px(0.19f), py(0.31f)),
                Offset(px(0.39f), py(0.22f)),
                Offset(px(0.50f), py(0.18f)),
                Offset(px(0.61f), py(0.22f)),
                Offset(px(0.81f), py(0.31f))
            )
            drawLine(stroke, Offset(px(0.50f), py(0.44f)), Offset(px(0.50f), py(0.20f)), sw)
            tips.forEach { pt ->
                drawCircle(color = fill, radius = squareSize * 0.042f, center = pt)
                drawCircle(color = stroke, radius = squareSize * 0.042f, center = pt, style = Stroke(sw * 0.9f))
            }
            drawLine(groove, Offset(px(0.31f), py(0.71f)), Offset(px(0.69f), py(0.71f)), sw * 0.8f, StrokeCap.Round)
        }

        PieceType.KING -> {
            // Stout rounded cross
            drawLine(stroke, Offset(px(0.50f), py(0.11f)), Offset(px(0.50f), py(0.29f)), sw * 1.35f, StrokeCap.Round)
            drawLine(stroke, Offset(px(0.41f), py(0.18f)), Offset(px(0.59f), py(0.18f)), sw * 1.35f, StrokeCap.Round)

            val body = Path().apply {
                moveTo(px(0.24f), py(0.84f))
                lineTo(px(0.76f), py(0.84f))
                quadraticTo(px(0.77f), py(0.73f), px(0.67f), py(0.67f))
                quadraticTo(px(0.85f), py(0.43f), px(0.68f), py(0.31f))
                quadraticTo(px(0.57f), py(0.28f), px(0.50f), py(0.37f))
                quadraticTo(px(0.43f), py(0.28f), px(0.32f), py(0.31f))
                quadraticTo(px(0.15f), py(0.43f), px(0.33f), py(0.67f))
                quadraticTo(px(0.23f), py(0.73f), px(0.24f), py(0.84f))
                close()
            }
            drawPath(body, color = fill)
            val kShade = Path().apply {
                moveTo(px(0.52f), py(0.37f))
                quadraticTo(px(0.61f), py(0.30f), px(0.68f), py(0.33f))
                quadraticTo(px(0.82f), py(0.44f), px(0.66f), py(0.67f))
                quadraticTo(px(0.75f), py(0.74f), px(0.74f), py(0.83f))
                lineTo(px(0.54f), py(0.83f))
                close()
            }
            drawPath(kShade, color = shade)
            drawPath(body, color = stroke, style = Stroke(sw, join = StrokeJoin.Round))
            drawLine(groove, Offset(px(0.50f), py(0.38f)), Offset(px(0.50f), py(0.66f)), sw * 0.8f)
            drawLine(groove, Offset(px(0.31f), py(0.71f)), Offset(px(0.69f), py(0.71f)), sw * 0.8f, StrokeCap.Round)
        }
    }
}
