package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chess.BoardThemeOption
import com.example.chess.ChessMove
import com.example.chess.ChessPosition
import com.example.chess.ChessPuzzles
import com.example.chess.PieceColor
import com.example.chess.PieceStyleOption
import com.example.data.UserProfile
import com.example.ui.PuzzleSessionState
import com.example.ui.components.ChessBoardView
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh

@Composable
fun PuzzleScreen(
    session: PuzzleSessionState,
    myProfile: UserProfile?,
    onBack: () -> Unit,
    onMoveSelected: (ChessMove) -> Unit,
    onRevealHint: () -> Unit,
    onResetPuzzle: () -> Unit,
    onNextPuzzle: () -> Unit
) {
    BackHandler { onBack() }

    val boardTheme = myProfile?.resolvedBoardTheme() ?: BoardThemeOption.WALNUT
    val pieceStyle = myProfile?.resolvedPieceStyle() ?: PieceStyleOption.CLASSIC
    val solverColor = remember(session.puzzle.id) {
        ChessPosition.fromFen(session.puzzle.fen).turn
    }
    val flipped = solverColor == PieceColor.BLACK

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = ObsidianBg
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("puzzle_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                        }
                        Icon(Icons.Filled.Extension, contentDescription = null, tint = BrassGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text("Zagadki Taktyczne", style = MaterialTheme.typography.titleMedium, color = BrassGold)
                            Text(
                                text = "Zadanie ${session.puzzleIndex + 1} / ${ChessPuzzles.all.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = ObsidianSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.border(1.dp, ObsidianOutline, RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = "Rozwiązane: ${myProfile?.puzzlesSolved ?: 0L}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BrassGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Puzzle Info Card
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(session.puzzle.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${session.puzzle.themePl} · Ruch: ${if (solverColor == PieceColor.WHITE) "Białe" else "Czarne"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(color = BrassGold.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "${session.puzzle.difficultyElo} Elo",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BrassGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Feedback / Hint Banner
                if (session.feedbackText != null || session.hintRevealed) {
                    val bg = when {
                        session.isSolved -> EmeraldContainer
                        session.isErrorFeedback -> CrimsonContainer
                        else -> ObsidianSurfaceHigh
                    }
                    val border = when {
                        session.isSolved -> EmeraldAccent
                        session.isErrorFeedback -> CrimsonAlert
                        else -> BrassGold
                    }
                    Surface(
                        color = bg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, border, RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            if (session.feedbackText != null) {
                                Text(
                                    text = session.feedbackText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = border
                                )
                            }
                            if (session.hintRevealed) {
                                Text(
                                    text = "Podpowiedź: ${session.puzzle.hintPl}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrassGold
                                )
                            }
                        }
                    }
                }

                // Chessboard
                ChessBoardView(
                    position = session.position,
                    boardTheme = boardTheme,
                    pieceStyle = pieceStyle,
                    flipped = flipped,
                    interactiveColor = solverColor,
                    enabled = !session.isSolved,
                    lastMoveUci = session.lastMoveUci,
                    onMoveSelected = onMoveSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                )

                // Controls
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onRevealHint,
                        enabled = !session.hintRevealed && !session.isSolved,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = BrassGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Podpowiedź")
                    }
                    OutlinedButton(
                        onClick = onResetPuzzle,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Od nowa")
                    }
                }

                Button(
                    onClick = onNextPuzzle,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (session.isSolved) BrassGold else ObsidianSurfaceHigh,
                        contentColor = if (session.isSolved) ObsidianBg else MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("next_puzzle_button")
                ) {
                    Text(
                        text = if (session.isSolved) "Następna zagadka" else "Pomiń zagadkę",
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null)
                }
            }
        }
    }
}
