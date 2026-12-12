package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import com.example.chess.PieceStyleOption
import com.example.chess.PieceType

@Composable
fun ChessPieceIcon(
    piece: ChessPiece,
    style: PieceStyleOption,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawChessPiece(
            piece = piece,
            style = style,
            topLeft = Offset.Zero,
            squareSize = minOf(size.width, size.height)
        )
    }
}

fun DrawScope.drawChessPiece(
    piece: ChessPiece,
    style: PieceStyleOption,
    topLeft: Offset,
    squareSize: Float
) {
    val fill = if (piece.color == PieceColor.WHITE) style.whiteFill else style.blackFill
    val stroke = if (piece.color == PieceColor.WHITE) style.whiteStroke else style.blackStroke
    val strokeWidth = (squareSize * 0.045f).coerceAtLeast(1.5f)
    val detailColor = stroke.copy(alpha = 0.85f)

    // Subtle ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.22f),
        topLeft = Offset(topLeft.x + squareSize * 0.20f, topLeft.y + squareSize * 0.82f),
        size = Size(squareSize * 0.60f, squareSize * 0.10f)
    )

    when (style) {
        PieceStyleOption.NEON -> {
            drawCircle(
                color = fill.copy(alpha = 0.20f),
                radius = squareSize * 0.37f,
                center = Offset(topLeft.x + squareSize * 0.5f, topLeft.y + squareSize * 0.52f)
            )
        }
        PieceStyleOption.FROST_CRYSTAL -> {
            drawCircle(
                color = Color(0xFF97D2FF).copy(alpha = 0.16f),
                radius = squareSize * 0.35f,
                center = Offset(topLeft.x + squareSize * 0.5f, topLeft.y + squareSize * 0.50f)
            )
        }
        PieceStyleOption.ROYAL_GOLD,
        PieceStyleOption.EMERALD_JADE,
        PieceStyleOption.CRIMSON_RUBY -> {
            drawCircle(
                color = stroke.copy(alpha = 0.10f),
                radius = squareSize * 0.33f,
                center = Offset(topLeft.x + squareSize * 0.5f, topLeft.y + squareSize * 0.52f)
            )
        }
        else -> Unit
    }

    if (style == PieceStyleOption.MODERN) {
        drawModernPiece(piece.type, topLeft, squareSize, fill, stroke, strokeWidth)
        return
    }
    if (style == PieceStyleOption.CBURNETT_INK) {
        drawCburnettInkPiece(piece, topLeft, squareSize)
        return
    }
    if (style == PieceStyleOption.NEO_SATIN) {
        drawNeoSatinPiece(piece, topLeft, squareSize)
        return
    }

    fun px(x: Float) = topLeft.x + squareSize * x
    fun py(y: Float) = topLeft.y + squareSize * y

    when (piece.type) {
        PieceType.PAWN -> {
            val body = Path().apply {
                moveTo(px(0.28f), py(0.84f))
                lineTo(px(0.72f), py(0.84f))
                lineTo(px(0.67f), py(0.73f))
                lineTo(px(0.58f), py(0.66f))
                quadraticTo(px(0.57f), py(0.49f), px(0.55f), py(0.42f))
                lineTo(px(0.45f), py(0.42f))
                quadraticTo(px(0.43f), py(0.49f), px(0.42f), py(0.66f))
                lineTo(px(0.33f), py(0.73f))
                close()
            }
            drawPath(body, color = fill, style = Fill)
            drawPath(body, color = stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            // Collar
            drawRoundRect(
                color = fill,
                topLeft = Offset(px(0.36f), py(0.40f)),
                size = Size(squareSize * 0.28f, squareSize * 0.06f),
                cornerRadius = CornerRadius(squareSize * 0.03f)
            )
            drawRoundRect(
                color = stroke,
                topLeft = Offset(px(0.36f), py(0.40f)),
                size = Size(squareSize * 0.28f, squareSize * 0.06f),
                cornerRadius = CornerRadius(squareSize * 0.03f),
                style = Stroke(strokeWidth * 0.85f)
            )
            // Head
            drawCircle(color = fill, radius = squareSize * 0.145f, center = Offset(px(0.50f), py(0.28f)))
            drawCircle(
                color = stroke,
                radius = squareSize * 0.145f,
                center = Offset(px(0.50f), py(0.28f)),
                style = Stroke(strokeWidth)
            )
        }

        PieceType.ROOK -> {
            val path = Path().apply {
                moveTo(px(0.24f), py(0.84f))
                lineTo(px(0.76f), py(0.84f))
                lineTo(px(0.71f), py(0.74f))
                lineTo(px(0.65f), py(0.68f))
                lineTo(px(0.65f), py(0.36f))
                lineTo(px(0.72f), py(0.30f))
                lineTo(px(0.72f), py(0.18f))
                lineTo(px(0.62f), py(0.18f))
                lineTo(px(0.62f), py(0.25f))
                lineTo(px(0.55f), py(0.25f))
                lineTo(px(0.55f), py(0.18f))
                lineTo(px(0.45f), py(0.18f))
                lineTo(px(0.45f), py(0.25f))
                lineTo(px(0.38f), py(0.25f))
                lineTo(px(0.38f), py(0.18f))
                lineTo(px(0.28f), py(0.18f))
                lineTo(px(0.28f), py(0.30f))
                lineTo(px(0.35f), py(0.36f))
                lineTo(px(0.35f), py(0.68f))
                lineTo(px(0.29f), py(0.74f))
                close()
            }
            drawPath(path, color = fill, style = Fill)
            drawPath(path, color = stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            drawLine(detailColor, Offset(px(0.35f), py(0.36f)), Offset(px(0.65f), py(0.36f)), strokeWidth * 0.8f)
            drawLine(detailColor, Offset(px(0.33f), py(0.71f)), Offset(px(0.67f), py(0.71f)), strokeWidth * 0.8f)
        }

        PieceType.KNIGHT -> {
            val path = Path().apply {
                moveTo(px(0.25f), py(0.84f))
                lineTo(px(0.75f), py(0.84f))
                lineTo(px(0.71f), py(0.74f))
                lineTo(px(0.67f), py(0.68f))
                quadraticTo(px(0.72f), py(0.46f), px(0.63f), py(0.25f))
                lineTo(px(0.55f), py(0.16f))
                lineTo(px(0.49f), py(0.22f))
                lineTo(px(0.44f), py(0.15f))
                lineTo(px(0.41f), py(0.24f))
                quadraticTo(px(0.26f), py(0.34f), px(0.24f), py(0.47f))
                quadraticTo(px(0.26f), py(0.55f), px(0.36f), py(0.54f))
                lineTo(px(0.46f), py(0.47f))
                quadraticTo(px(0.40f), py(0.60f), px(0.33f), py(0.68f))
                lineTo(px(0.29f), py(0.74f))
                close()
            }
            drawPath(path, color = fill, style = Fill)
            drawPath(path, color = stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            // Eye & base line
            drawCircle(color = detailColor, radius = squareSize * 0.028f, center = Offset(px(0.38f), py(0.36f)))
            drawLine(detailColor, Offset(px(0.31f), py(0.74f)), Offset(px(0.69f), py(0.74f)), strokeWidth * 0.8f)
        }

        PieceType.BISHOP -> {
            val body = Path().apply {
                moveTo(px(0.26f), py(0.84f))
                lineTo(px(0.74f), py(0.84f))
                lineTo(px(0.69f), py(0.74f))
                lineTo(px(0.62f), py(0.67f))
                quadraticTo(px(0.68f), py(0.44f), px(0.50f), py(0.22f))
                quadraticTo(px(0.32f), py(0.44f), px(0.38f), py(0.67f))
                lineTo(px(0.31f), py(0.74f))
                close()
            }
            drawPath(body, color = fill, style = Fill)
            drawPath(body, color = stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            // Mitre finial
            drawCircle(color = fill, radius = squareSize * 0.055f, center = Offset(px(0.50f), py(0.17f)))
            drawCircle(color = stroke, radius = squareSize * 0.055f, center = Offset(px(0.50f), py(0.17f)), style = Stroke(strokeWidth * 0.85f))
            // Mitre slit
            drawLine(detailColor, Offset(px(0.43f), py(0.38f)), Offset(px(0.57f), py(0.50f)), strokeWidth * 0.9f, StrokeCap.Round)
            drawLine(detailColor, Offset(px(0.37f), py(0.67f)), Offset(px(0.63f), py(0.67f)), strokeWidth * 0.8f)
        }

        PieceType.QUEEN -> {
            val body = Path().apply {
                moveTo(px(0.24f), py(0.84f))
                lineTo(px(0.76f), py(0.84f))
                lineTo(px(0.71f), py(0.73f))
                lineTo(px(0.65f), py(0.66f))
                lineTo(px(0.79f), py(0.30f))
                lineTo(px(0.63f), py(0.46f))
                lineTo(px(0.59f), py(0.24f))
                lineTo(px(0.50f), py(0.43f))
                lineTo(px(0.41f), py(0.24f))
                lineTo(px(0.37f), py(0.46f))
                lineTo(px(0.21f), py(0.30f))
                lineTo(px(0.35f), py(0.66f))
                lineTo(px(0.29f), py(0.73f))
                close()
            }
            drawPath(body, color = fill, style = Fill)
            drawPath(body, color = stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            val tips = listOf(
                Offset(px(0.20f), py(0.28f)),
                Offset(px(0.40f), py(0.21f)),
                Offset(px(0.50f), py(0.17f)),
                Offset(px(0.60f), py(0.21f)),
                Offset(px(0.80f), py(0.28f))
            )
            // Center spike
            drawLine(stroke, Offset(px(0.50f), py(0.42f)), Offset(px(0.50f), py(0.19f)), strokeWidth * 0.9f)
            tips.forEach { pt ->
                drawCircle(color = fill, radius = squareSize * 0.038f, center = pt)
                drawCircle(color = stroke, radius = squareSize * 0.038f, center = pt, style = Stroke(strokeWidth * 0.75f))
            }
            drawLine(detailColor, Offset(px(0.33f), py(0.69f)), Offset(px(0.67f), py(0.69f)), strokeWidth * 0.8f)
        }

        PieceType.KING -> {
            // Cross on top
            drawLine(stroke, Offset(px(0.50f), py(0.10f)), Offset(px(0.50f), py(0.27f)), strokeWidth * 1.15f, StrokeCap.Round)
            drawLine(stroke, Offset(px(0.42f), py(0.17f)), Offset(px(0.58f), py(0.17f)), strokeWidth * 1.15f, StrokeCap.Round)
            val body = Path().apply {
                moveTo(px(0.24f), py(0.84f))
                lineTo(px(0.76f), py(0.84f))
                lineTo(px(0.71f), py(0.73f))
                lineTo(px(0.66f), py(0.65f))
                quadraticTo(px(0.80f), py(0.40f), px(0.64f), py(0.32f))
                quadraticTo(px(0.56f), py(0.31f), px(0.50f), py(0.38f))
                quadraticTo(px(0.44f), py(0.31f), px(0.36f), py(0.32f))
                quadraticTo(px(0.20f), py(0.40f), px(0.34f), py(0.65f))
                lineTo(px(0.29f), py(0.73f))
                close()
            }
            drawPath(body, color = fill, style = Fill)
            drawPath(body, color = stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            // Crown rib
            drawLine(detailColor, Offset(px(0.50f), py(0.38f)), Offset(px(0.50f), py(0.65f)), strokeWidth * 0.85f)
            drawLine(detailColor, Offset(px(0.33f), py(0.68f)), Offset(px(0.67f), py(0.68f)), strokeWidth * 0.85f)
        }
    }
}

private fun DrawScope.drawModernPiece(
    type: PieceType,
    topLeft: Offset,
    squareSize: Float,
    fill: Color,
    stroke: Color,
    strokeWidth: Float
) {
    fun px(x: Float) = topLeft.x + squareSize * x
    fun py(y: Float) = topLeft.y + squareSize * y

    when (type) {
        PieceType.PAWN -> {
            drawCircle(fill, squareSize * 0.16f, Offset(px(0.5f), py(0.34f)))
            drawCircle(stroke, squareSize * 0.16f, Offset(px(0.5f), py(0.34f)), style = Stroke(strokeWidth))
            val base = Path().apply {
                moveTo(px(0.32f), py(0.82f))
                lineTo(px(0.68f), py(0.82f))
                lineTo(px(0.58f), py(0.52f))
                lineTo(px(0.42f), py(0.52f))
                close()
            }
            drawPath(base, fill)
            drawPath(base, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
        }
        PieceType.ROOK -> {
            drawRoundRect(
                color = fill,
                topLeft = Offset(px(0.28f), py(0.24f)),
                size = Size(squareSize * 0.44f, squareSize * 0.58f),
                cornerRadius = CornerRadius(squareSize * 0.06f)
            )
            drawRoundRect(
                color = stroke,
                topLeft = Offset(px(0.28f), py(0.24f)),
                size = Size(squareSize * 0.44f, squareSize * 0.58f),
                cornerRadius = CornerRadius(squareSize * 0.06f),
                style = Stroke(strokeWidth)
            )
            drawLine(stroke, Offset(px(0.42f), py(0.24f)), Offset(px(0.42f), py(0.36f)), strokeWidth)
            drawLine(stroke, Offset(px(0.58f), py(0.24f)), Offset(px(0.58f), py(0.36f)), strokeWidth)
        }
        PieceType.KNIGHT -> {
            val path = Path().apply {
                moveTo(px(0.28f), py(0.82f))
                lineTo(px(0.72f), py(0.82f))
                lineTo(px(0.68f), py(0.24f))
                lineTo(px(0.48f), py(0.18f))
                lineTo(px(0.26f), py(0.42f))
                lineTo(px(0.44f), py(0.48f))
                close()
            }
            drawPath(path, fill)
            drawPath(path, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
        }
        PieceType.BISHOP -> {
            val diamond = Path().apply {
                moveTo(px(0.50f), py(0.18f))
                lineTo(px(0.70f), py(0.50f))
                lineTo(px(0.64f), py(0.82f))
                lineTo(px(0.36f), py(0.82f))
                lineTo(px(0.30f), py(0.50f))
                close()
            }
            drawPath(diamond, fill)
            drawPath(diamond, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
            drawLine(stroke, Offset(px(0.42f), py(0.44f)), Offset(px(0.58f), py(0.56f)), strokeWidth)
        }
        PieceType.QUEEN -> {
            val crown = Path().apply {
                moveTo(px(0.26f), py(0.82f))
                lineTo(px(0.74f), py(0.82f))
                lineTo(px(0.80f), py(0.32f))
                lineTo(px(0.62f), py(0.48f))
                lineTo(px(0.50f), py(0.22f))
                lineTo(px(0.38f), py(0.48f))
                lineTo(px(0.20f), py(0.32f))
                close()
            }
            drawPath(crown, fill)
            drawPath(crown, stroke, style = Stroke(strokeWidth, join = StrokeJoin.Round))
        }
        PieceType.KING -> {
            drawRoundRect(
                color = fill,
                topLeft = Offset(px(0.28f), py(0.36f)),
                size = Size(squareSize * 0.44f, squareSize * 0.46f),
                cornerRadius = CornerRadius(squareSize * 0.08f)
            )
            drawRoundRect(
                color = stroke,
                topLeft = Offset(px(0.28f), py(0.36f)),
                size = Size(squareSize * 0.44f, squareSize * 0.46f),
                cornerRadius = CornerRadius(squareSize * 0.08f),
                style = Stroke(strokeWidth)
            )
            drawLine(stroke, Offset(px(0.50f), py(0.14f)), Offset(px(0.50f), py(0.36f)), strokeWidth * 1.2f, StrokeCap.Round)
            drawLine(stroke, Offset(px(0.38f), py(0.23f)), Offset(px(0.62f), py(0.23f)), strokeWidth * 1.2f, StrokeCap.Round)
        }
    }
}
