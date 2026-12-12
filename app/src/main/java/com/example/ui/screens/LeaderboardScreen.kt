package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChessRank
import com.example.data.TimeCategory
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.RankBadge
import com.example.ui.theme.BrassGold
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeaderboardScreen(
    leaderboardState: UiState<List<UserProfile>>,
    currentUserId: String,
    onChallengePlayer: (target: UserProfile, playAsWhite: Boolean, timeMinutes: Long, incrementSeconds: Long, timeCategory: TimeCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    var challengeTarget by remember { mutableStateOf<UserProfile?>(null) }
    var selectedCategory by remember { mutableStateOf<TimeCategory?>(null) } // null = Ogólne
    val sortedPlayers = remember(leaderboardState, selectedCategory) {
        val raw = (leaderboardState as? UiState.Success)?.data ?: emptyList()
        val cat = selectedCategory
        if (cat == null) raw.sortedByDescending { it.elo }
        else raw.sortedByDescending { it.eloFor(cat) }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (selectedCategory == null) "Tabela Ogólna" else "Tabela: ${selectedCategory!!.labelPl}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrassGold
                    )
                    Text(
                        text = "Start 1000 Elo · +9 / -6 / 0 · Osobne rankingi Bullet, Blitz i Rapid",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Rating Mode Selector Tabs
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Ogólne") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrassGold,
                            selectedLabelColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("leaderboard_filter_overall")
                    )
                    TimeCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text("${cat.labelPl} (${cat.shortSpec})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrassGold,
                                selectedLabelColor = ObsidianBg
                            ),
                            modifier = Modifier.testTag("leaderboard_filter_${cat.code.lowercase()}")
                        )
                    }
                }
            }

            // Rank Threshold Legend
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(ChessRank.CM, ChessRank.RM, ChessRank.IM, ChessRank.GM).forEach { rank ->
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.border(1.dp, ObsidianOutline, RoundedCornerShape(10.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                RankBadge(rank = rank)
                                Text(
                                    text = "${rank.minElo}+",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            when (leaderboardState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BrassGold)
                    }
                }
                is UiState.Error -> item {
                    Text(leaderboardState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val cat = selectedCategory
                    if (sortedPlayers.isEmpty()) {
                        item {
                            EmptySectionCard("Brak graczy w tabeli.")
                        }
                    } else {
                        itemsIndexed(sortedPlayers, key = { _, p -> p.userId }) { index, player ->
                            val isMe = player.userId == currentUserId
                            LeaderboardPlayerRow(
                                position = index + 1,
                                player = player,
                                selectedCategory = cat,
                                isMe = isMe,
                                onChallenge = if (!isMe) {
                                    { challengeTarget = player }
                                } else null
                            )
                        }
                    }
                }
            }
        }
    }

    val target = challengeTarget
    if (target != null) {
        ChallengePlayerDialog(
            target = target,
            initialCategory = selectedCategory ?: TimeCategory.BLITZ,
            onDismiss = { challengeTarget = null },
            onConfirm = { playAsWhite, minutes, inc, cat ->
                challengeTarget = null
                onChallengePlayer(target, playAsWhite, minutes, inc, cat)
            }
        )
    }
}

@Composable
private fun LeaderboardPlayerRow(
    position: Int,
    player: UserProfile,
    selectedCategory: TimeCategory?,
    isMe: Boolean,
    onChallenge: (() -> Unit)?
) {
    val medalColor = when (position) {
        1 -> Color(0xFFFFD54F)
        2 -> Color(0xFFD0D5DD)
        3 -> Color(0xFFCD8B5B)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val mainElo = if (selectedCategory == null) player.elo else player.eloFor(selectedCategory)
    val mainLabel = selectedCategory?.labelPl ?: "Ogólne"

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isMe) ObsidianSurfaceHigh else ObsidianSurface
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isMe) BrassGold else ObsidianOutline,
                RoundedCornerShape(16.dp)
            )
            .testTag("leaderboard_row_$position")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (position <= 3) medalColor.copy(alpha = 0.16f) else Color.Transparent)
                ) {
                    if (position == 1) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = "1. miejsce",
                            tint = medalColor,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = "$position",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = medalColor
                        )
                    }
                }

                PlayerAvatar(
                    avatarKey = player.avatarKey,
                    avatarBase64 = player.avatarBase64,
                    size = 40.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isMe) "${player.nickname} (Ty)" else player.nickname,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        RankBadge(rank = player.resolvedRank(), isManual = player.isRankManual)
                    }
                    Text(
                        text = "$mainElo $mainLabel · ${player.wins}W ${player.draws}R ${player.losses}P",
                        style = MaterialTheme.typography.bodySmall,
                        color = BrassGold
                    )
                    Text(
                        text = "B ${player.bulletElo} · Bl ${player.blitzElo} · R ${player.rapidElo}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (onChallenge != null) {
                Surface(
                    color = BrassGold.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .border(1.dp, BrassGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .clickable { onChallenge() }
                        .testTag("challenge_player_${player.userId}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "Wyzwij ${player.nickname}",
                            tint = BrassGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Wyzwij",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = BrassGold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChallengePlayerDialog(
    target: UserProfile,
    initialCategory: TimeCategory,
    onDismiss: () -> Unit,
    onConfirm: (playAsWhite: Boolean, minutes: Long, inc: Long, timeCategory: TimeCategory) -> Unit
) {
    var playAsWhite by remember { mutableStateOf(true) }
    var minutes by remember { mutableLongStateOf(initialCategory.defaultMinutes) }
    var increment by remember { mutableLongStateOf(initialCategory.defaultIncrementSeconds) }
    val resolvedCategory = TimeCategory.fromMinutes(minutes)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Wyzwij: ${target.nickname}", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Twój kolor:", style = MaterialTheme.typography.labelLarge)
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

                Text("Tryb i czas (${resolvedCategory.labelPl}):", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        1L to "Bullet 1m",
                        3L to "Blitz 3m",
                        5L to "Blitz 5m",
                        10L to "Rapid 10m",
                        0L to "Bez limitu"
                    ).forEach { (m, label) ->
                        FilterChip(
                            selected = minutes == m,
                            onClick = { minutes = m },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                        )
                    }
                }

                if (minutes > 0L) {
                    Text("Dodatek za ruch (inkrement):", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0L to "+0s", 1L to "+1s", 2L to "+2s", 3L to "+3s", 5L to "+5s").forEach { (inc, label) ->
                            FilterChip(
                                selected = increment == inc,
                                onClick = { increment = inc },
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
                        minutes,
                        if (minutes == 0L) 0L else increment,
                        resolvedCategory
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg)
            ) {
                Text("Wyślij wyzwanie", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Anuluj") }
        }
    )
}
