package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chess.ChessPosition
import com.example.chess.PieceColor
import com.example.data.ChessClubRepository
import com.example.data.UiState
import com.example.ui.ClubTab
import com.example.ui.ClubViewModel
import com.example.ui.MatchAnalysisUiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.ActiveMatchScreen
import com.example.ui.screens.BotMatchScreen
import com.example.ui.screens.DevConsoleScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LobbyPlayScreen
import com.example.ui.screens.LocalPassPlayScreen
import com.example.ui.screens.MatchAnalysisScreen
import com.example.ui.screens.ProfileCustomizeScreen
import com.example.ui.screens.PuzzleScreen
import com.example.ui.screens.TournamentDetailScreen
import com.example.ui.screens.TournamentsScreen
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.SzachyKlubTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SzachyKlubTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedClubRoot(
                currentUser = user,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedClubRoot(
    currentUser: FirebaseUser,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ClubViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                ClubViewModel(ChessClubRepository(db), currentUser)
            }
        }
    )

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedTimeCategory by viewModel.selectedTimeCategory.collectAsStateWithLifecycle()
    val myProfileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboard.collectAsStateWithLifecycle()
    val openMatchesState by viewModel.openMatches.collectAsStateWithLifecycle()
    val myMatchesState by viewModel.myMatches.collectAsStateWithLifecycle()
    val tournamentsState by viewModel.tournaments.collectAsStateWithLifecycle()
    val irlLogsState by viewModel.irlLogs.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val adminUids by viewModel.adminUids.collectAsStateWithLifecycle()

    val activeMatchId by viewModel.activeMatchId.collectAsStateWithLifecycle()
    val activeMatchState by viewModel.activeMatch.collectAsStateWithLifecycle()
    val activeMatchChat by viewModel.activeMatchChat.collectAsStateWithLifecycle()
    val activeTournamentId by viewModel.activeTournamentId.collectAsStateWithLifecycle()
    val activeTournamentState by viewModel.activeTournament.collectAsStateWithLifecycle()
    val activeStandingsState by viewModel.activeTournamentStandings.collectAsStateWithLifecycle()
    val activePairingsState by viewModel.activeTournamentPairings.collectAsStateWithLifecycle()

    val showDevConsole by viewModel.showDevConsole.collectAsStateWithLifecycle()
    val showLocalPassPlay by viewModel.showLocalPassPlay.collectAsStateWithLifecycle()
    val localBoard by viewModel.localBoard.collectAsStateWithLifecycle()
    val showBotMatch by viewModel.showBotMatch.collectAsStateWithLifecycle()
    val botMatch by viewModel.botMatch.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val showPuzzles by viewModel.showPuzzles.collectAsStateWithLifecycle()
    val puzzleSession by viewModel.puzzleSession.collectAsStateWithLifecycle()

    val myProfile = (myProfileState as? UiState.Success)?.data
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (myProfile?.banned == true) {
        BannedAccountScreen(
            reason = myProfile.banReason,
            onSignOut = {
                signOutUser(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = onSignedOut
                )
            }
        )
        return
    }

    // Secondary full-screen flows with BackHandler
    when {
        analysisState !is MatchAnalysisUiState.Closed -> {
            MatchAnalysisScreen(
                state = analysisState,
                myProfile = myProfile,
                onBack = viewModel::closeMatchAnalysis
            )
            return
        }
        activeMatchId != null -> {
            ActiveMatchScreen(
                matchState = activeMatchState,
                chatMessages = activeMatchChat,
                myProfile = myProfile,
                currentUserId = currentUser.uid,
                onBack = viewModel::closeMatch,
                onMoveSelected = viewModel::submitOnlineMove,
                onResign = viewModel::resignMatch,
                onOfferDraw = viewModel::offerDraw,
                onAcceptDraw = viewModel::acceptDraw,
                onDeclineDraw = viewModel::declineDraw,
                onCancelWaiting = viewModel::cancelWaitingMatch,
                onTimeout = viewModel::claimTimeout,
                onAnalyzeMatch = { match ->
                    viewModel.openMatchAnalysis(
                        title = "${match.whiteName} vs ${match.blackName}",
                        movesSan = match.moves,
                        whiteName = match.whiteName.ifBlank { "Białe" },
                        blackName = match.blackName.ifBlank { "Czarne" },
                        initialFen = ChessPosition.INITIAL_FEN,
                        flipped = match.blackId == currentUser.uid
                    )
                },
                onRematch = viewModel::rematchOnlineMatch,
                onSendChat = viewModel::sendMatchChat
            )
            return
        }
        showPuzzles -> {
            PuzzleScreen(
                session = puzzleSession,
                myProfile = myProfile,
                onBack = viewModel::closePuzzles,
                onMoveSelected = viewModel::makePuzzleMove,
                onRevealHint = viewModel::revealPuzzleHint,
                onResetPuzzle = { viewModel.selectPuzzle(puzzleSession.puzzleIndex) },
                onNextPuzzle = viewModel::nextPuzzle
            )
            return
        }
        showBotMatch -> {
            BotMatchScreen(
                botState = botMatch,
                myProfile = myProfile,
                onBack = viewModel::closeBotMatch,
                onMoveSelected = viewModel::makePlayerBotMove,
                onUndo = viewModel::undoBotMove,
                onFlip = viewModel::flipBotBoard,
                onReset = viewModel::resetBotMatch,
                onResign = viewModel::resignBotMatch,
                onAnalyzeMatch = {
                    val whiteName = if (botMatch.playerColor == PieceColor.WHITE) (myProfile?.nickname ?: "Ty") else botMatch.difficulty.botName
                    val blackName = if (botMatch.playerColor == PieceColor.BLACK) (myProfile?.nickname ?: "Ty") else botMatch.difficulty.botName
                    viewModel.openMatchAnalysis(
                        title = "Partia z ${botMatch.difficulty.botName}",
                        movesSan = botMatch.moves,
                        whiteName = whiteName,
                        blackName = blackName,
                        flipped = botMatch.flipped
                    )
                }
            )
            return
        }
        showLocalPassPlay -> {
            LocalPassPlayScreen(
                localBoard = localBoard,
                myProfile = myProfile,
                onBack = viewModel::closeLocalPassPlay,
                onMoveSelected = viewModel::makeLocalMove,
                onUndo = viewModel::undoLocalMove,
                onToggleLiveAnalysis = viewModel::toggleIrlLiveAnalysis,
                onOpenFullAnalysis = {
                    viewModel.openMatchAnalysis(
                        title = "Szachy IRL",
                        movesSan = localBoard.moves,
                        whiteName = "Białe (IRL)",
                        blackName = "Czarne (IRL)",
                        flipped = localBoard.flipped
                    )
                },
                onFlip = viewModel::flipLocalBoard,
                onReset = viewModel::resetLocalBoard
            )
            return
        }
        showDevConsole && isAdmin -> {
            DevConsoleScreen(
                currentUserId = currentUser.uid,
                leaderboardState = leaderboardState,
                irlLogsState = irlLogsState,
                openMatchesState = openMatchesState,
                adminUids = adminUids,
                onBack = viewModel::closeDevConsole,
                onRecordIrlMatch = viewModel::adminRecordIrlMatch,
                onSetPlayerEloAndRank = viewModel::adminSetPlayerEloAndRank,
                onGrantCoAdmin = viewModel::adminGrantCoAdmin,
                onRevokeCoAdmin = viewModel::adminRevokeCoAdmin,
                onSetPlayerBan = viewModel::adminSetPlayerBan,
                onUpdatePlayerNickname = viewModel::adminUpdatePlayerNickname,
                onResetPlayerStats = viewModel::adminResetPlayerStats,
                onCancelOpenMatch = viewModel::adminCancelOpenMatch
            )
            return
        }
        activeTournamentId != null -> {
            TournamentDetailScreen(
                tournamentState = activeTournamentState,
                standingsState = activeStandingsState,
                pairingsState = activePairingsState,
                currentUserId = currentUser.uid,
                isAdmin = isAdmin,
                onBack = viewModel::closeTournament,
                onJoin = viewModel::joinTournament,
                onStartTournament = viewModel::startTournament,
                onLaunchPairingMatch = viewModel::launchTournamentMatch,
                onOpenMatch = viewModel::openMatch,
                onAdvanceOrFinish = viewModel::advanceOrFinishTournament
            )
            return
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = ObsidianBg,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        ClubTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BrassGold,
                                    selectedTextColor = BrassGold,
                                    indicatorColor = ObsidianSurfaceHigh
                                ),
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        ClubTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BrassGold,
                                    selectedTextColor = BrassGold,
                                    indicatorColor = ObsidianSurfaceHigh
                                ),
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                when (selectedTab) {
                    ClubTab.PLAY -> LobbyPlayScreen(
                        myProfileState = myProfileState,
                        openMatchesState = openMatchesState,
                        myMatchesState = myMatchesState,
                        currentUserId = currentUser.uid,
                        isAdmin = isAdmin,
                        selectedTimeCategory = selectedTimeCategory,
                        onSelectTimeCategory = viewModel::selectTimeCategory,
                        onCreateMatch = viewModel::createOnlineMatch,
                        onQuickMatchByElo = viewModel::quickPlayByElo,
                        onJoinByCode = viewModel::joinMatchByCode,
                        onJoinOpenMatch = viewModel::joinOpenMatch,
                        onDeclineChallenge = viewModel::declineChallenge,
                        onOpenMatch = viewModel::openMatch,
                        onOpenLocalBoard = viewModel::openLocalPassPlay,
                        onOpenPuzzles = viewModel::openPuzzles,
                        onStartBotMatch = viewModel::startBotMatch,
                        onOpenDevConsole = viewModel::openDevConsole
                    )
                    ClubTab.TOURNAMENTS -> TournamentsScreen(
                        tournamentsState = tournamentsState,
                        currentUserId = currentUser.uid,
                        isAdmin = isAdmin,
                        onCreateTournament = viewModel::createTournament,
                        onJoinTournament = viewModel::joinTournament,
                        onJoinByCode = viewModel::joinTournamentByCode,
                        onOpenTournament = viewModel::openTournament
                    )
                    ClubTab.LEADERBOARD -> LeaderboardScreen(
                        leaderboardState = leaderboardState,
                        currentUserId = currentUser.uid,
                        onChallengePlayer = viewModel::challengePlayer
                    )
                    ClubTab.PROFILE -> ProfileCustomizeScreen(
                        myProfileState = myProfileState,
                        myMatchesState = myMatchesState,
                        userEmail = currentUser.email,
                        currentUserId = currentUser.uid,
                        isAdmin = isAdmin,
                        onSaveProfile = viewModel::updateProfile,
                        onSaveCustomization = viewModel::updateCustomization,
                        onAnalyzeMatch = { match ->
                            viewModel.openMatchAnalysis(
                                title = "${match.whiteName} vs ${match.blackName}",
                                movesSan = match.moves,
                                whiteName = match.whiteName.ifBlank { "Białe" },
                                blackName = match.blackName.ifBlank { "Czarne" },
                                initialFen = ChessPosition.INITIAL_FEN,
                                flipped = match.blackId == currentUser.uid
                            )
                        },
                        onRematchMatch = viewModel::rematchOnlineMatch,
                        onOpenDevConsole = viewModel::openDevConsole,
                        onSignOut = {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BannedAccountScreen(
    reason: String?,
    onSignOut: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .border(1.dp, CrimsonAlert, RoundedCornerShape(22.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .background(CrimsonContainer, RoundedCornerShape(18.dp))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Block,
                        contentDescription = null,
                        tint = CrimsonAlert,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    text = "Konto zablokowane",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CrimsonAlert
                )
                Text(
                    text = reason?.takeIf { it.isNotBlank() }
                        ?: "Twoje konto zostało zablokowane przez administratora klubu Szachy FSB.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("banned_sign_out_button")
                ) {
                    Text("Wyloguj się", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private fun tabIcon(tab: ClubTab, selected: Boolean) = when (tab) {
    ClubTab.PLAY -> if (selected) Icons.Filled.SportsEsports else Icons.Outlined.SportsEsports
    ClubTab.TOURNAMENTS -> if (selected) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents
    ClubTab.LEADERBOARD -> if (selected) Icons.Filled.Leaderboard else Icons.Outlined.Leaderboard
    ClubTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
}
