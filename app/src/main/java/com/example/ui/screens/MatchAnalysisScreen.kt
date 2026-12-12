package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.LastPage
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.chess.BoardThemeOption
import com.example.chess.ChessBotEngine
import com.example.chess.ChessPosition
import com.example.chess.MoveQuality
import com.example.chess.PieceStyleOption
import com.example.data.UserProfile
import com.example.ui.MatchAnalysisUiState
import com.example.ui.components.ChessBoardView
import com.example.ui.theme.AmberInfo
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.WarmIvory

fun moveQualityColor(quality: MoveQuality): Color = when (quality) {
    MoveQuality.BRILLIANT -> Color(0xFF26C6DA)
    MoveQuality.GREAT -> EmeraldAccent
    MoveQuality.GOOD -> Color(0xFF7EC876)
    MoveQuality.INACCURACY -> AmberInfo
    MoveQuality.MISTAKE -> Color(0xFFE67E22)
    MoveQuality.BLUNDER -> CrimsonAlert
}

@Composable
fun MoveQualityChip(
    quality: MoveQuality,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val color = moveQualityColor(quality)
    Surface(
        color = color.copy(alpha = 0.18f),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
    ) {
        Text(
            text = if (compact) quality.symbol else "${quality.symbol} ${quality.labelPl}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun EngineEvalBar(
    whiteCp: Int,
    mateInMoves: Int?,
    modifier: Modifier = Modifier
) {
    val whiteFraction = remember(whiteCp) { ChessBotEngine.evalToWhiteFraction(whiteCp) }
    val evalText = remember(whiteCp, mateInMoves) { ChessBotEngine.formatEval(whiteCp, mateInMoves) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color(0xFF1F1D1A))
                .border(1.dp, ObsidianOutline, RoundedCornerShape(7.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(whiteFraction)
                    .background(WarmIvory)
            )
        }
        Surface(
            color = if (whiteCp >= 0) WarmIvory else ObsidianSurfaceHigh,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.border(1.dp, ObsidianOutline, RoundedCornerShape(8.dp))
        ) {
            Text(
                text = evalText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (whiteCp >= 0) ObsidianBg else WarmIvory,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchAnalysisScreen(
    state: MatchAnalysisUiState,
    myProfile: UserProfile?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val boardTheme = myProfile?.resolvedBoardTheme() ?: BoardThemeOption.WALNUT
    val pieceStyle = myProfile?.resolvedPieceStyle() ?: PieceStyleOption.CLASSIC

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
            when (state) {
                is MatchAnalysisUiState.Closed -> Unit
                is MatchAnalysisUiState.Loading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                    ) {
                        CircularProgressIndicator(color = BrassGold)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Analizowanie partii: ${state.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = BrassGold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Ocenianie jakości ruchów przez silnik taktyczny...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is MatchAnalysisUiState.Ready -> {
                    val steps = state.summary.steps
                    var currentPly by remember(state) { mutableIntStateOf(steps.size) }
                    var flipped by remember(state) { mutableStateOf(state.flipped) }

                    val currentStep = if (currentPly > 0) steps.getOrNull(currentPly - 1) else null
                    val currentPos = remember(state.initialFen, currentStep) {
                        ChessPosition.fromFen(currentStep?.fenAfter ?: state.initialFen)
                    }
                    val currentEvalCp = currentStep?.evalAfterWhiteCp ?: 0
                    val currentMate = currentStep?.mateInMovesAfter

                    Column(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top Bar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                IconButton(onClick = onBack, modifier = Modifier.testTag("analysis_back_button")) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                                }
                                Icon(Icons.Filled.Analytics, contentDescription = null, tint = BrassGold, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(
                                        text = "Analiza Partii",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = BrassGold
                                    )
                                    Text(
                                        text = "${state.summary.whiteName} vs ${state.summary.blackName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { flipped = !flipped }) {
                                Icon(Icons.Filled.SwapVert, contentDescription = "Obróć", tint = BrassGold)
                            }
                        }

                        EngineEvalBar(whiteCp = currentEvalCp, mateInMoves = currentMate)

                        ChessBoardView(
                            position = currentPos,
                            boardTheme = boardTheme,
                            pieceStyle = pieceStyle,
                            flipped = flipped,
                            interactiveColor = null,
                            enabled = false,
                            lastMoveUci = currentStep?.uci ?: "",
                            onMoveSelected = {},
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Selected Move Assessment Card
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
                        ) {
                            if (currentStep == null) {
                                Text(
                                    text = "Pozycja początkowa · Przewiń strzałkami, aby ocenić poszczególne ruchy.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            } else {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val sideLabel = if (currentStep.movedByWhite) "Białe" else "Czarne"
                                        Text(
                                            text = "${currentStep.moveNumber}. ${currentStep.san} ($sideLabel)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = BrassGold
                                        )
                                        MoveQualityChip(quality = currentStep.quality)
                                    }
                                    val bestText = if (currentStep.bestMoveSan != null && currentStep.bestMoveSan != currentStep.san) {
                                        "Najlepszy ruch w tej pozycji: ${currentStep.bestMoveSan}"
                                    } else {
                                        "To był najlepszy ruch w tej pozycji."
                                    }
                                    Text(
                                        text = bestText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Step Navigation Controls
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { currentPly = 0 },
                                enabled = currentPly > 0,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.FirstPage, contentDescription = "Początek")
                            }
                            OutlinedButton(
                                onClick = { if (currentPly > 0) currentPly-- },
                                enabled = currentPly > 0,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Poprzedni")
                            }
                            OutlinedButton(
                                onClick = { if (currentPly < steps.size) currentPly++ },
                                enabled = currentPly < steps.size,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Następny")
                            }
                            OutlinedButton(
                                onClick = { currentPly = steps.size },
                                enabled = currentPly < steps.size,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.LastPage, contentDescription = "Koniec")
                            }
                        }

                        // Move Ribbon
                        if (steps.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(steps) { idx, step ->
                                    val isCurrent = currentPly == idx + 1
                                    val qualityColor = moveQualityColor(step.quality)
                                    Surface(
                                        color = if (isCurrent) qualityColor.copy(alpha = 0.25f) else ObsidianSurface,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .border(
                                                1.dp,
                                                if (isCurrent) qualityColor else ObsidianOutline,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { currentPly = idx + 1 }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            val prefix = if (step.movedByWhite) "${step.moveNumber}." else "${step.moveNumber}..."
                                            Text(
                                                text = "$prefix ${step.san}",
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            Text(
                                                text = step.quality.symbol,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = qualityColor
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Summary Breakdown Card
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text("Podsumowanie jakości ruchów", style = MaterialTheme.typography.titleSmall, color = BrassGold)
                                PlayerQualitySummaryRow(label = "Białe (${state.summary.whiteName})", white = true, summary = state.summary)
                                PlayerQualitySummaryRow(label = "Czarne (${state.summary.blackName})", white = false, summary = state.summary)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MoveQuality.entries.forEach { q ->
                                        MoveQualityChip(quality = q)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerQualitySummaryRow(
    label: String,
    white: Boolean,
    summary: com.example.chess.GameAnalysisSummary
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MoveQuality.entries.forEach { q ->
                val count = summary.countFor(white, q)
                Text(
                    text = "${q.symbol} $count",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = moveQualityColor(q)
                )
            }
        }
    }
}
