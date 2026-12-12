package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.chess.BotDifficulty
import com.example.data.ChessMatch
import com.example.data.ChessRank
import com.example.data.TimeCategory
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.RankBadge
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import kotlin.math.abs

@Composable
fun LobbyPlayScreen(
    myProfileState: UiState<UserProfile?>,
    openMatchesState: UiState<List<ChessMatch>>,
    myMatchesState: UiState<List<ChessMatch>>,
    currentUserId: String,
    isAdmin: Boolean,
    selectedTimeCategory: TimeCategory,
    onSelectTimeCategory: (TimeCategory) -> Unit,
    onCreateMatch: (playAsWhite: Boolean, timeMinutes: Long, incrementSeconds: Long, timeCategory: TimeCategory) -> Unit,
    onQuickMatchByElo: (TimeCategory) -> Unit,
    onJoinByCode: (String) -> Unit,
    onJoinOpenMatch: (ChessMatch) -> Unit,
    onDeclineChallenge: (String) -> Unit,
    onOpenMatch: (String) -> Unit,
    onOpenLocalBoard: () -> Unit,
    onOpenPuzzles: () -> Unit,
    onStartBotMatch: (BotDifficulty, Boolean) -> Unit,
    onOpenDevConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showBotDialog by remember { mutableStateOf(false) }

    val profile = (myProfileState as? UiState.Success)?.data
    val incomingChallenges = remember(openMatchesState, currentUserId) {
        (openMatchesState as? UiState.Success)?.data?.filter {
            it.challengedUid == currentUserId && currentUserId !in it.participantUids
        } ?: emptyList()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Compact Hero Player Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, ObsidianOutline, RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_club_hero_1797066850661),
                        contentDescription = "Baner klubu szachowego",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ObsidianBg.copy(alpha = 0.94f),
                                        ObsidianBg.copy(alpha = 0.65f),
                                        ObsidianBg.copy(alpha = 0.35f)
                                    )
                                )
                            )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("SZACHY FSB", style = MaterialTheme.typography.titleLarge, color = BrassGold)
                                if (isAdmin) {
                                    Surface(
                                        color = BrassGold.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .border(1.dp, BrassGold, RoundedCornerShape(8.dp))
                                            .clickable { onOpenDevConsole() }
                                            .testTag("lobby_dev_console_chip")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        ) {
                                            Icon(Icons.Filled.Build, contentDescription = "Konsola", tint = BrassGold, modifier = Modifier.size(12.dp))
                                            Text("Konsola", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = BrassGold)
                                        }
                                    }
                                }
                            }
                            if (profile != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = profile.nickname,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    RankBadge(rank = profile.resolvedRank(), isManual = profile.isRankManual, showWhenNone = true)
                                }
                                Text(
                                    text = "${profile.elo} Elo · ${profile.wins}W ${profile.draws}R ${profile.losses}P",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrassGold
                                )
                                Text(
                                    text = "Bullet ${profile.bulletElo} · Blitz ${profile.blitzElo} · Rapid ${profile.rapidElo}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text("Ładowanie profilu...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (profile != null) {
                            PlayerAvatar(
                                avatarKey = profile.avatarKey,
                                avatarBase64 = profile.avatarBase64,
                                size = 56.dp
                            )
                        }
                    }
                }
            }

            // Time Control Selector (Bullet 1m, Blitz 3m, Rapid 10m) & Primary Online Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TimeCategory.entries.forEach { cat ->
                            val selected = selectedTimeCategory == cat
                            val catElo = profile?.eloFor(cat) ?: 1000L
                            Surface(
                                color = if (selected) BrassGold else ObsidianSurface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        1.dp,
                                        if (selected) BrassGold else ObsidianOutline,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onSelectTimeCategory(cat) }
                                    .testTag("time_mode_${cat.code.lowercase()}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = cat.labelPl,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) ObsidianBg else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${cat.shortSpec} · $catElo",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ObsidianBg.copy(alpha = 0.85f) else BrassGold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { onQuickMatchByElo(selectedTimeCategory) },
                        colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("quick_match_elo_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Szybka gra: ${selectedTimeCategory.labelPl} (${selectedTimeCategory.shortSpec})",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCreateDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("create_online_match_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = BrassGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Nowa partia", color = MaterialTheme.colorScheme.onBackground)
                        }

                        OutlinedButton(
                            onClick = { showJoinDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("join_by_code_button")
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = BrassGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kod partii", color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            }

            // Direct 1v1 Incoming Challenges
            if (incomingChallenges.isNotEmpty()) {
                item {
                    Text(
                        text = "Wyzwania dla Ciebie",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldAccent
                    )
                }
                items(incomingChallenges, key = { "challenge_${it.id}" }) { challenge ->
                    DirectChallengeCard(
                        match = challenge,
                        onAccept = { onJoinOpenMatch(challenge) },
                        onDecline = { onDeclineChallenge(challenge.id) }
                    )
                }
            }

            // Compact 3-Tile Training & Local Strip
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompactModeTile(
                        title = "Bot AI",
                        subtitle = "4 poziomy",
                        icon = Icons.Filled.SmartToy,
                        highlighted = true,
                        onClick = { showBotDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_bot_match_card")
                    )
                    CompactModeTile(
                        title = "Szachy IRL",
                        subtitle = "1 ekran",
                        icon = Icons.Filled.Group,
                        highlighted = false,
                        onClick = onOpenLocalBoard,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_local_board_card")
                    )
                    CompactModeTile(
                        title = "Zagadki",
                        subtitle = "${profile?.puzzlesSolved ?: 0L} rozw.",
                        icon = Icons.Filled.Extension,
                        highlighted = false,
                        onClick = onOpenPuzzles,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_puzzles_card")
                    )
                }
            }

            // Active / Waiting Matches
            item {
                Text(
                    text = "Aktywne partie",
                    style = MaterialTheme.typography.titleMedium,
                    color = BrassGold
                )
            }

            when (myMatchesState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BrassGold)
                    }
                }
                is UiState.Error -> item {
                    Text(myMatchesState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                is UiState.Success -> {
                    val activeOrWaiting = myMatchesState.data.filter { it.status == "ACTIVE" || it.status == "WAITING" }
                    val displayList = if (activeOrWaiting.isNotEmpty()) {
                        activeOrWaiting
                    } else {
                        myMatchesState.data.filter { it.status == "FINISHED" }.take(2)
                    }
                    if (displayList.isEmpty()) {
                        item {
                            EmptySectionCard("Brak aktywnych partii. Utwórz stół lub wyzwij znajomego w Tabeli!")
                        }
                    } else {
                        items(displayList, key = { it.id }) { match ->
                            MatchCard(
                                match = match,
                                currentUserId = currentUserId,
                                onClick = { onOpenMatch(match.id) }
                            )
                        }
                    }
                }
            }

            // Open Lobby Tables
            item {
                Text(
                    text = "Otwarte stoły",
                    style = MaterialTheme.typography.titleMedium,
                    color = BrassGold
                )
            }

            when (openMatchesState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BrassGold)
                    }
                }
                is UiState.Error -> item {
                    Text(openMatchesState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                is UiState.Success -> {
                    val myModeElo = profile?.eloFor(selectedTimeCategory) ?: 1000L
                    val othersOpen = openMatchesState.data
                        .filter { currentUserId !in it.participantUids && it.challengedUid.isNullOrBlank() }
                        .sortedWith(
                            compareBy<ChessMatch> { if (it.resolvedTimeCategory() == selectedTimeCategory) 0 else 1 }
                                .thenBy { match ->
                                    val hostElo = if (match.whiteId.isNotBlank()) match.whiteElo else match.blackElo
                                    val refElo = profile?.eloFor(match.resolvedTimeCategory()) ?: myModeElo
                                    abs(hostElo - refElo)
                                }
                        )
                    if (othersOpen.isEmpty()) {
                        item {
                            EmptySectionCard("Brak otwartych stołów w poczekalni.")
                        }
                    } else {
                        items(othersOpen, key = { "open_${it.id}" }) { match ->
                            val refElo = profile?.eloFor(match.resolvedTimeCategory()) ?: myModeElo
                            OpenMatchCard(
                                match = match,
                                myElo = refElo,
                                onJoin = { onJoinOpenMatch(match) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateMatchDialog(
            initialCategory = selectedTimeCategory,
            onDismiss = { showCreateDialog = false },
            onConfirm = { playAsWhite, minutes, inc, cat ->
                showCreateDialog = false
                onCreateMatch(playAsWhite, minutes, inc, cat)
            }
        )
    }

    if (showJoinDialog) {
        JoinByCodeDialog(
            title = "Dołącz do partii kodem",
            placeholder = "Np. SZ4K92",
            onDismiss = { showJoinDialog = false },
            onConfirm = { code ->
                showJoinDialog = false
                onJoinByCode(code)
            }
        )
    }

    if (showBotDialog) {
        StartBotMatchDialog(
            onDismiss = { showBotDialog = false },
            onConfirm = { difficulty, playAsWhite ->
                showBotDialog = false
                onStartBotMatch(difficulty, playAsWhite)
            }
        )
    }
}

@Composable
private fun CompactModeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (highlighted) ObsidianSurfaceHigh else ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(
                1.dp,
                if (highlighted) BrassGold.copy(alpha = 0.55f) else ObsidianOutline,
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Icon(icon, contentDescription = title, tint = BrassGold, modifier = Modifier.size(22.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlighted) BrassGold else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DirectChallengeCard(
    match: ChessMatch,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val hostIsWhite = match.whiteId.isNotBlank()
    val hostName = if (hostIsWhite) match.whiteName else match.blackName
    val hostElo = if (hostIsWhite) match.whiteElo else match.blackElo
    val hostRank = ChessRank.fromCode(if (hostIsWhite) match.whiteRank else match.blackRank)
    val timeLabel = formatTimeControl(match.timeControlMinutes, match.incrementSeconds)
    val titlePrefix = if (!match.rematchFromId.isNullOrBlank()) "Rewanż od" else "Wyzwanie od"

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceHigh),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, EmeraldAccent.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = null, tint = EmeraldAccent, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("$titlePrefix $hostName", style = MaterialTheme.typography.titleSmall, color = EmeraldAccent)
                        RankBadge(rank = hostRank)
                    }
                    Text(
                        text = "$hostElo Elo · $timeLabel · Grasz jako ${if (hostIsWhite) "Czarne" else "Białe"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onDecline,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Odrzuć")
                }
                Button(
                    onClick = onAccept,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).testTag("accept_challenge_${match.id}")
                ) {
                    Text("Akceptuj", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MatchCard(
    match: ChessMatch,
    currentUserId: String,
    onClick: () -> Unit
) {
    val isWhite = match.whiteId == currentUserId
    val opponentName = if (isWhite) match.blackName else match.whiteName
    val opponentRank = ChessRank.fromCode(if (isWhite) match.blackRank else match.whiteRank)
    val isMyTurn = (match.turn == "w" && isWhite) || (match.turn == "b" && !isWhite)

    val statusText = when (match.status) {
        "WAITING" -> if (!match.challengedName.isNullOrBlank()) {
            "Wysłano wyzwanie do ${match.challengedName}"
        } else {
            "Oczekuje na rywala · Kod: ${match.inviteCode}"
        }
        "ACTIVE" -> if (isMyTurn) "Twój ruch!" else "Ruch przeciwnika"
        "FINISHED" -> when (match.result) {
            "WHITE_WIN" -> if (isWhite) "Wygrana (+9 Elo)" else "Przegrana (-6 Elo)"
            "BLACK_WIN" -> if (!isWhite) "Wygrana (+9 Elo)" else "Przegrana (-6 Elo)"
            else -> "Remis (0 Elo)"
        }
        else -> match.status
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (match.status == "ACTIVE" && isMyTurn) BrassGold.copy(alpha = 0.7f) else ObsidianOutline,
                RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .testTag("match_card_${match.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (match.status == "WAITING") Icons.Filled.HourglassTop else Icons.Filled.SportsEsports,
                    contentDescription = null,
                    tint = if (match.status == "ACTIVE" && isMyTurn) EmeraldAccent else BrassGold
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (match.status == "WAITING") "Stół #${match.inviteCode}" else "vs $opponentName",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        RankBadge(rank = opponentRank)
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (match.status == "ACTIVE" && isMyTurn) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "${match.resolvedTimeCategory().labelPl} · ${formatTimeControl(match.timeControlMinutes, match.incrementSeconds)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OpenMatchCard(
    match: ChessMatch,
    myElo: Long,
    onJoin: () -> Unit
) {
    val hostIsWhite = match.whiteId.isNotBlank()
    val hostName = if (hostIsWhite) match.whiteName else match.blackName
    val hostElo = if (hostIsWhite) match.whiteElo else match.blackElo
    val hostRank = ChessRank.fromCode(if (hostIsWhite) match.whiteRank else match.blackRank)
    val eloDiff = abs(hostElo - myElo)
    val cat = match.resolvedTimeCategory()

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (eloDiff <= 150L) EmeraldAccent.copy(alpha = 0.65f) else ObsidianOutline,
                RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = hostName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    RankBadge(rank = hostRank)
                    Text("$hostElo Elo", style = MaterialTheme.typography.labelSmall, color = BrassGold)
                }
                Text(
                    text = "${cat.labelPl} (${formatTimeControl(match.timeControlMinutes, match.incrementSeconds)}) · ±$eloDiff Elo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(
                onClick = onJoin,
                colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("join_open_match_${match.id}")
            ) {
                Text("Graj", fontWeight = FontWeight.Bold)
            }
        }
    }
}

fun formatTimeControl(minutes: Long, incrementSeconds: Long): String = when {
    minutes <= 0L -> "Bez limitu"
    incrementSeconds > 0L -> "$minutes+$incrementSeconds"
    else -> "$minutes min"
}

@Composable
fun EmptySectionCard(message: String) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateMatchDialog(
    initialCategory: TimeCategory,
    onDismiss: () -> Unit,
    onConfirm: (playAsWhite: Boolean, timeMinutes: Long, incrementSeconds: Long, timeCategory: TimeCategory) -> Unit
) {
    var playAsWhite by remember { mutableStateOf(true) }
    var selectedMinutes by remember { mutableLongStateOf(initialCategory.defaultMinutes) }
    var selectedIncrement by remember { mutableLongStateOf(initialCategory.defaultIncrementSeconds) }
    val timeOptions = listOf(
        1L to "Bullet · 1m",
        3L to "Blitz · 3m",
        5L to "Blitz · 5m",
        10L to "Rapid · 10m",
        0L to "Bez limitu"
    )
    val incOptions = listOf(0L to "+0s", 1L to "+1s", 2L to "+2s", 3L to "+3s", 5L to "+5s")
    val resolvedCategory = TimeCategory.fromMinutes(selectedMinutes)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nowa partia online", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Twój kolor figur:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = playAsWhite,
                        onClick = { playAsWhite = true },
                        label = { Text("Białe") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                    )
                    FilterChip(
                        selected = !playAsWhite,
                        onClick = { playAsWhite = false },
                        label = { Text("Czarne") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = BrassGold, modifier = Modifier.size(18.dp))
                    Text("Tryb i czas (${resolvedCategory.labelPl}):", style = MaterialTheme.typography.labelLarge)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    timeOptions.forEach { (mins, label) ->
                        FilterChip(
                            selected = selectedMinutes == mins,
                            onClick = { selectedMinutes = mins },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                        )
                    }
                }

                if (selectedMinutes > 0L) {
                    Text("Dodatek za ruch (inkrement):", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        incOptions.forEach { (inc, label) ->
                            FilterChip(
                                selected = selectedIncrement == inc,
                                onClick = { selectedIncrement = inc },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        playAsWhite,
                        selectedMinutes,
                        if (selectedMinutes == 0L) 0L else selectedIncrement,
                        resolvedCategory
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                modifier = Modifier.testTag("confirm_create_match_button")
            ) {
                Text("Utwórz stół", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Anuluj") }
        }
    )
}

@Composable
fun JoinByCodeDialog(
    title: String,
    placeholder: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.uppercase().take(10) },
                label = { Text("Kod zaproszenia") },
                placeholder = { Text(placeholder) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("invite_code_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(code) },
                enabled = code.trim().length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                modifier = Modifier.testTag("confirm_join_code_button")
            ) {
                Text("Dołącz", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Anuluj") }
        }
    )
}

@Composable
private fun StartBotMatchDialog(
    onDismiss: () -> Unit,
    onConfirm: (difficulty: BotDifficulty, playAsWhite: Boolean) -> Unit
) {
    var selectedDifficulty by remember { mutableStateOf(BotDifficulty.MEDIUM) }
    var playAsWhite by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.SmartToy, contentDescription = null, tint = BrassGold)
                Text("Zagraj z Botem", style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Wybierz przeciwnika AI:", style = MaterialTheme.typography.labelLarge)
                BotDifficulty.entries.forEach { diff ->
                    val selected = selectedDifficulty == diff
                    Surface(
                        color = if (selected) BrassGold.copy(alpha = 0.16f) else ObsidianSurfaceHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (selected) BrassGold else ObsidianOutline,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedDifficulty = diff }
                            .testTag("bot_diff_${diff.key.lowercase()}")
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${diff.botName} · ${diff.levelLabel}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) BrassGold else MaterialTheme.colorScheme.onSurface
                                )
                                RankBadge(rank = diff.rank)
                                Text(
                                    text = "${diff.elo}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BrassGold
                                )
                            }
                            Text(
                                text = diff.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text("Twój kolor figur:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = playAsWhite,
                        onClick = { playAsWhite = true },
                        label = { Text("Białe") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                    )
                    FilterChip(
                        selected = !playAsWhite,
                        onClick = { playAsWhite = false },
                        label = { Text("Czarne") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedDifficulty, playAsWhite) },
                colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                modifier = Modifier.testTag("confirm_start_bot_button")
            ) {
                Text("Zagraj", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Anuluj") }
        }
    )
}
