package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chess.BoardThemeOption
import com.example.chess.ChessMove
import com.example.chess.ChessPiece
import com.example.chess.ChessPosition
import com.example.chess.PieceColor
import com.example.chess.PieceStyleOption
import com.example.chess.PieceType
import com.example.chess.Square
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianOutline

@Composable
fun ChessBoardView(
    position: ChessPosition,
    boardTheme: BoardThemeOption,
    pieceStyle: PieceStyleOption,
    flipped: Boolean,
    interactiveColor: PieceColor?, // null means both sides playable (IRL pass-and-play) or read-only when enabled == false
    enabled: Boolean,
    lastMoveUci: String,
    onMoveSelected: (ChessMove) -> Unit,
    modifier: Modifier = Modifier,
    allowPremove: Boolean = false
) {
    var selectedSquare by remember(position.toFen()) { mutableStateOf<Square?>(null) }
    var pendingPromotionMoves by remember(position.toFen()) { mutableStateOf<List<ChessMove>?>(null) }
    var premoveSelectedSquare by remember(interactiveColor, enabled) { mutableStateOf<Square?>(null) }
    var queuedPremove by remember(interactiveColor, enabled) { mutableStateOf<Pair<Square, Square>?>(null) }

    // Execute queued premove automatically when turn arrives
    androidx.compose.runtime.LaunchedEffect(position.toFen(), enabled, allowPremove, interactiveColor) {
        if (!enabled || !allowPremove || interactiveColor == null) return@LaunchedEffect
        if (position.turn == interactiveColor) {
            val pending = queuedPremove ?: return@LaunchedEffect
            queuedPremove = null
            premoveSelectedSquare = null
            val matching = position.legalMovesFrom(pending.first).filter { it.to == pending.second }
            val chosen = matching.firstOrNull { it.promotion == null || it.promotion == PieceType.QUEEN }
                ?: matching.firstOrNull()
            if (chosen != null) {
                onMoveSelected(chosen)
            }
        }
    }

    val legalMovesForSelected = remember(selectedSquare, position) {
        val sq = selectedSquare ?: return@remember emptyList()
        position.legalMovesFrom(sq)
    }
    val legalTargets = remember(legalMovesForSelected) {
        legalMovesForSelected.map { it.to }.toSet()
    }
    val premoveTargets = remember(premoveSelectedSquare, position, interactiveColor, allowPremove) {
        val sq = premoveSelectedSquare
        if (!allowPremove || interactiveColor == null || sq == null || position.turn == interactiveColor) {
            emptySet()
        } else {
            position.premoveDestinationsFrom(sq, interactiveColor)
        }
    }
    val lastFrom = remember(lastMoveUci) {
        if (lastMoveUci.length >= 4) Square.fromAlgebraic(lastMoveUci.substring(0, 2)) else null
    }
    val lastTo = remember(lastMoveUci) {
        if (lastMoveUci.length >= 4) Square.fromAlgebraic(lastMoveUci.substring(2, 4)) else null
    }
    val checkedKingSquare = remember(position) {
        if (position.isKingInCheck(position.turn)) {
            var found: Square? = null
            for (r in 0..7) {
                for (c in 0..7) {
                    val p = position.board[r][c]
                    if (p?.color == position.turn && p.type == PieceType.KING) {
                        found = Square(r, c)
                    }
                }
            }
            found
        } else null
    }

    val textMeasurer: TextMeasurer = rememberTextMeasurer()

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .border(2.dp, ObsidianOutline, RoundedCornerShape(12.dp))
            .testTag("chess_board")
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(position, flipped, enabled, interactiveColor, selectedSquare, premoveSelectedSquare, queuedPremove, allowPremove) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val sqSize = minOf(size.width, size.height) / 8f
                        if (sqSize <= 0f) return@detectTapGestures
                        val displayCol = (offset.x / sqSize).toInt().coerceIn(0, 7)
                        val displayRow = (offset.y / sqSize).toInt().coerceIn(0, 7)
                        val boardRow = if (flipped) 7 - displayRow else displayRow
                        val boardCol = if (flipped) 7 - displayCol else displayCol
                        val tapped = Square(boardRow, boardCol)

                        val canPlayTurn = interactiveColor == null || interactiveColor == position.turn
                        if (!canPlayTurn) {
                            if (!allowPremove) return@detectTapGestures
                            val currentPremSel = premoveSelectedSquare
                            if (currentPremSel != null && tapped in premoveTargets) {
                                queuedPremove = currentPremSel to tapped
                                premoveSelectedSquare = null
                                return@detectTapGestures
                            }
                            val tappedPiece = position.pieceAt(tapped)
                            if (tappedPiece != null && tappedPiece.color == interactiveColor) {
                                premoveSelectedSquare = if (currentPremSel == tapped) null else tapped
                                queuedPremove = null
                            } else {
                                premoveSelectedSquare = null
                                queuedPremove = null
                            }
                            return@detectTapGestures
                        }

                        val currentSelected = selectedSquare
                        if (currentSelected != null) {
                            val matchingMoves = legalMovesForSelected.filter { it.to == tapped }
                            if (matchingMoves.isNotEmpty()) {
                                if (matchingMoves.size > 1 && matchingMoves.any { it.promotion != null }) {
                                    pendingPromotionMoves = matchingMoves
                                } else {
                                    selectedSquare = null
                                    onMoveSelected(matchingMoves.first())
                                }
                                return@detectTapGestures
                            }
                        }

                        val tappedPiece = position.pieceAt(tapped)
                        if (tappedPiece != null && tappedPiece.color == position.turn) {
                            selectedSquare = if (selectedSquare == tapped) null else tapped
                        } else {
                            selectedSquare = null
                        }
                    }
                }
        ) {
            val boardDim = minOf(size.width, size.height)
            val sqSize = boardDim / 8f
            val premoveColor = Color(0xFF9E56F2)

            for (displayRow in 0..7) {
                for (displayCol in 0..7) {
                    val boardRow = if (flipped) 7 - displayRow else displayRow
                    val boardCol = if (flipped) 7 - displayCol else displayCol
                    val sq = Square(boardRow, boardCol)
                    val isLight = (boardRow + boardCol) % 2 == 0
                    val topLeft = Offset(displayCol * sqSize, displayRow * sqSize)

                    // Base square
                    val baseColor = if (isLight) boardTheme.lightSquare else boardTheme.darkSquare
                    drawRect(
                        color = baseColor,
                        topLeft = topLeft,
                        size = Size(sqSize, sqSize)
                    )

                    // Last move highlight
                    if (sq == lastFrom || sq == lastTo) {
                        drawRect(
                            color = boardTheme.accentHighlight.copy(alpha = 0.36f),
                            topLeft = topLeft,
                            size = Size(sqSize, sqSize)
                        )
                    }

                    // Queued premove highlight
                    val qPrem = queuedPremove
                    if (qPrem != null && (sq == qPrem.first || sq == qPrem.second)) {
                        drawRect(
                            color = premoveColor.copy(alpha = 0.45f),
                            topLeft = topLeft,
                            size = Size(sqSize, sqSize)
                        )
                    }

                    // Selected square highlight
                    if (sq == selectedSquare) {
                        drawRect(
                            color = boardTheme.accentHighlight.copy(alpha = 0.55f),
                            topLeft = topLeft,
                            size = Size(sqSize, sqSize)
                        )
                    } else if (sq == premoveSelectedSquare) {
                        drawRect(
                            color = premoveColor.copy(alpha = 0.52f),
                            topLeft = topLeft,
                            size = Size(sqSize, sqSize)
                        )
                    }

                    // King in check radial alert
                    if (sq == checkedKingSquare) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(CrimsonAlert.copy(alpha = 0.85f), Color.Transparent),
                                center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f),
                                radius = sqSize * 0.65f
                            ),
                            topLeft = topLeft,
                            size = Size(sqSize, sqSize)
                        )
                    }

                    // Draw piece
                    val piece = position.board[boardRow][boardCol]
                    if (piece != null) {
                        drawChessPiece(
                            piece = piece,
                            style = pieceStyle,
                            topLeft = topLeft,
                            squareSize = sqSize
                        )
                    }

                    // Legal target indicator or premove target indicator
                    if (sq in legalTargets) {
                        val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                        if (piece != null) {
                            drawCircle(
                                color = boardTheme.accentHighlight.copy(alpha = 0.85f),
                                radius = sqSize * 0.43f,
                                center = center,
                                style = Stroke(width = sqSize * 0.08f)
                            )
                        } else {
                            drawCircle(
                                color = boardTheme.accentHighlight.copy(alpha = 0.78f),
                                radius = sqSize * 0.16f,
                                center = center
                            )
                        }
                    } else if (sq in premoveTargets) {
                        val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
                        drawCircle(
                            color = premoveColor.copy(alpha = 0.72f),
                            radius = sqSize * 0.15f,
                            center = center
                        )
                    }

                    // Coordinates on left edge & bottom edge
                    val coordColor = if (isLight) boardTheme.darkSquare else boardTheme.lightSquare
                    if (displayCol == 0) {
                        val rankLabel = (8 - boardRow).toString()
                        drawText(
                            textMeasurer = textMeasurer,
                            text = rankLabel,
                            topLeft = Offset(topLeft.x + sqSize * 0.06f, topLeft.y + sqSize * 0.04f),
                            style = TextStyle(
                                color = coordColor.copy(alpha = 0.85f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFamily
                            )
                        )
                    }
                    if (displayRow == 7) {
                        val fileLabel = ('a' + boardCol).toString()
                        drawText(
                            textMeasurer = textMeasurer,
                            text = fileLabel,
                            topLeft = Offset(topLeft.x + sqSize * 0.78f, topLeft.y + sqSize * 0.70f),
                            style = TextStyle(
                                color = coordColor.copy(alpha = 0.85f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFamily
                            )
                        )
                    }
                }
            }
        }
    }

    val promoChoices = pendingPromotionMoves
    if (promoChoices != null) {
        AlertDialog(
            onDismissRequest = { pendingPromotionMoves = null },
            title = { Text("Wybierz figurę do promocji", style = MaterialTheme.typography.titleMedium) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    promoChoices.forEach { move ->
                        val type = move.promotion ?: PieceType.QUEEN
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(60.dp)
                                .clickable {
                                    pendingPromotionMoves = null
                                    selectedSquare = null
                                    onMoveSelected(move)
                                }
                                .testTag("promote_${type.fenLetter}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                                ChessPieceIcon(
                                    piece = ChessPiece(position.turn, type),
                                    style = pieceStyle,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingPromotionMoves = null }) {
                    Text("Anuluj")
                }
            }
        )
    }
}

