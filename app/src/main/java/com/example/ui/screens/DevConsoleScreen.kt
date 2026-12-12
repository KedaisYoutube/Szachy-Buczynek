package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ChessMatch
import com.example.data.ChessRank
import com.example.data.IrlLog
import com.example.data.TimeCategory
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.RankBadge
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DevConsoleScreen(
    currentUserId: String,
    leaderboardState: UiState<List<UserProfile>>,
    irlLogsState: UiState<List<IrlLog>>,
    openMatchesState: UiState<List<ChessMatch>>,
    adminUids: Set<String>,
    onBack: () -> Unit,
    onRecordIrlMatch: (winner: UserProfile, loser: UserProfile, isDraw: Boolean, category: TimeCategory, note: String) -> Unit,
    onSetPlayerEloAndRank: (target: UserProfile, newElo: Long, newBulletElo: Long, newBlitzElo: Long, newRapidElo: Long, manualRank: ChessRank?, note: String) -> Unit,
    onGrantCoAdmin: (UserProfile) -> Unit,
    onRevokeCoAdmin: (UserProfile) -> Unit,
    onSetPlayerBan: (target: UserProfile, banned: Boolean, reason: String) -> Unit,
    onUpdatePlayerNickname: (target: UserProfile, newNickname: String) -> Unit,
    onResetPlayerStats: (target: UserProfile) -> Unit,
    onCancelOpenMatch: (ChessMatch) -> Unit
) {
    BackHandler { onBack() }

    val players = (leaderboardState as? UiState.Success)?.data ?: emptyList()
    val logs = (irlLogsState as? UiState.Success)?.data ?: emptyList()
    val openMatches = (openMatchesState as? UiState.Success)?.data ?: emptyList()

    var winnerId by remember(players) { mutableStateOf(players.firstOrNull()?.userId ?: "") }
    var loserId by remember(players) { mutableStateOf(players.getOrNull(1)?.userId ?: players.firstOrNull()?.userId ?: "") }
    var isIrlDraw by remember { mutableStateOf(false) }
    var irlCategory by remember { mutableStateOf(TimeCategory.RAPID) }
    var irlNote by remember { mutableStateOf("") }

    var editTargetId by remember(players) { mutableStateOf(players.firstOrNull()?.userId ?: "") }
    val editTarget = players.firstOrNull { it.userId == editTargetId } ?: players.firstOrNull()

    var eloInput by remember(editTarget?.userId, editTarget?.elo) {
        mutableStateOf((editTarget?.elo ?: 1000L).toString())
    }
    var bulletEloInput by remember(editTarget?.userId, editTarget?.bulletElo) {
        mutableStateOf((editTarget?.bulletElo ?: 1000L).toString())
    }
    var blitzEloInput by remember(editTarget?.userId, editTarget?.blitzElo) {
        mutableStateOf((editTarget?.blitzElo ?: 1000L).toString())
    }
    var rapidEloInput by remember(editTarget?.userId, editTarget?.rapidElo) {
        mutableStateOf((editTarget?.rapidElo ?: 1000L).toString())
    }
    var selectedManualRank by remember(editTarget?.userId, editTarget?.rank, editTarget?.isRankManual) {
        mutableStateOf(
            if (editTarget?.isRankManual == true) editTarget.resolvedRank() else null
        )
    }
    var editNote by remember { mutableStateOf("") }
    var modNicknameInput by remember(editTarget?.userId, editTarget?.nickname) {
        mutableStateOf(editTarget?.nickname ?: "")
    }
    var banReasonInput by remember(editTarget?.userId) {
        mutableStateOf(editTarget?.banReason ?: "")
    }
    var showResetConfirm by remember { mutableStateOf(false) }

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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("dev_console_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                        }
                        Icon(Icons.Filled.Build, contentDescription = null, tint = BrassGold)
                        Column {
                            Text("Konsola Deweloperska", style = MaterialTheme.typography.headlineSmall, color = BrassGold)
                            Text(
                                "Zarządzanie Elo, rangami, adminami i moderacja klubu",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 1. Record IRL Match (+9 / -6 / 0)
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.SportsScore, contentDescription = null, tint = BrassGold)
                                Text("Rozlicz partię IRL (na żywo)", style = MaterialTheme.typography.titleMedium, color = BrassGold)
                            }
                            Text(
                                text = "Automatycznie dodaje +9 Elo zwycięzcy i odejmuje -6 Elo przegranemu (remis = 0 Elo).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            PlayerDropdownSelector(
                                label = if (isIrlDraw) "Gracz 1" else "Zwycięzca (+9 Elo)",
                                players = players,
                                adminUids = adminUids,
                                selectedId = winnerId,
                                onSelect = { winnerId = it }
                            )

                            PlayerDropdownSelector(
                                label = if (isIrlDraw) "Gracz 2" else "Przegrany (-6 Elo)",
                                players = players,
                                adminUids = adminUids,
                                selectedId = loserId,
                                onSelect = { loserId = it }
                            )

                            Text("Kategoria czasu:", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TimeCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = irlCategory == cat,
                                        onClick = { irlCategory = cat },
                                        label = { Text("${cat.labelPl} (${cat.shortSpec})") },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Remis (0 Elo dla obu stron)", style = MaterialTheme.typography.bodyMedium)
                                Switch(checked = isIrlDraw, onCheckedChange = { isIrlDraw = it })
                            }

                            OutlinedTextField(
                                value = irlNote,
                                onValueChange = { irlNote = it.take(120) },
                                label = { Text("Notatka (opcjonalnie)") },
                                placeholder = { Text("Np. Partia przy szachownicy w klubie") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            val winnerObj = players.firstOrNull { it.userId == winnerId }
                            val loserObj = players.firstOrNull { it.userId == loserId }
                            Button(
                                onClick = {
                                    if (winnerObj != null && loserObj != null) {
                                        onRecordIrlMatch(winnerObj, loserObj, isIrlDraw, irlCategory, irlNote)
                                        irlNote = ""
                                    }
                                },
                                enabled = winnerObj != null && loserObj != null && winnerObj.userId != loserObj.userId,
                                colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("dev_record_irl_button")
                            ) {
                                Text("Zatwierdź wynik IRL", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // 2. Direct Elo, Rank & Admin Moderation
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = BrassGold)
                                Text("Edycja Elo, Rangi i Moderacja", style = MaterialTheme.typography.titleMedium, color = BrassGold)
                            }

                            PlayerDropdownSelector(
                                label = "Wybierz gracza",
                                players = players,
                                adminUids = adminUids,
                                selectedId = editTargetId,
                                onSelect = { editTargetId = it }
                            )

                            if (editTarget != null) {
                                val targetIsCoAdmin = editTarget.userId in adminUids
                                val isSelf = editTarget.userId == currentUserId

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("Aktualnie: ${editTarget.elo} Elo", style = MaterialTheme.typography.labelLarge, color = BrassGold)
                                    RankBadge(rank = editTarget.resolvedRank(), isManual = editTarget.isRankManual, showWhenNone = true)
                                    if (targetIsCoAdmin) {
                                        Surface(color = BrassGold.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                "ADMIN",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = BrassGold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (editTarget.banned) {
                                        Surface(color = CrimsonContainer, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                "ZBANOWANY",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = CrimsonAlert,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = eloInput,
                                    onValueChange = { s -> eloInput = s.filter { it.isDigit() }.take(4) },
                                    label = { Text("Ogólne Elo (0–5000)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("dev_elo_input")
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = bulletEloInput,
                                        onValueChange = { s -> bulletEloInput = s.filter { it.isDigit() }.take(4) },
                                        label = { Text("Bullet") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = blitzEloInput,
                                        onValueChange = { s -> blitzEloInput = s.filter { it.isDigit() }.take(4) },
                                        label = { Text("Blitz") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = rapidEloInput,
                                        onValueChange = { s -> rapidEloInput = s.filter { it.isDigit() }.take(4) },
                                        label = { Text("Rapid") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(-25L to "-25", -6L to "-6", 9L to "+9", 25L to "+25", 100L to "+100").forEach { (delta, label) ->
                                        OutlinedButton(
                                            onClick = {
                                                val curr = eloInput.toLongOrNull() ?: editTarget.elo
                                                eloInput = (curr + delta).coerceIn(0L, 5000L).toString()
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                color = if (delta > 0) EmeraldAccent else CrimsonAlert,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Text("Ranga gracza (AUTO wg progów lub ręczna):", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedManualRank == null,
                                        onClick = { selectedManualRank = null },
                                        label = { Text("AUTO (wg Elo)") },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                                    )
                                    ChessRank.entries.forEach { rank ->
                                        FilterChip(
                                            selected = selectedManualRank == rank,
                                            onClick = { selectedManualRank = rank },
                                            label = { Text(if (rank == ChessRank.NONE) "Brak" else "${rank.code} (${rank.minElo}+)") },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = editNote,
                                    onValueChange = { editNote = it.take(120) },
                                    label = { Text("Powód zmiany (opcjonalnie)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = {
                                        val newElo = eloInput.toLongOrNull() ?: editTarget.elo
                                        val newBullet = bulletEloInput.toLongOrNull() ?: editTarget.bulletElo
                                        val newBlitz = blitzEloInput.toLongOrNull() ?: editTarget.blitzElo
                                        val newRapid = rapidEloInput.toLongOrNull() ?: editTarget.rapidElo
                                        onSetPlayerEloAndRank(editTarget, newElo, newBullet, newBlitz, newRapid, selectedManualRank, editNote)
                                        editNote = ""
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("dev_save_elo_rank_button")
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Zapisz Elo i rangę", fontWeight = FontWeight.Bold)
                                }

                                // Admin permissions & stats reset
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    if (!targetIsCoAdmin) {
                                        OutlinedButton(
                                            onClick = { onGrantCoAdmin(editTarget) },
                                            enabled = !isSelf,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("dev_grant_admin_button")
                                        ) {
                                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = BrassGold)
                                            Spacer(Modifier.width(4.dp))
                                            Text("Nadaj Admina")
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onRevokeCoAdmin(editTarget) },
                                            enabled = !isSelf,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("dev_revoke_admin_button")
                                        ) {
                                            Text("Odbierz Admina", color = CrimsonAlert)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { showResetConfirm = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("dev_reset_stats_button")
                                    ) {
                                        Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = CrimsonAlert)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Resetuj Elo", color = CrimsonAlert)
                                    }
                                }

                                // Nickname moderation
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = modNicknameInput,
                                        onValueChange = { modNicknameInput = it.take(24) },
                                        label = { Text("Moderuj nick") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = { onUpdatePlayerNickname(editTarget, modNicknameInput) },
                                        enabled = modNicknameInput.trim().isNotEmpty() && modNicknameInput.trim() != editTarget.nickname,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(52.dp)
                                    ) {
                                        Text("Zmień")
                                    }
                                }

                                // Ban / Unban player
                                Surface(
                                    color = if (editTarget.banned) CrimsonContainer else ObsidianSurfaceHigh,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, if (editTarget.banned) CrimsonAlert else ObsidianOutline, RoundedCornerShape(14.dp))
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Text(
                                            text = if (editTarget.banned) "Gracz jest obecnie zbanowany" else "Blokada konta (Ban)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (editTarget.banned) CrimsonAlert else MaterialTheme.colorScheme.onSurface
                                        )
                                        OutlinedTextField(
                                            value = banReasonInput,
                                            onValueChange = { banReasonInput = it.take(120) },
                                            label = { Text("Powód bana") },
                                            placeholder = { Text("Np. Oszukiwanie lub wulgarny nick") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Button(
                                            onClick = {
                                                onSetPlayerBan(editTarget, !editTarget.banned, banReasonInput)
                                            },
                                            enabled = !isSelf,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (editTarget.banned) EmeraldAccent else CrimsonAlert,
                                                contentColor = ObsidianBg
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("dev_ban_toggle_button")
                                        ) {
                                            Icon(Icons.Filled.Block, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (editTarget.banned) "Odbanuj gracza" else "Zbanuj gracza",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Open Matches Moderation
                if (openMatches.isNotEmpty()) {
                    item {
                        Text("Aktywne stoły w poczekalni (${openMatches.size})", style = MaterialTheme.typography.titleMedium, color = BrassGold)
                    }
                    items(openMatches, key = { "admin_open_${it.id}" }) { match ->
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
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Stół #${match.inviteCode} · ${match.whiteName.ifBlank { match.blackName }}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (match.timeControlMinutes > 0) "${match.timeControlMinutes} min" else "Bez limitu",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(onClick = { onCancelOpenMatch(match) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Zamknij stół", tint = CrimsonAlert)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Zamknij", color = CrimsonAlert)
                                }
                            }
                        }
                    }
                }

                // 4. IRL & Moderation Audit Log
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = BrassGold)
                        Text("Historia zmian IRL i Konsoli", style = MaterialTheme.typography.titleMedium, color = BrassGold)
                    }
                }

                if (logs.isEmpty()) {
                    item {
                        EmptySectionCard("Brak wpisów w historii konsoli.")
                    }
                } else {
                    items(logs, key = { it.id }) { log ->
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                val title = when (log.type) {
                                    "IRL_MATCH" -> "IRL: ${log.winnerName} (+9) pokonał(a) ${log.loserName} (-6)"
                                    "IRL_DRAW" -> "IRL Remis: ${log.winnerName} i ${log.loserName} (0 Elo)"
                                    "RANK_EDIT" -> "Ranga: ${log.targetName}"
                                    "BAN_EDIT" -> "Moderacja (Ban): ${log.targetName}"
                                    "NICK_EDIT" -> "Zmiana nicku: ${log.targetName}"
                                    "STATS_RESET" -> "Reset statystyk: ${log.targetName}"
                                    "ADMIN_EDIT" -> "Uprawnienia Admina: ${log.targetName}"
                                    "MATCH_CANCEL" -> "Zamknięto stół w lobby"
                                    else -> "Edycja Elo: ${log.targetName} (${if (log.delta >= 0) "+${log.delta}" else "${log.delta}"})"
                                }
                                Text(title, style = MaterialTheme.typography.titleSmall, color = BrassGold)
                                Text(log.note, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "Wykonał: ${log.actorName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm && editTarget != null) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Zresetować statystyki?") },
            text = { Text("Gracz ${editTarget.nickname} wróci do 1000 Elo, rangi Brak i zerowego bilansu partii.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetPlayerStats(editTarget)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert)
                ) {
                    Text("Resetuj")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Anuluj") }
            }
        )
    }
}

@Composable
private fun PlayerDropdownSelector(
    label: String,
    players: List<UserProfile>,
    adminUids: Set<String>,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = players.firstOrNull { it.userId == selectedId }

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            color = ObsidianSurfaceHigh,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianOutline, RoundedCornerShape(12.dp))
                .clickable { expanded = true }
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val tags = buildList {
                    if (selected?.userId in adminUids) add("ADMIN")
                    if (selected?.banned == true) add("BAN")
                }.joinToString(" · ")
                val suffix = if (tags.isNotEmpty()) " [$tags]" else ""
                Text(
                    text = if (selected != null) "${selected.nickname} (${selected.elo} Elo · ${selected.rank})$suffix" else "Wybierz gracza...",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            players.forEach { p ->
                val tags = buildList {
                    if (p.userId in adminUids) add("ADMIN")
                    if (p.banned) add("BAN")
                }.joinToString(" · ")
                val suffix = if (tags.isNotEmpty()) " [$tags]" else ""
                DropdownMenuItem(
                    text = { Text("${p.nickname} (${p.elo} Elo · ${p.rank})$suffix") },
                    onClick = {
                        onSelect(p.userId)
                        expanded = false
                    }
                )
            }
        }
    }
}

