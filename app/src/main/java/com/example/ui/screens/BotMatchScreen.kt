package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapVert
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
import com.example.chess.PieceColor
import com.example.chess.PieceStyleOption
import com.example.data.ChessRank
import com.example.data.UserProfile
import com.example.ui.BotMatchState
import com.example.ui.components.ChessBoardView
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh

@Composable
fun BotMatchScreen(
    botState: BotMatchState,
    myProfile: UserProfile?,
    onBack: () -> Unit,
    onMoveSelected: (ChessMove) -> Unit,
    onUndo: () -> Unit,
    onFlip: () -> Unit,
    onReset: () -> Unit,
    onResign: () -> Unit,
    onAnalyzeMatch: () -> Unit
) {
    BackHandler { onBack() }

    val boardTheme = myProfile?.resolvedBoardTheme() ?: BoardThemeOption.WALNUT
    val pieceStyle = myProfile?.resolvedPieceStyle() ?: PieceStyleOption.CLASSIC

    val position = botState.position
    val (capturedByWhite, capturedByBlack) = remember(position) { position.capturedPiecesByColor() }
    val materialAdv = remember(position) { position.materialAdvantage() }
    val playerIsWhite = botState.playerColor == PieceColor.WHITE
    val botColor = botState.playerColor.opposite()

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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("bot_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                        }
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = BrassGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Gra z Botem · ${botState.difficulty.levelLabel}",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrassGold
                            )
                            Text(
                                text = "Trening AI (bez zmian Elo w tabeli)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = onFlip, modifier = Modifier.testTag("bot_flip_button")) {
                            Icon(Icons.Filled.SwapVert, contentDescription = "Obróć szachownicę", tint = BrassGold)
                        }
                        IconButton(onClick = onReset, modifier = Modifier.testTag("bot_reset_button")) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Nowa partia", tint = BrassGold)
                        }
                    }
                }

                // Outcome Banner
                if (botState.isFinished && botState.outcomeTitle != null) {
                    val bannerBg = when (botState.playerWon) {
                        true -> EmeraldContainer
                        false -> CrimsonContainer
                        null -> ObsidianSurfaceHigh
                    }
                    Surface(
                        color = bannerBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BrassGold.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(botState.outcomeTitle, style = MaterialTheme.typography.titleMedium, color = BrassGold)
                                if (botState.outcomeSubtitle != null) {
                                    Text(botState.outcomeSubtitle, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Button(
                                onClick = onReset,
                                colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("bot_play_again_button")
                            ) {
                                Text("Rewanż", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Top Player Bar
                val topColor = if (botState.flipped) PieceColor.WHITE else PieceColor.BLACK
                val topIsBot = topColor == botColor
                PlayerMatchBar(
                    name = if (topIsBot) botState.difficulty.botName else (myProfile?.nickname ?: "Ty"),
                    elo = if (topIsBot) botState.difficulty.elo else (myProfile?.elo ?: 1000L),
                    rank = if (topIsBot) botState.difficulty.rank else (myProfile?.resolvedRank() ?: ChessRank.NONE),
                    isTurn = !botState.isFinished && position.turn == topColor,
                    timeMs = null,
                    captured = if (topColor == PieceColor.BLACK) capturedByBlack else capturedByWhite,
                    capturedColor = topColor.opposite(),
                    advantage = if (topColor == PieceColor.BLACK) -materialAdv else materialAdv,
                    pieceStyle = pieceStyle,
                    statusBadge = if (topIsBot && botState.isBotThinking) "MYŚLI..." else null
                )

                // Interactive Board
                ChessBoardView(
                    position = position,
                    boardTheme = boardTheme,
                    pieceStyle = pieceStyle,
                    flipped = botState.flipped,
                    interactiveColor = botState.playerColor,
                    enabled = !botState.isFinished,
                    allowPremove = true,
                    lastMoveUci = botState.lastMoveUci,
                    onMoveSelected = onMoveSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                )

                // Bottom Player Bar
                val bottomColor = if (botState.flipped) PieceColor.BLACK else PieceColor.WHITE
                val bottomIsBot = bottomColor == botColor
                PlayerMatchBar(
                    name = if (bottomIsBot) botState.difficulty.botName else (myProfile?.nickname ?: "Ty"),
                    elo = if (bottomIsBot) botState.difficulty.elo else (myProfile?.elo ?: 1000L),
                    rank = if (bottomIsBot) botState.difficulty.rank else (myProfile?.resolvedRank() ?: ChessRank.NONE),
                    isTurn = !botState.isFinished && position.turn == bottomColor,
                    timeMs = null,
                    captured = if (bottomColor == PieceColor.BLACK) capturedByBlack else capturedByWhite,
                    capturedColor = bottomColor.opposite(),
                    advantage = if (bottomColor == PieceColor.BLACK) -materialAdv else materialAdv,
                    pieceStyle = pieceStyle,
                    statusBadge = if (bottomIsBot && botState.isBotThinking) "MYŚLI..." else null
                )

                // Move history ribbon
                if (botState.moves.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val pairs = botState.moves.chunked(2)
                        itemsIndexed(pairs) { index, pair ->
                            Surface(
                                color = ObsidianSurface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.border(1.dp, ObsidianOutline, RoundedCornerShape(8.dp))
                            ) {
                                Text(
                                    text = "${index + 1}. ${pair.joinToString(" ")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Controls: Undo & Resign or Analyze
                if (!botState.isFinished) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onUndo,
                            enabled = botState.history.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bot_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cofnij ruch")
                        }
                        OutlinedButton(
                            onClick = onResign,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bot_resign_button")
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Poddaj się", color = CrimsonAlert)
                        }
                    }
                } else if (botState.moves.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onAnalyzeMatch,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bot_analyze_button")
                    ) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, tint = BrassGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Analizuj partię z Botem", color = BrassGold)
                    }
                }
            }
        }
    }
}