@Composable
fun MiniBoardPreview(
    boardTheme: BoardThemeOption,
    pieceStyle: PieceStyleOption,
    modifier: Modifier = Modifier
) {
    val previewGrid = remember {
        listOf(
            listOf(
                ChessPiece(PieceColor.BLACK, PieceType.ROOK),
                ChessPiece(PieceColor.BLACK, PieceType.KNIGHT),
                ChessPiece(PieceColor.BLACK, PieceType.BISHOP),
                ChessPiece(PieceColor.BLACK, PieceType.QUEEN)
            ),
            listOf(
                ChessPiece(PieceColor.BLACK, PieceType.PAWN),
                null,
                ChessPiece(PieceColor.BLACK, PieceType.PAWN),
                null
            ),
            listOf(
                null,
                ChessPiece(PieceColor.WHITE, PieceType.PAWN),
                null,
                ChessPiece(PieceColor.WHITE, PieceType.PAWN)
            ),
            listOf(
                ChessPiece(PieceColor.WHITE, PieceType.ROOK),
                ChessPiece(PieceColor.WHITE, PieceType.KNIGHT),
                ChessPiece(PieceColor.WHITE, PieceType.BISHOP),
                ChessPiece(PieceColor.WHITE, PieceType.KING)
            )
        )
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .border(1.5.dp, ObsidianOutline, RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sqSize = minOf(size.width, size.height) / 4f
            for (r in 0..3) {
                for (c in 0..3) {
                    val isLight = (r + c) % 2 == 0
                    val topLeft = Offset(c * sqSize, r * sqSize)
                    drawRect(
                        color = if (isLight) boardTheme.lightSquare else boardTheme.darkSquare,
                        topLeft = topLeft,
                        size = Size(sqSize, sqSize)
                    )
                    val piece = previewGrid[r][c]
                    if (piece != null) {
                        drawChessPiece(
                            piece = piece,
                            style = pieceStyle,
                            topLeft = topLeft,
                            squareSize = sqSize
                        )
                    }
                }
            }
        }
    }
}
