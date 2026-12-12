package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chess.BoardThemeOption
import com.example.chess.ChessPiece
import com.example.chess.PieceColor
import com.example.chess.PieceStyleOption
import com.example.chess.PieceType
import com.example.data.AvatarPreset
import com.example.data.ChessMatch
import com.example.data.ClubBadge
import com.example.data.ClubBadges
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.ChessPieceIcon
import com.example.ui.components.MiniBoardPreview
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.RankBadge
import com.example.ui.components.encodePickedPhotoToBase64
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh

private enum class ProfileSectionTab(val label: String) {
    ACCOUNT("Konto i Odznaki"),
    ARCHIVE("Archiwum gier"),
    SKINS("Skiny i Plansza")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileCustomizeScreen(
    myProfileState: UiState<UserProfile?>,
    myMatchesState: UiState<List<ChessMatch>>,
    userEmail: String?,
    currentUserId: String,
    isAdmin: Boolean,
    onSaveProfile: (nickname: String, avatarKey: String, avatarBase64: String?) -> Unit,
    onSaveCustomization: (boardTheme: String, pieceStyle: String) -> Unit,
    onAnalyzeMatch: (ChessMatch) -> Unit,
    onRematchMatch: (ChessMatch) -> Unit,
    onOpenDevConsole: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile = (myProfileState as? UiState.Success)?.data
    var selectedSection by remember { mutableStateOf(ProfileSectionTab.ACCOUNT) }

    var nickname by remember(profile?.userId) { mutableStateOf(profile?.nickname ?: "") }
    var avatarKey by remember(profile?.userId) { mutableStateOf(profile?.avatarKey ?: AvatarPreset.KNIGHT.key) }
    var avatarBase64 by remember(profile?.userId) { mutableStateOf(profile?.avatarBase64) }
    var boardThemeKey by remember(profile?.userId) { mutableStateOf(profile?.boardTheme ?: BoardThemeOption.WALNUT.key) }
    var pieceStyleKey by remember(profile?.userId) { mutableStateOf(profile?.pieceStyle ?: PieceStyleOption.CLASSIC.key) }

    LaunchedEffect(profile) {
        if (profile != null && nickname.isBlank()) {
            nickname = profile.nickname
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = encodePickedPhotoToBase64(context, uri)
            if (encoded != null) {
                avatarBase64 = encoded
            }
        }
    }

    val finishedMatches = remember(myMatchesState) {
        (myMatchesState as? UiState.Success)?.data?.filter { it.status == "FINISHED" } ?: emptyList()
    }
    val badges = remember(profile) {
        if (profile != null) ClubBadges.computeFor(profile) else emptyList()
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        if (myProfileState is UiState.Loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrassGold)
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Profil Klubowicza",
                    style = MaterialTheme.typography.headlineMedium,
                    color = BrassGold
                )
            }

