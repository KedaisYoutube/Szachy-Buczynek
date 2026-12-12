package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chess.BoardThemeOption
import com.example.chess.ChessMove
import com.example.chess.ChessPiece
import com.example.chess.ChessPosition
import com.example.chess.PieceColor
import com.example.chess.PieceStyleOption
import com.example.chess.PieceType
import com.example.data.ChessMatch
import com.example.data.ChessRank
import com.example.data.MatchChatMessage
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.LocalBoardState
import com.example.ui.components.ChessBoardView
import com.example.ui.components.ChessPieceIcon
import com.example.ui.components.RankBadge
import com.example.ui.components.formatClockMs
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import kotlinx.coroutines.delay

@Composable
fun ActiveMatchScreen(
    matchState: UiState<ChessMatch?>,
    chatMessages: List<MatchChatMessage>,
    myProfile: UserProfile?,
    currentUserId: String,
    onBack: () -> Unit,
    onMoveSelected: (ChessMatch, ChessMove, Long, Long) -> Unit,
    onResign: (ChessMatch) -> Unit,
    onOfferDraw: (String) -> Unit,
    onAcceptDraw: (ChessMatch) -> Unit,
    onDeclineDraw: (String) -> Unit,
    onCancelWaiting: (String) -> Unit,
    onTimeout: (ChessMatch) -> Unit,
    onAnalyzeMatch: (ChessMatch) -> Unit,
    onRematch: (ChessMatch) -> Unit,
    onSendChat: (ChessMatch, String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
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
            when (matchState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BrassGold)
                }
                is UiState.Error -> Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(matchState.message, color = MaterialTheme.colorScheme.error)
                    Button(onClick = onBack) { Text("Wróć") }
                }
                is UiState.Success -> {
                    val match = matchState.data
                    if (match == null) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Nie znaleziono partii.")
                            Button(onClick = onBack) { Text("Wróć") }
                        }
                    } else {
                        OnlineMatchContent(
                            match = match,
                            chatMessages = chatMessages,
                            currentUserId = currentUserId,
                            boardTheme = boardTheme,
                            pieceStyle = pieceStyle,
                            context = context,
                            onBack = onBack,
                            onMoveSelected = onMoveSelected,
                            onResign = onResign,
                            onOfferDraw = onOfferDraw,
                            onAcceptDraw = onAcceptDraw,
                            onDeclineDraw = onDeclineDraw,
                            onCancelWaiting = onCancelWaiting,
                            onTimeout = onTimeout,
                            onAnalyzeMatch = onAnalyzeMatch,
                            onRematch = onRematch,
                            onSendChat = onSendChat
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineMatchContent(
    match: ChessMatch,
    chatMessages: List<MatchChatMessage>,
    currentUserId: String,
    boardTheme: BoardThemeOption,
    pieceStyle: PieceStyleOption,
    context: Context,
    onBack: () -> Unit,
    onMoveSelected: (ChessMatch, ChessMove, Long, Long) -> Unit,
    onResign: (ChessMatch) -> Unit,
    onOfferDraw: (String) -> Unit,
    onAcceptDraw: (ChessMatch) -> Unit,
    onDeclineDraw: (String) -> Unit,
    onCancelWaiting: (String) -> Unit,
    onTimeout: (ChessMatch) -> Unit,
    onAnalyzeMatch: (ChessMatch) -> Unit,
    onRematch: (ChessMatch) -> Unit,
    onSendChat: (ChessMatch, String) -> Unit
) {
    val iAmWhite = match.whiteId == currentUserId
    val iAmParticipant = currentUserId in match.participantUids
    var flipped by remember(match.id, iAmWhite) { mutableStateOf(!iAmWhite) }
    var showResignConfirm by remember { mutableStateOf(false) }
    var showChatDialog by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }

    val position = remember(match.fen) { ChessPosition.fromFen(match.fen) }
    val (capturedByWhite, capturedByBlack) = remember(position) { position.capturedPiecesByColor() }
    val materialAdv = remember(position) { position.materialAdvantage() }

    // Clock ticker
    var liveWhiteMs by remember(match.whiteTimeMs, match.turn, match.status) {
        mutableLongStateOf(match.whiteTimeMs)
    }
    var liveBlackMs by remember(match.blackTimeMs, match.turn, match.status) {
        mutableLongStateOf(match.blackTimeMs)
    }

    LaunchedEffect(match.status, match.turn, match.whiteTimeMs, match.blackTimeMs, match.lastMoveAt) {
        if (match.status == "ACTIVE" && match.timeControlMinutes > 0L && match.moves.isNotEmpty()) {
            val baseAnchorMs = match.lastMoveAt?.toDate()?.time ?: System.currentTimeMillis()
            while (true) {
                val elapsed = (System.currentTimeMillis() - baseAnchorMs).coerceAtLeast(0L)
                if (match.turn == "w") {
                    liveWhiteMs = (match.whiteTimeMs - elapsed).coerceAtLeast(0L)
                    liveBlackMs = match.blackTimeMs
                    if (liveWhiteMs == 0L) {
                        onTimeout(match)
                        break
                    }
                } else {
                    liveBlackMs = (match.blackTimeMs - elapsed).coerceAtLeast(0L)
                    liveWhiteMs = match.whiteTimeMs
                    if (liveBlackMs == 0L) {
                        onTimeout(match)
                        break
                    }
                }
                delay(500L)
            }
        }
    }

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("match_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                }
                Column {
                    Text(
                        text = if (match.tournamentId != null) "Partia Turniejowa" else "Partia Online",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrassGold
                    )
                    val timeLabel = when {
                        match.timeControlMinutes <= 0L -> "Bez limitu"
                        match.incrementSeconds > 0L -> "${match.timeControlMinutes}+${match.incrementSeconds}"
                        else -> "${match.timeControlMinutes} min"
                    }
                    Text(
                        text = "Kod: ${match.inviteCode} · $timeLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (iAmParticipant && match.status != "CANCELLED") {
                    IconButton(onClick = { showChatDialog = true }, modifier = Modifier.testTag("open_match_chat_button")) {
                        Icon(
                            Icons.Filled.ChatBubbleOutline,
                            contentDescription = "Czat partii",
                            tint = if (chatMessages.isNotEmpty()) EmeraldAccent else BrassGold
                        )
                    }
                }
                IconButton(onClick = { flipped = !flipped }, modifier = Modifier.testTag("flip_board_button")) {
                    Icon(Icons.Filled.SwapVert, contentDescription = "Obróć szachownicę", tint = BrassGold)
                }
            }
        }

        if (match.status == "WAITING") {
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BrassGold.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    Text(
                        text = "Oczekiwanie na znajomego...",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = match.inviteCode,
                        style = MaterialTheme.typography.displaySmall,
                        color = BrassGold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Kod partii", match.inviteCode))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kopiuj kod")
                        }
                        if (match.createdBy == currentUserId) {
                            OutlinedButton(onClick = { onCancelWaiting(match.id) }) {
                                Text("Anuluj stół")
                            }
                        }
                    }
                }
            }
        }

        // Draw offer banner
        if (match.status == "ACTIVE" && !match.drawOfferedBy.isNullOrBlank() && match.drawOfferedBy != currentUserId && iAmParticipant) {
            Surface(
                color = ObsidianSurfaceHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BrassGold, RoundedCornerShape(14.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("Przeciwnik proponuje remis", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onDeclineDraw(match.id) }) { Text("Odrzuć") }
                        Button(
                            onClick = { onAcceptDraw(match) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = ObsidianBg)
                        ) { Text("Akceptuj") }
                    }
                }
            }
        }

        // Finished Outcome Banner
        if (match.status == "FINISHED") {
            val outcomeTitle = when (match.result) {
                "WHITE_WIN" -> "Białe wygrywają!"
                "BLACK_WIN" -> "Czarne wygrywają!"
                else -> "Remis!"
            }
            val eloMsg = when (match.result) {
                "WHITE_WIN" -> if (iAmWhite) "+9 Elo dla Ciebie · -6 Elo dla rywala" else "-6 Elo dla Ciebie · +9 Elo dla rywala"
                "BLACK_WIN" -> if (!iAmWhite) "+9 Elo dla Ciebie · -6 Elo dla rywala" else "-6 Elo dla Ciebie · +9 Elo dla rywala"
                else -> "0 Elo (remis)"
            }
            val reasonLabel = when (match.resultReason) {
                "CHECKMATE" -> "Szach-mat"
                "RESIGN" -> "Poddanie partii"
                "DRAW_AGREED" -> "Remis za zgodą stron"
                "STALEMATE" -> "Pat"
                "TIMEOUT" -> "Koniec czasu"
                "INSUFFICIENT_MATERIAL" -> "Brak materiału"
                "FIFTY_MOVE" -> "Zasada 50 posunięć"
                else -> "Koniec partii"
            }
            val iWon = (match.result == "WHITE_WIN" && iAmWhite) || (match.result == "BLACK_WIN" && !iAmWhite)
            val bannerBg = when {
                match.result == "DRAW" -> ObsidianSurfaceHigh
                iWon -> EmeraldContainer
                else -> CrimsonContainer
            }
            Surface(
                color = bannerBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BrassGold.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Column {
                        Text("$outcomeTitle ($reasonLabel)", style = MaterialTheme.typography.titleMedium, color = BrassGold)
                        Text(eloMsg, style = MaterialTheme.typography.labelMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (match.moves.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { onAnalyzeMatch(match) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).testTag("online_match_analyze_button")
                            ) {
                                Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Analizuj")
                            }
                        }
                        if (iAmParticipant && match.tournamentId == null && match.whiteId.isNotBlank() && match.blackId.isNotBlank()) {
                            Button(
                                onClick = { onRematch(match) },
                                colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).testTag("online_match_rematch_button")
                            ) {
                                Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Rewanż", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Top Player Bar (opponent or whoever is on top)
        val topIsBlack = !flipped
        PlayerMatchBar(
            name = if (topIsBlack) match.blackName else match.whiteName,
            elo = if (topIsBlack) match.blackElo else match.whiteElo,
            rank = ChessRank.fromCode(if (topIsBlack) match.blackRank else match.whiteRank),
            isTurn = match.status == "ACTIVE" && ((topIsBlack && match.turn == "b") || (!topIsBlack && match.turn == "w")),
            timeMs = if (match.timeControlMinutes > 0) (if (topIsBlack) liveBlackMs else liveWhiteMs) else null,
            captured = if (topIsBlack) capturedByBlack else capturedByWhite,
            capturedColor = if (topIsBlack) PieceColor.WHITE else PieceColor.BLACK,
            advantage = if (topIsBlack) -materialAdv else materialAdv,
            pieceStyle = pieceStyle
        )

        // Interactive Chessboard (with premove enabled)
        ChessBoardView(
            position = position,
            boardTheme = boardTheme,
            pieceStyle = pieceStyle,
            flipped = flipped,
            interactiveColor = if (iAmParticipant) {
                if (iAmWhite) PieceColor.WHITE else PieceColor.BLACK
            } else null,
            enabled = match.status == "ACTIVE" && iAmParticipant,
            allowPremove = true,
            lastMoveUci = match.lastMove,
            onMoveSelected = { move ->
                onMoveSelected(match, move, liveWhiteMs, liveBlackMs)
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
        )

        // Bottom Player Bar
        val bottomIsBlack = flipped
        PlayerMatchBar(
            name = if (bottomIsBlack) match.blackName else match.whiteName,
            elo = if (bottomIsBlack) match.blackElo else match.whiteElo,
            rank = ChessRank.fromCode(if (bottomIsBlack) match.blackRank else match.whiteRank),
            isTurn = match.status == "ACTIVE" && ((bottomIsBlack && match.turn == "b") || (!bottomIsBlack && match.turn == "w")),
            timeMs = if (match.timeControlMinutes > 0) (if (bottomIsBlack) liveBlackMs else liveWhiteMs) else null,
            captured = if (bottomIsBlack) capturedByBlack else capturedByWhite,
            capturedColor = if (bottomIsBlack) PieceColor.WHITE else PieceColor.BLACK,
            advantage = if (bottomIsBlack) -materialAdv else materialAdv,
            pieceStyle = pieceStyle
        )

        // Move history ribbon
        if (match.moves.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val pairs = match.moves.chunked(2)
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

        // Action Controls
        if (match.status == "ACTIVE" && iAmParticipant) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { onOfferDraw(match.id) },
                    enabled = match.drawOfferedBy != currentUserId,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("offer_draw_button")
                ) {
                    Icon(Icons.Filled.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (match.drawOfferedBy == currentUserId) "Zaproponowano" else "Remis")
                }
                OutlinedButton(
                    onClick = { showResignConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("resign_button")
                ) {
                    Icon(Icons.Filled.Flag, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Poddaj się", color = CrimsonAlert)
                }
            }
        }
        // Latest chat preview / quick reactions bar
        if (iAmParticipant && match.status != "CANCELLED") {
            val latestMsg = chatMessages.lastOrNull()
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(12.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (latestMsg != null) "${latestMsg.senderName}: ${latestMsg.text}" else "Czat i reakcje (${chatMessages.size})",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (latestMsg != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showChatDialog = true }) {
                        Text("Otwórz czat", color = BrassGold, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    if (showChatDialog) {
        val quickPhrases = listOf("Powodzenia!", "Ładny ruch!", "Uff!", "Dzięki za grę!", "Rewanż?")
        AlertDialog(
            onDismissRequest = { showChatDialog = false },
            title = { Text("Czat partii", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(quickPhrases) { _, phrase ->
                            Surface(
                                color = ObsidianSurfaceHigh,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .border(1.dp, BrassGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .testTag("quick_chat_$phrase")
                            ) {
                                TextButton(onClick = { onSendChat(match, phrase) }) {
                                    Text(phrase, color = BrassGold, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    if (chatMessages.isEmpty()) {
                        Text(
                            "Brak wiadomości. Wyślij szybką reakcję lub napisz poniżej!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            chatMessages.takeLast(8).forEach { msg ->
                                val isMine = msg.senderId == currentUserId
                                Surface(
                                    color = if (isMine) BrassGold.copy(alpha = 0.16f) else ObsidianSurfaceHigh,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                        Text(
                                            text = msg.senderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrassGold
                                        )
                                        Text(msg.text, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = chatDraft,
                            onValueChange = { chatDraft = it.take(80) },
                            placeholder = { Text("Napisz...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("match_chat_input")
                        )
                        IconButton(
                            onClick = {
                                val text = chatDraft.trim()
                                if (text.isNotEmpty()) {
                                    onSendChat(match, text)
                                    chatDraft = ""
                                }
                            },
                            modifier = Modifier.testTag("send_match_chat_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Wyślij", tint = BrassGold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChatDialog = false }) { Text("Zamknij") }
            }
        )
    }

    if (showResignConfirm) {
        AlertDialog(
            onDismissRequest = { showResignConfirm = false },
            title = { Text("Poddać partię?") },
            text = { Text("Przegrana oznacza -6 Elo, a przeciwnik otrzyma +9 Elo.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResignConfirm = false
                        onResign(match)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert)
                ) { Text("Poddaj się") }
            },
            dismissButton = {
                TextButton(onClick = { showResignConfirm = false }) { Text("Graj dalej") }
            }
        )
    }
}

@Composable
internal fun PlayerMatchBar(
    name: String,
    elo: Long,
    rank: ChessRank,
    isTurn: Boolean,
    timeMs: Long?,
    captured: List<PieceType>,
    capturedColor: PieceColor,
    advantage: Int,
    pieceStyle: PieceStyleOption,
    statusBadge: String? = null
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isTurn) BrassGold else ObsidianOutline,
                RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    RankBadge(rank = rank)
                    Text(
                        text = "$elo",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrassGold
                    )
                }
                if (captured.isNotEmpty() || advantage > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        captured.take(8).forEach { type ->
                            ChessPieceIcon(
                                piece = ChessPiece(capturedColor, type),
                                style = pieceStyle,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (advantage > 0) {
                            Text(
                                text = "+$advantage",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldAccent
                            )
                        }
                    }
                }
            }

            if (statusBadge != null) {
                Surface(color = BrassGold, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ObsidianBg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            } else if (timeMs != null) {
                Surface(
                    color = if (isTurn) BrassGold else ObsidianSurfaceHigh,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = formatClockMs(timeMs),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isTurn) ObsidianBg else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            } else if (isTurn) {
                Surface(color = BrassGold, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "RUCH",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ObsidianBg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LocalPassPlayScreen(
    localBoard: LocalBoardState,
    myProfile: UserProfile?,
    onBack: () -> Unit,
    onMoveSelected: (ChessMove) -> Unit,
    onUndo: () -> Unit,
    onToggleLiveAnalysis: () -> Unit,
    onOpenFullAnalysis: () -> Unit,
    onFlip: () -> Unit,
    onReset: () -> Unit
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
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                        }
                        Column {
                            Text("Szachownica IRL", style = MaterialTheme.typography.titleMedium, color = BrassGold)
                            Text(
                                text = if (localBoard.position.turn == PieceColor.WHITE) "Ruch Białych" else "Ruch Czarnych",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleLiveAnalysis, modifier = Modifier.testTag("irl_live_analysis_toggle")) {
                            Icon(
                                imageVector = Icons.Filled.Psychology,
                                contentDescription = "Analiza na żywo",
                                tint = if (localBoard.liveAnalysisEnabled) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onFlip) {
                            Icon(Icons.Filled.SwapVert, contentDescription = "Obróć", tint = BrassGold)
                        }
                        IconButton(onClick = onReset) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Resetuj", tint = BrassGold)
                        }
                    }
                }

                if (localBoard.liveAnalysisEnabled) {
                    EngineEvalBar(
                        whiteCp = localBoard.liveEvalWhiteCp,
                        mateInMoves = localBoard.liveMateInMoves
                    )
                }

                val lastAnalysis = localBoard.lastMoveAnalysis
                if (localBoard.liveAnalysisEnabled && (lastAnalysis != null || localBoard.suggestedBestSan != null || localBoard.isAnalyzing)) {
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianOutline, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            if (localBoard.isAnalyzing) {
                                Text("Analizowanie ruchu...", style = MaterialTheme.typography.bodySmall, color = BrassGold)
                            } else if (lastAnalysis != null) {
                                val sideText = if (lastAnalysis.movedByWhite) "Białe" else "Czarne"
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${lastAnalysis.moveNumber}. ${lastAnalysis.san} ($sideText)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    val hint = buildString {
                                        if (lastAnalysis.bestMoveSan != null && lastAnalysis.bestMoveSan != lastAnalysis.san) {
                                            append("Lepiej: ${lastAnalysis.bestMoveSan}")
                                        } else {
                                            append("Najlepszy ruch")
                                        }
                                        if (localBoard.suggestedBestSan != null) {
                                            append(" · Podpowiedź teraz: ${localBoard.suggestedBestSan}")
                                        }
                                    }
                                    Text(
                                        text = hint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                MoveQualityChip(quality = lastAnalysis.quality)
                            } else if (localBoard.suggestedBestSan != null) {
                                Text(
                                    text = "Sugerowany ruch teraz: ${localBoard.suggestedBestSan}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrassGold
                                )
                            }
                        }
                    }
                }

                if (localBoard.statusText != null) {
                    Surface(
                        color = ObsidianSurfaceHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BrassGold, RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = localBoard.statusText,
                            style = MaterialTheme.typography.titleSmall,
                            color = BrassGold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                ChessBoardView(
                    position = localBoard.position,
                    boardTheme = boardTheme,
                    pieceStyle = pieceStyle,
                    flipped = localBoard.flipped,
                    interactiveColor = null,
                    enabled = true,
                    lastMoveUci = localBoard.lastMoveUci,
                    onMoveSelected = onMoveSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                )

                if (localBoard.moves.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val pairs = localBoard.moves.chunked(2)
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

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onUndo,
                        enabled = localBoard.history.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cofnij")
                    }
                    Button(
                        onClick = onOpenFullAnalysis,
                        enabled = localBoard.moves.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("irl_full_analysis_button")
                    ) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pełna analiza", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
