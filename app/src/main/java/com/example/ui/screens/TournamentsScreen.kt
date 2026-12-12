package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChessRank
import com.example.data.Tournament
import com.example.data.TournamentPairing
import com.example.data.TournamentStanding
import com.example.data.UiState
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.RankBadge
import com.example.ui.theme.BrassGold
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh

@Composable
fun TournamentsScreen(
    tournamentsState: UiState<List<Tournament>>,
    currentUserId: String,
    isAdmin: Boolean,
    onCreateTournament: (name: String, format: String, timeMinutes: Long, maxPlayers: Long) -> Unit,
    onJoinTournament: (Tournament) -> Unit,
    onJoinByCode: (String) -> Unit,
    onOpenTournament: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreate by remember { mutableStateOf(false) }
    var showJoinCode by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Turnieje Klubowe",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BrassGold
                    )
                    Text(
                        text = "Rozgrywki kołowe i pucharowe dobierane wg rankingu Elo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                if (isAdmin) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { showCreate = true },
                            colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("create_tournament_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Nowy turniej", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showJoinCode = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("join_tournament_code_button")
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = BrassGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kod turnieju")
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showJoinCode = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("join_tournament_code_button")
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = BrassGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Dołącz kodem turnieju")
                        }
                        Text(
                            text = "Nowe turnieje mogą tworzyć tylko administratorzy klubu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (tournamentsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = BrassGold)
                    }
                }
                is UiState.Error -> item {
                    Text(tournamentsState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val list = tournamentsState.data
                    if (list.isEmpty()) {
                        item {
                            EmptySectionCard("Brak aktywnych turniejów. Utwórz pierwszy turniej dla swojej ekipy!")
                        }
                    } else {
                        items(list, key = { it.id }) { tour ->
                            val isMember = currentUserId in tour.participantUids
                            TournamentListCard(
                                tournament = tour,
                                isMember = isMember,
                                onOpen = { onOpenTournament(tour.id) },
                                onJoin = { onJoinTournament(tour) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateTournamentDialog(
            onDismiss = { showCreate = false },
            onConfirm = { name, format, mins, maxPlayers ->
                showCreate = false
                onCreateTournament(name, format, mins, maxPlayers)
            }
        )
    }

    if (showJoinCode) {
        JoinByCodeDialog(
            title = "Dołącz do turnieju",
            placeholder = "Np. TR84KP",
            onDismiss = { showJoinCode = false },
            onConfirm = { code ->
                showJoinCode = false
                onJoinByCode(code)
            }
        )
    }
}

@Composable
private fun TournamentListCard(
    tournament: Tournament,
    isMember: Boolean,
    onOpen: () -> Unit,
    onJoin: () -> Unit
) {
    val formatLabel = if (tournament.format == "ROUND_ROBIN") "Kołowy (każdy z każdym)" else "Pucharowy (drabinka)"
    val statusLabel = when (tournament.status) {
        "REGISTRATION" -> "Zapisy otwarte"
        "ACTIVE" -> "W trakcie · Runda ${tournament.currentRound}/${tournament.totalRounds}"
        "FINISHED" -> "Zakończony · Zwycięzca: ${tournament.winnerName ?: "—"}"
        else -> tournament.status
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp))
            .clickable { onOpen() }
            .testTag("tournament_card_${tournament.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianSurfaceHigh)
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BrassGold)
                    }
                    Column {
                        Text(
                            text = tournament.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$formatLabel · Kod: ${tournament.code}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    color = ObsidianSurfaceHigh,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${tournament.participantUids.size}/${tournament.maxPlayers}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrassGold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (tournament.status == "ACTIVE") EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (!isMember && tournament.status == "REGISTRATION" && tournament.participantUids.size < tournament.maxPlayers) {
                    Button(
                        onClick = onJoin,
                        colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Dołącz", fontWeight = FontWeight.Bold)
                    }
                } else {
                    TextButton(onClick = onOpen) {
                        Text("Otwórz", color = BrassGold)
                    }
                }
            }
        }
    }
}

@Composable
fun TournamentDetailScreen(
    tournamentState: UiState<Tournament?>,
    standingsState: UiState<List<TournamentStanding>>,
    pairingsState: UiState<List<TournamentPairing>>,
    currentUserId: String,
    isAdmin: Boolean,
    onBack: () -> Unit,
    onJoin: (Tournament) -> Unit,
    onStartTournament: (Tournament, List<TournamentStanding>) -> Unit,
    onLaunchPairingMatch: (Tournament, TournamentPairing, List<TournamentStanding>) -> Unit,
    onOpenMatch: (String) -> Unit,
    onAdvanceOrFinish: (Tournament, List<TournamentStanding>, List<TournamentPairing>) -> Unit
) {
    BackHandler { onBack() }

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
            val tour = (tournamentState as? UiState.Success)?.data
            val standings = (standingsState as? UiState.Success)?.data ?: emptyList()
            val pairings = (pairingsState as? UiState.Success)?.data ?: emptyList()

            if (tournamentState is UiState.Loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BrassGold)
                }
            } else if (tour == null) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Nie znaleziono turnieju.")
                    Button(onClick = onBack) { Text("Wróć") }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("tournament_back_button")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wróć")
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tour.name, style = MaterialTheme.typography.headlineSmall, color = BrassGold)
                                Text(
                                    text = "Kod: ${tour.code} · ${if (tour.format == "ROUND_ROBIN") "Kołowy" else "Pucharowy"} · ${if (tour.timeControlMinutes > 0) "${tour.timeControlMinutes} min" else "Bez limitu"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (tour.status == "FINISHED" && !tour.winnerName.isNullOrBlank()) {
                        item {
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, BrassGold, RoundedCornerShape(18.dp))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BrassGold, modifier = Modifier.size(32.dp))
                                    Column {
                                        Text("Zwycięzca turnieju", style = MaterialTheme.typography.labelMedium, color = BrassGold)
                                        Text(tour.winnerName, style = MaterialTheme.typography.titleLarge)
                                    }
                                }
                            }
                        }
                    }

                    // Action buttons
                    item {
                        val isCreatorOrAdmin = tour.creatorId == currentUserId || isAdmin
                        val isMember = currentUserId in tour.participantUids
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            if (tour.status == "REGISTRATION" && !isMember && tour.participantUids.size < tour.maxPlayers) {
                                Button(
                                    onClick = { onJoin(tour) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Dołącz do turnieju", fontWeight = FontWeight.Bold) }
                            }
                            if (tour.status == "REGISTRATION" && isCreatorOrAdmin && standings.size >= 2) {
                                Button(
                                    onClick = { onStartTournament(tour, standings) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent, contentColor = ObsidianBg),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("start_tournament_button")
                                ) {
                                    Text("Rozpocznij turniej (${standings.size})", fontWeight = FontWeight.Bold)
                                }
                            }
                            if (tour.status == "ACTIVE" && (isCreatorOrAdmin || isMember)) {
                                val allDone = pairings.isNotEmpty() &&
                                    pairings.filter { it.round == tour.currentRound }.all { it.status == "FINISHED" }
                                val allRoundRobinDone = tour.format == "ROUND_ROBIN" && pairings.isNotEmpty() &&
                                    pairings.all { it.status == "FINISHED" }
                                if ((tour.format == "KNOCKOUT" && allDone) || allRoundRobinDone) {
                                    Button(
                                        onClick = { onAdvanceOrFinish(tour, standings, pairings) },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            if (tour.format == "ROUND_ROBIN") "Zakończ i wyłoń zwycięzcę" else "Następna runda / Finał",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Standings
                    item {
                        Text("Tabela wyników", style = MaterialTheme.typography.titleMedium, color = BrassGold)
                    }
                    items(standings, key = { it.userId }) { st ->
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    PlayerAvatar(avatarKey = st.avatarKey, size = 36.dp)
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(st.nickname, style = MaterialTheme.typography.titleSmall)
                                            RankBadge(rank = ChessRank.fromCode(st.rankSnapshot))
                                        }
                                        Text(
                                            text = "${st.wins}W ${st.draws}R ${st.losses}P" + if (st.eliminated) " · Odpadł" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "${st.formattedPoints()} pkt",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = BrassGold
                                )
                            }
                        }
                    }

                    // Pairings
                    if (pairings.isNotEmpty()) {
                        item {
                            Text("Pary i partie", style = MaterialTheme.typography.titleMedium, color = BrassGold)
                        }
                        items(pairings, key = { it.id }) { pairing ->
                            val isPlayer = currentUserId in pairing.participantUids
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
                                            text = "Runda ${pairing.round}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrassGold
                                        )
                                        Text(
                                            text = "${pairing.whiteName} vs ${pairing.blackName}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        val resLabel = when (pairing.result) {
                                            "WHITE_WIN" -> "1 : 0 (${pairing.whiteName})"
                                            "BLACK_WIN" -> "0 : 1 (${pairing.blackName})"
                                            "DRAW" -> "½ : ½ (Remis)"
                                            else -> if (pairing.status == "IN_PROGRESS") "Partia w toku" else "Oczekuje na rozegranie"
                                        }
                                        Text(
                                            text = resLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    when {
                                        pairing.status == "PENDING" && isPlayer -> {
                                            Button(
                                                onClick = { onLaunchPairingMatch(tour, pairing, standings) },
                                                colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Graj")
                                            }
                                        }
                                        !pairing.matchId.isNullOrBlank() -> {
                                            OutlinedButton(onClick = { onOpenMatch(pairing.matchId) }) {
                                                Text(if (pairing.status == "FINISHED") "Zobacz" else "Otwórz")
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
    }
}

@Composable
private fun CreateTournamentDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, format: String, timeMinutes: Long, maxPlayers: Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var format by remember { mutableStateOf("ROUND_ROBIN") }
    var timeMinutes by remember { mutableLongStateOf(5L) }
    var maxPlayers by remember { mutableLongStateOf(8L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Utwórz turniej", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Nazwa turnieju") },
                    placeholder = { Text("Np. Puchar Znajomych") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tournament_name_input")
                )

                Text("Format:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = format == "ROUND_ROBIN",
                        onClick = { format = "ROUND_ROBIN" },
                        label = { Text("Kołowy") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                    )
                    FilterChip(
                        selected = format == "KNOCKOUT",
                        onClick = { format = "KNOCKOUT" },
                        label = { Text("Pucharowy") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                    )
                }

                Text("Maks. graczy:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4L, 6L, 8L, 16L).forEach { count ->
                        FilterChip(
                            selected = maxPlayers == count,
                            onClick = { maxPlayers = count },
                            label = { Text("$count") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                        )
                    }
                }

                Text("Czas partii:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1L to "1m", 3L to "3m", 10L to "10m", 0L to "Brak").forEach { (m, label) ->
                        FilterChip(
                            selected = timeMinutes == m,
                            onClick = { timeMinutes = m },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrassGold, selectedLabelColor = ObsidianBg)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, format, timeMinutes, maxPlayers) },
                enabled = name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                modifier = Modifier.testTag("confirm_create_tournament_button")
            ) {
                Text("Utwórz", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Anuluj") }
        }
    )
}