            // Compact Profile Summary Header
            item {
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        PlayerAvatar(
                            avatarKey = avatarKey,
                            avatarBase64 = avatarBase64,
                            size = 58.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(profile?.nickname ?: "Szachista", style = MaterialTheme.typography.titleLarge)
                                if (profile != null) {
                                    RankBadge(rank = profile.resolvedRank(), isManual = profile.isRankManual, showWhenNone = true)
                                }
                            }
                            Text(
                                text = "${profile?.elo ?: 1000} Elo · ${profile?.wins ?: 0}W ${profile?.draws ?: 0}R ${profile?.losses ?: 0}P · ${profile?.puzzlesSolved ?: 0} zagadek",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrassGold
                            )
                            Text(
                                text = "Bullet ${profile?.bulletElo ?: 1000} · Blitz ${profile?.blitzElo ?: 1000} · Rapid ${profile?.rapidElo ?: 1000}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = if (isAdmin) "$userEmail · Administrator" else userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Developer Console Entry (Admin only)
            if (isAdmin) {
                item {
                    Surface(
                        color = ObsidianSurfaceHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, BrassGold, RoundedCornerShape(16.dp))
                            .clickable { onOpenDevConsole() }
                            .testTag("open_dev_console_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Build, contentDescription = null, tint = BrassGold, modifier = Modifier.size(22.dp))
                                Column {
                                    Text("Konsola Deweloperska", style = MaterialTheme.typography.titleSmall, color = BrassGold)
                                    Text("Zarządzaj Elo, rangami, IRL i administracją", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text("OTWÓRZ", style = MaterialTheme.typography.labelMedium, color = BrassGold)
                        }
                    }
                }
            }

            // Segmented Section Selector
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ProfileSectionTab.entries.forEach { tab ->
                        val selected = selectedSection == tab
                        Surface(
                            color = if (selected) BrassGold else ObsidianSurface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    1.dp,
                                    if (selected) BrassGold else ObsidianOutline,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { selectedSection = tab }
                                .testTag("profile_tab_${tab.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) ObsidianBg else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            when (selectedSection) {
                ProfileSectionTab.ACCOUNT -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text("Edycja danych", style = MaterialTheme.typography.titleMedium, color = BrassGold)

                                OutlinedTextField(
                                    value = nickname,
                                    onValueChange = { nickname = it.take(24) },
                                    label = { Text("Twój nick") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("nickname_input")
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("pick_avatar_photo_button")
                                    ) {
                                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = BrassGold, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Zdjęcie")
                                    }
                                    if (!avatarBase64.isNullOrBlank()) {
                                        TextButton(onClick = { avatarBase64 = "" }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Usuń")
                                        }
                                    }
                                }

                                Text("Emblemat szachowy:", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AvatarPreset.entries.forEach { preset ->
                                        val selected = avatarKey == preset.key && avatarBase64.isNullOrBlank()
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (selected) BrassGold.copy(alpha = 0.22f) else ObsidianSurfaceHigh)
                                                .border(
                                                    1.5.dp,
                                                    if (selected) BrassGold else ObsidianOutline,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    avatarKey = preset.key
                                                    avatarBase64 = ""
                                                }
                                                .padding(6.dp)
                                        ) {
                                            PlayerAvatar(
                                                avatarKey = preset.key,
                                                avatarBase64 = null,
                                                size = 36.dp,
                                                borderColor = if (selected) BrassGold else ObsidianOutline
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onSaveProfile(nickname, avatarKey, avatarBase64) },
                                    enabled = nickname.trim().isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_profile_button")
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Zapisz profil", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Club Badges Card
                    item {
                        Text("Odznaki klubowe", style = MaterialTheme.typography.titleMedium, color = BrassGold)
                    }
                    items(badges, key = { it.id }) { badge ->
                        ClubBadgeRow(badge)
                    }

                    item {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CrimsonAlert, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Wyloguj się", color = CrimsonAlert)
                        }
                    }
                }

                ProfileSectionTab.ARCHIVE -> {
                    if (finishedMatches.isEmpty()) {
                        item {
                            EmptySectionCard("Brak zakończonych partii online w archiwum.")
                        }
                    } else {
                        items(finishedMatches, key = { "arch_${it.id}" }) { match ->
                            ArchiveMatchCard(
                                match = match,
                                currentUserId = currentUserId,
                                onAnalyze = { onAnalyzeMatch(match) },
                                onRematch = { onRematchMatch(match) }
                            )
                        }
                    }
                }

                ProfileSectionTab.SKINS -> {
                    item {
                        val previewBoard = BoardThemeOption.fromKey(boardThemeKey)
                        val previewPieces = PieceStyleOption.fromKey(pieceStyleKey)

                        Card(
                            colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MiniBoardPreview(
                                        boardTheme = previewBoard,
                                        pieceStyle = previewPieces,
                                        modifier = Modifier.size(116.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                                        Text(previewBoard.displayName, style = MaterialTheme.typography.titleMedium)
                                        Text(previewPieces.displayName, style = MaterialTheme.typography.bodyMedium, color = BrassGold)
                                        Text(previewPieces.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                Text("Motyw planszy:", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BoardThemeOption.entries.forEach { theme ->
                                        FilterChip(
                                            selected = boardThemeKey == theme.key,
                                            onClick = { boardThemeKey = theme.key },
                                            leadingIcon = {
                                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Box(Modifier.size(10.dp).background(theme.lightSquare))
                                                    Box(Modifier.size(10.dp).background(theme.darkSquare))
                                                }
                                            },
                                            label = { Text(theme.displayName) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = BrassGold,
                                                selectedLabelColor = ObsidianBg
                                            )
                                        )
                                    }
                                }

                                Text("Skiny pionów i figur (${PieceStyleOption.entries.size}):", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PieceStyleOption.entries.forEach { style ->
                                        val selected = pieceStyleKey == style.key
                                        Surface(
                                            color = if (selected) BrassGold.copy(alpha = 0.2f) else ObsidianSurfaceHigh,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .border(
                                                    1.5.dp,
                                                    if (selected) BrassGold else ObsidianOutline,
                                                    RoundedCornerShape(12.dp)
                                                )
                                                .clickable { pieceStyleKey = style.key }
                                                .testTag("piece_skin_${style.key.lowercase()}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            ) {
                                                ChessPieceIcon(
                                                    piece = ChessPiece(PieceColor.WHITE, PieceType.KNIGHT),
                                                    style = style,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                                ChessPieceIcon(
                                                    piece = ChessPiece(PieceColor.BLACK, PieceType.QUEEN),
                                                    style = style,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                                Text(
                                                    text = style.displayName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (selected) BrassGold else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onSaveCustomization(boardThemeKey, pieceStyleKey) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("save_customization_button")
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Zapisz wygląd szachownicy", fontWeight = FontWeight.Bold)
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
private fun ClubBadgeRow(badge: ClubBadge) {
    Surface(
        color = if (badge.unlocked) ObsidianSurfaceHigh else ObsidianSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (badge.unlocked) BrassGold.copy(alpha = 0.65f) else ObsidianOutline,
                RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (badge.unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                    contentDescription = null,
                    tint = if (badge.unlocked) BrassGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = badge.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (badge.unlocked) BrassGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = badge.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = badge.progressLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (badge.unlocked) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ArchiveMatchCard(
    match: ChessMatch,
    currentUserId: String,
    onAnalyze: () -> Unit,
    onRematch: () -> Unit
) {
    val isWhite = match.whiteId == currentUserId
    val opponentName = if (isWhite) match.blackName else match.whiteName
    val (resultLabel, resultColor) = when (match.result) {
        "WHITE_WIN" -> if (isWhite) "Wygrana (+9 Elo)" to EmeraldAccent else "Przegrana (-6 Elo)" to CrimsonAlert
        "BLACK_WIN" -> if (!isWhite) "Wygrana (+9 Elo)" to EmeraldAccent else "Przegrana (-6 Elo)" to CrimsonAlert
        else -> "Remis (0 Elo)" to BrassGold
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
            .testTag("archive_match_${match.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("vs $opponentName", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "$resultLabel · ${match.moves.size} ruchów · ${formatTimeControl(match.timeControlMinutes, match.incrementSeconds)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = resultColor
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (match.moves.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onAnalyze,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Analizuj")
                    }
                }
                if (match.tournamentId == null && match.whiteId.isNotBlank() && match.blackId.isNotBlank()) {
                    Button(
                        onClick = onRematch,
                        colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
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
