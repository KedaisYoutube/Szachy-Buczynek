package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chess.BoardEvaluation
import com.example.chess.BotDifficulty
import com.example.chess.ChessBotEngine
import com.example.chess.ChessMove
import com.example.chess.ChessPosition
import com.example.chess.ChessPuzzle
import com.example.chess.ChessPuzzles
import com.example.chess.GameAnalysisSummary
import com.example.chess.MoveAnalysisResult
import com.example.chess.PieceColor
import com.example.data.ChessClubRepository
import com.example.data.ChessMatch
import com.example.data.ChessRank
import com.example.data.IrlLog
import com.example.data.MatchChatMessage
import com.example.data.Tournament
import com.example.data.TournamentPairing
import com.example.data.TournamentStanding
import com.example.data.TimeCategory
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ClubTab(val label: String) {
    PLAY("Graj"),
    TOURNAMENTS("Turnieje"),
    LEADERBOARD("Tabela"),
    PROFILE("Profil")
}

data class LocalBoardState(
    val position: ChessPosition = ChessPosition.fromFen(ChessPosition.INITIAL_FEN),
    val moves: List<String> = emptyList(),
    val history: List<Triple<ChessPosition, String, String>> = emptyList(),
    val lastMoveUci: String = "",
    val flipped: Boolean = false,
    val statusText: String? = null,
    val liveAnalysisEnabled: Boolean = true,
    val isAnalyzing: Boolean = false,
    val liveEvalWhiteCp: Int = 0,
    val liveMateInMoves: Int? = null,
    val suggestedBestSan: String? = null,
    val lastMoveAnalysis: MoveAnalysisResult? = null
)

sealed interface MatchAnalysisUiState {
    data object Closed : MatchAnalysisUiState
    data class Loading(val title: String) : MatchAnalysisUiState
    data class Ready(
        val title: String,
        val initialFen: String,
        val summary: GameAnalysisSummary,
        val flipped: Boolean = false
    ) : MatchAnalysisUiState
}

data class BotMatchState(
    val difficulty: BotDifficulty = BotDifficulty.MEDIUM,
    val playerColor: PieceColor = PieceColor.WHITE,
    val position: ChessPosition = ChessPosition.fromFen(ChessPosition.INITIAL_FEN),
    val history: List<Triple<ChessPosition, String, String>> = emptyList(), // (prevPos, san, prevLastUci)
    val moves: List<String> = emptyList(),
    val lastMoveUci: String = "",
    val flipped: Boolean = false,
    val isBotThinking: Boolean = false,
    val isFinished: Boolean = false,
    val playerWon: Boolean? = null, // true = win, false = loss, null = draw/ongoing
    val outcomeTitle: String? = null,
    val outcomeSubtitle: String? = null
)

data class PuzzleSessionState(
    val puzzleIndex: Int = 0,
    val puzzle: ChessPuzzle = ChessPuzzles.all.first(),
    val position: ChessPosition = ChessPosition.fromFen(ChessPuzzles.all.first().fen),
    val plyIndex: Int = 0,
    val lastMoveUci: String = "",
    val hintRevealed: Boolean = false,
    val isSolved: Boolean = false,
    val feedbackText: String? = null,
    val isErrorFeedback: Boolean = false,
    val sessionStreak: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class ClubViewModel(
    private val repository: ChessClubRepository,
    private val currentUser: FirebaseUser
) : ViewModel() {

    val currentUserId: String = currentUser.uid

    private val _selectedTab = MutableStateFlow(ClubTab.PLAY)
    val selectedTab: StateFlow<ClubTab> = _selectedTab.asStateFlow()

    private val _selectedTimeCategory = MutableStateFlow(TimeCategory.BLITZ)
    val selectedTimeCategory: StateFlow<TimeCategory> = _selectedTimeCategory.asStateFlow()

    private val _activeMatchId = MutableStateFlow<String?>(null)
    val activeMatchId: StateFlow<String?> = _activeMatchId.asStateFlow()

    private val _activeTournamentId = MutableStateFlow<String?>(null)
    val activeTournamentId: StateFlow<String?> = _activeTournamentId.asStateFlow()

    private val _showDevConsole = MutableStateFlow(false)
    val showDevConsole: StateFlow<Boolean> = _showDevConsole.asStateFlow()

    private val _showLocalPassPlay = MutableStateFlow(false)
    val showLocalPassPlay: StateFlow<Boolean> = _showLocalPassPlay.asStateFlow()

    private val _localBoard = MutableStateFlow(LocalBoardState())
    val localBoard: StateFlow<LocalBoardState> = _localBoard.asStateFlow()

    private val _showBotMatch = MutableStateFlow(false)
    val showBotMatch: StateFlow<Boolean> = _showBotMatch.asStateFlow()

    private val _botMatch = MutableStateFlow(BotMatchState())
    val botMatch: StateFlow<BotMatchState> = _botMatch.asStateFlow()

    private val _analysisState = MutableStateFlow<MatchAnalysisUiState>(MatchAnalysisUiState.Closed)
    val analysisState: StateFlow<MatchAnalysisUiState> = _analysisState.asStateFlow()

    private val _showPuzzles = MutableStateFlow(false)
    val showPuzzles: StateFlow<Boolean> = _showPuzzles.asStateFlow()

    private val _puzzleSession = MutableStateFlow(PuzzleSessionState())
    val puzzleSession: StateFlow<PuzzleSessionState> = _puzzleSession.asStateFlow()

    private var botMoveJob: Job? = null
    private var irlAnalysisJob: Job? = null
    private var gameAnalysisJob: Job? = null

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val isAdmin: StateFlow<Boolean> = repository.observeIsAdmin(currentUser)
        .catch { emit(false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val adminUids: StateFlow<Set<String>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptySet())
            else repository.observeAdminUids().catch { emit(emptySet()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val myProfile: StateFlow<UiState<UserProfile?>> = repository.observeMyProfile(currentUserId)
        .toUiState("Błąd ładowania profilu")

    val leaderboard: StateFlow<UiState<List<UserProfile>>> = repository.observeLeaderboard()
        .toUiState("Błąd ładowania tabeli graczy")

    val openMatches: StateFlow<UiState<List<ChessMatch>>> = repository.observeOpenMatches()
        .toUiState("Błąd ładowania otwartych stołów")

    val myMatches: StateFlow<UiState<List<ChessMatch>>> = repository.observeMyMatches(currentUserId)
        .toUiState("Błąd ładowania Twoich partii")

    val tournaments: StateFlow<UiState<List<Tournament>>> = repository.observeTournaments()
        .toUiState("Błąd ładowania turniejów")

    val irlLogs: StateFlow<UiState<List<IrlLog>>> = repository.observeIrlLogs()
        .toUiState("Błąd ładowania historii IRL")

    val activeMatch: StateFlow<UiState<ChessMatch?>> = _activeMatchId
        .flatMapLatest { matchId ->
            if (matchId.isNullOrBlank()) flowOf(UiState.Success(null))
            else repository.observeMatch(matchId)
                .map<ChessMatch?, UiState<ChessMatch?>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Błąd wczytywania partii"))) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeMatchChat: StateFlow<List<MatchChatMessage>> = _activeMatchId
        .flatMapLatest { matchId ->
            if (matchId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMatchChat(matchId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeTournament: StateFlow<UiState<Tournament?>> = _activeTournamentId
        .flatMapLatest { tid ->
            if (tid.isNullOrBlank()) flowOf(UiState.Success(null))
            else repository.observeTournament(tid)
                .map<Tournament?, UiState<Tournament?>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Błąd wczytywania turnieju"))) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeTournamentStandings: StateFlow<UiState<List<TournamentStanding>>> = _activeTournamentId
        .flatMapLatest { tid ->
            if (tid.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeTournamentStandings(tid)
                .map<List<TournamentStanding>, UiState<List<TournamentStanding>>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Błąd tabeli turniejowej"))) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeTournamentPairings: StateFlow<UiState<List<TournamentPairing>>> = _activeTournamentId
        .flatMapLatest { tid ->
            if (tid.isNullOrBlank()) flowOf(UiState.Success(emptyList()))
            else repository.observeTournamentPairings(tid)
                .map<List<TournamentPairing>, UiState<List<TournamentPairing>>> { UiState.Success(it) }
                .catch { emit(UiState.Error(unwrapFirestoreMessage(it, "Błąd parowań"))) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUser).onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Nie udało się utworzyć profilu.")
            }
        }
    }

    fun selectTab(tab: ClubTab) {
        _selectedTab.value = tab
    }

    fun selectTimeCategory(category: TimeCategory) {
        _selectedTimeCategory.value = category
    }

    fun openMatch(matchId: String) {
        _activeMatchId.value = matchId
    }

    fun closeMatch() {
        _activeMatchId.value = null
    }

    fun openTournament(tournamentId: String) {
        _activeTournamentId.value = tournamentId
    }

    fun closeTournament() {
        _activeTournamentId.value = null
    }

    fun openDevConsole() {
        _showDevConsole.value = true
    }

    fun closeDevConsole() {
        _showDevConsole.value = false
    }

    fun openLocalPassPlay() {
        irlAnalysisJob?.cancel()
        _localBoard.value = LocalBoardState()
        _showLocalPassPlay.value = true
    }

    fun closeLocalPassPlay() {
        irlAnalysisJob?.cancel()
        _showLocalPassPlay.value = false
    }

    fun makeLocalMove(move: ChessMove) {
        val current = _localBoard.value
        val prevPosition = current.position
        val prevLastUci = current.lastMoveUci
        val plyIndex = current.moves.size
        val (nextPos, san) = prevPosition.makeMoveWithSan(move)
        val eval = nextPos.evaluate()
        val status = when (eval) {
            BoardEvaluation.CHECKMATE -> if (nextPos.turn == PieceColor.BLACK) "Mat! Białe wygrywają" else "Mat! Czarne wygrywają"
            BoardEvaluation.STALEMATE -> "Pat — remis"
            BoardEvaluation.INSUFFICIENT_MATERIAL -> "Remis (brak materiału)"
            BoardEvaluation.FIFTY_MOVE_RULE -> "Remis (zasada 50 posunięć)"
            BoardEvaluation.CHECK -> "Szach!"
            BoardEvaluation.IN_PROGRESS -> null
        }
        _localBoard.value = current.copy(
            position = nextPos,
            moves = current.moves + san,
            history = current.history + Triple(prevPosition, san, prevLastUci),
            lastMoveUci = move.toUci(),
            statusText = status,
            isAnalyzing = current.liveAnalysisEnabled
        )
        if (current.liveAnalysisEnabled) {
            runIrlLiveAnalysis(prevPosition, move, nextPos, plyIndex)
        }
    }

    fun undoLocalMove() {
        irlAnalysisJob?.cancel()
        val current = _localBoard.value
        if (current.history.isEmpty()) return
        val last = current.history.last()
        val restoredPos = last.first
        val restoredEval = restoredPos.evaluate()
        val status = when (restoredEval) {
            BoardEvaluation.CHECK -> "Szach!"
            else -> null
        }
        _localBoard.value = current.copy(
            position = restoredPos,
            history = current.history.dropLast(1),
            moves = current.moves.dropLast(1),
            lastMoveUci = last.third,
            statusText = status,
            lastMoveAnalysis = null,
            suggestedBestSan = null,
            isAnalyzing = current.liveAnalysisEnabled
        )
        if (current.liveAnalysisEnabled) {
            irlAnalysisJob = viewModelScope.launch {
                val posEval = withContext(Dispatchers.Default) {
                    ChessBotEngine.evaluatePosition(restoredPos, depth = 2)
                }
                val latest = _localBoard.value
                if (latest.position == restoredPos) {
                    _localBoard.value = latest.copy(
                        isAnalyzing = false,
                        liveEvalWhiteCp = posEval.whiteCp,
                        liveMateInMoves = posEval.mateInMoves,
                        suggestedBestSan = posEval.bestMoveSan
                    )
                }
            }
        }
    }

    fun toggleIrlLiveAnalysis() {
        val current = _localBoard.value
        val nextEnabled = !current.liveAnalysisEnabled
        _localBoard.value = current.copy(
            liveAnalysisEnabled = nextEnabled,
            isAnalyzing = nextEnabled
        )
        if (!nextEnabled) {
            irlAnalysisJob?.cancel()
            return
        }
        irlAnalysisJob = viewModelScope.launch {
            val posEval = withContext(Dispatchers.Default) {
                ChessBotEngine.evaluatePosition(current.position, depth = 2)
            }
            val latest = _localBoard.value
            if (latest.position == current.position && latest.liveAnalysisEnabled) {
                _localBoard.value = latest.copy(
                    isAnalyzing = false,
                    liveEvalWhiteCp = posEval.whiteCp,
                    liveMateInMoves = posEval.mateInMoves,
                    suggestedBestSan = posEval.bestMoveSan
                )
            }
        }
    }

    private fun runIrlLiveAnalysis(
        before: ChessPosition,
        played: ChessMove,
        after: ChessPosition,
        plyIndex: Int
    ) {
        irlAnalysisJob?.cancel()
        irlAnalysisJob = viewModelScope.launch {
            val (moveAnalysis, nextEval) = withContext(Dispatchers.Default) {
                val analysis = ChessBotEngine.analyzePlayedMove(
                    before = before,
                    played = played,
                    plyIndex = plyIndex,
                    depth = 2
                )
                val nextBest = if (after.legalMoves().isNotEmpty()) {
                    ChessBotEngine.evaluatePosition(after, depth = 2)
                } else {
                    null
                }
                analysis to nextBest
            }
            val latest = _localBoard.value
            if (latest.position == after && latest.liveAnalysisEnabled) {
                _localBoard.value = latest.copy(
                    isAnalyzing = false,
                    liveEvalWhiteCp = nextEval?.whiteCp ?: moveAnalysis.evalAfterWhiteCp,
                    liveMateInMoves = nextEval?.mateInMoves ?: moveAnalysis.mateInMovesAfter,
                    suggestedBestSan = nextEval?.bestMoveSan,
                    lastMoveAnalysis = moveAnalysis
                )
            }
        }
    }

    fun resetLocalBoard() {
        irlAnalysisJob?.cancel()
        _localBoard.value = LocalBoardState(
            flipped = _localBoard.value.flipped,
            liveAnalysisEnabled = _localBoard.value.liveAnalysisEnabled
        )
    }

    fun flipLocalBoard() {
        _localBoard.value = _localBoard.value.copy(flipped = !_localBoard.value.flipped)
    }

    // --- Full Game Engine Analysis ---

    fun openMatchAnalysis(
        title: String,
        movesSan: List<String>,
        whiteName: String,
        blackName: String,
        initialFen: String = ChessPosition.INITIAL_FEN,
        flipped: Boolean = false
    ) {
        if (movesSan.isEmpty()) {
            _snackbarEvents.tryEmit("Brak ruchów do analizy.")
            return
        }
        gameAnalysisJob?.cancel()
        _analysisState.value = MatchAnalysisUiState.Loading(title)
        gameAnalysisJob = viewModelScope.launch {
            val summary = withContext(Dispatchers.Default) {
                ChessBotEngine.analyzeGameSanSequence(
                    movesSan = movesSan,
                    whiteName = whiteName,
                    blackName = blackName,
                    initialFen = initialFen,
                    depth = 2
                )
            }
            _analysisState.value = MatchAnalysisUiState.Ready(
                title = title,
                initialFen = initialFen,
                summary = summary,
                flipped = flipped
            )
        }
    }

    fun closeMatchAnalysis() {
        gameAnalysisJob?.cancel()
        _analysisState.value = MatchAnalysisUiState.Closed
    }

    // --- Bot Match (Single-Player Training vs AI) ---

    fun startBotMatch(difficulty: BotDifficulty, playAsWhite: Boolean) {
        botMoveJob?.cancel()
        val color = if (playAsWhite) PieceColor.WHITE else PieceColor.BLACK
        _botMatch.value = BotMatchState(
            difficulty = difficulty,
            playerColor = color,
            flipped = !playAsWhite
        )
        _showBotMatch.value = true
        if (!playAsWhite) {
            triggerBotMove()
        }
    }

    fun closeBotMatch() {
        botMoveJob?.cancel()
        _showBotMatch.value = false
    }

    fun flipBotBoard() {
        _botMatch.value = _botMatch.value.copy(flipped = !_botMatch.value.flipped)
    }

    fun resetBotMatch() {
        val current = _botMatch.value
        startBotMatch(current.difficulty, current.playerColor == PieceColor.WHITE)
    }

    fun makePlayerBotMove(move: ChessMove) {
        val current = _botMatch.value
        if (current.isFinished || current.isBotThinking) return
        if (current.position.turn != current.playerColor) return

        val (nextPos, san) = current.position.makeMoveWithSan(move)
        val updated = applyBotPositionTransition(
            base = current,
            prevPosition = current.position,
            nextPos = nextPos,
            san = san,
            uci = move.toUci()
        )
        _botMatch.value = updated
        if (!updated.isFinished) {
            triggerBotMove()
        }
    }

    fun undoBotMove() {
        botMoveJob?.cancel()
        val current = _botMatch.value
        if (current.history.isEmpty()) return

        // Undo back until it's the human player's turn (usually 2 plies: bot + player)
        var hist = current.history
        var moves = current.moves
        var targetPos = current.position
        var lastUci = current.lastMoveUci

        val stepsToPop = if (hist.size >= 2 && targetPos.turn == current.playerColor) 2 else 1
        repeat(stepsToPop.coerceAtMost(hist.size)) {
            val popped = hist.last()
            targetPos = popped.first
            lastUci = popped.third
            hist = hist.dropLast(1)
            moves = moves.dropLast(1)
        }

        _botMatch.value = current.copy(
            position = targetPos,
            history = hist,
            moves = moves,
            lastMoveUci = lastUci,
            isBotThinking = false,
            isFinished = false,
            playerWon = null,
            outcomeTitle = null,
            outcomeSubtitle = null
        )

        if (targetPos.turn != current.playerColor) {
            triggerBotMove()
        }
    }

    fun resignBotMatch() {
        botMoveJob?.cancel()
        val current = _botMatch.value
        if (current.isFinished) return
        _botMatch.value = current.copy(
            isBotThinking = false,
            isFinished = true,
            playerWon = false,
            outcomeTitle = "Poddano partię",
            outcomeSubtitle = "Wygrywa ${current.difficulty.botName} (trening — bez zmiany Elo)"
        )
    }

    private fun triggerBotMove() {
        botMoveJob?.cancel()
        val snapshot = _botMatch.value
        if (snapshot.isFinished || snapshot.position.turn == snapshot.playerColor) return

        _botMatch.value = snapshot.copy(isBotThinking = true)
        botMoveJob = viewModelScope.launch {
            delay(320L)
            val chosen = withContext(Dispatchers.Default) {
                ChessBotEngine.chooseBestMove(snapshot.position, snapshot.difficulty)
            }
            val latest = _botMatch.value
            if (!_showBotMatch.value || latest.isFinished || latest.position != snapshot.position) {
                return@launch
            }
            if (chosen == null) {
                _botMatch.value = latest.copy(isBotThinking = false)
                return@launch
            }
            val (nextPos, san) = latest.position.makeMoveWithSan(chosen)
            val updated = applyBotPositionTransition(
                base = latest.copy(isBotThinking = false),
                prevPosition = latest.position,
                nextPos = nextPos,
                san = san,
                uci = chosen.toUci()
            )
            _botMatch.value = updated
        }
    }

    private fun applyBotPositionTransition(
        base: BotMatchState,
        prevPosition: ChessPosition,
        nextPos: ChessPosition,
        san: String,
        uci: String
    ): BotMatchState {
        val eval = nextPos.evaluate()
        return when (eval) {
            BoardEvaluation.CHECKMATE -> {
                val winnerColor = nextPos.turn.opposite()
                val didPlayerWin = winnerColor == base.playerColor
                base.copy(
                    position = nextPos,
                    history = base.history + Triple(prevPosition, san, base.lastMoveUci),
                    moves = base.moves + san,
                    lastMoveUci = uci,
                    isFinished = true,
                    playerWon = didPlayerWin,
                    outcomeTitle = if (didPlayerWin) "Szach-mat! Wygrałeś!" else "Szach-mat! ${base.difficulty.botName} wygrywa",
                    outcomeSubtitle = "Partia treningowa — Twoje klubowe Elo pozostaje bez zmian"
                )
            }
            BoardEvaluation.STALEMATE,
            BoardEvaluation.INSUFFICIENT_MATERIAL,
            BoardEvaluation.FIFTY_MOVE_RULE -> {
                val reason = when (eval) {
                    BoardEvaluation.STALEMATE -> "Pat"
                    BoardEvaluation.INSUFFICIENT_MATERIAL -> "Brak materiału do mata"
                    else -> "Zasada 50 posunięć"
                }
                base.copy(
                    position = nextPos,
                    history = base.history + Triple(prevPosition, san, base.lastMoveUci),
                    moves = base.moves + san,
                    lastMoveUci = uci,
                    isFinished = true,
                    playerWon = null,
                    outcomeTitle = "Remis! ($reason)",
                    outcomeSubtitle = "Partia treningowa — bez zmiany Elo"
                )
            }
            else -> base.copy(
                position = nextPos,
                history = base.history + Triple(prevPosition, san, base.lastMoveUci),
                moves = base.moves + san,
                lastMoveUci = uci
            )
        }
    }

    // --- Tactical Puzzles ---

    fun openPuzzles() {
        val profile = (myProfile.value as? UiState.Success)?.data
        val startIndex = ((profile?.puzzlesSolved ?: 0L).toInt()) % ChessPuzzles.all.size
        selectPuzzle(startIndex)
        _showPuzzles.value = true
    }

    fun closePuzzles() {
        _showPuzzles.value = false
    }

    fun selectPuzzle(index: Int) {
        val list = ChessPuzzles.all
        val safeIdx = ((index % list.size) + list.size) % list.size
        val p = list[safeIdx]
        _puzzleSession.value = _puzzleSession.value.copy(
            puzzleIndex = safeIdx,
            puzzle = p,
            position = ChessPosition.fromFen(p.fen),
            plyIndex = 0,
            lastMoveUci = "",
            hintRevealed = false,
            isSolved = false,
            feedbackText = null,
            isErrorFeedback = false
        )
    }

    fun nextPuzzle() {
        selectPuzzle(_puzzleSession.value.puzzleIndex + 1)
    }

    fun revealPuzzleHint() {
        _puzzleSession.value = _puzzleSession.value.copy(hintRevealed = true)
    }

    fun makePuzzleMove(move: ChessMove) {
        val state = _puzzleSession.value
        if (state.isSolved) return
        val expectedUci = state.puzzle.solutionUci.getOrNull(state.plyIndex) ?: return
        val (afterPlayer, _) = state.position.makeMoveWithSan(move)
        val isFinalPly = state.plyIndex == state.puzzle.solutionUci.lastIndex
        val matchesExpected = move.toUci() == expectedUci ||
            (isFinalPly && afterPlayer.evaluate() == BoardEvaluation.CHECKMATE)

        if (!matchesExpected) {
            _puzzleSession.value = state.copy(
                feedbackText = "To nie ten ruch — spróbuj ponownie!",
                isErrorFeedback = true,
                sessionStreak = 0
            )
            return
        }

        if (isFinalPly) {
            _puzzleSession.value = state.copy(
                position = afterPlayer,
                plyIndex = state.plyIndex + 1,
                lastMoveUci = move.toUci(),
                isSolved = true,
                feedbackText = "Brawo! Zagadka rozwiązana!",
                isErrorFeedback = false,
                sessionStreak = state.sessionStreak + 1
            )
            val currentSolved = (myProfile.value as? UiState.Success)?.data?.puzzlesSolved ?: 0L
            viewModelScope.launch {
                repository.recordPuzzleSolved(currentSolved)
            }
        } else {
            // Auto-play forced opponent reply
            val replyUci = state.puzzle.solutionUci[state.plyIndex + 1]
            val replyMove = afterPlayer.legalMoves().firstOrNull { it.toUci() == replyUci }
            if (replyMove == null) {
                _puzzleSession.value = state.copy(
                    position = afterPlayer,
                    plyIndex = state.plyIndex + 1,
                    lastMoveUci = move.toUci(),
                    isSolved = true,
                    feedbackText = "Brawo! Zagadka rozwiązana!",
                    isErrorFeedback = false,
                    sessionStreak = state.sessionStreak + 1
                )
                return
            }
            val (afterReply, _) = afterPlayer.makeMoveWithSan(replyMove)
            _puzzleSession.value = state.copy(
                position = afterReply,
                plyIndex = state.plyIndex + 2,
                lastMoveUci = replyMove.toUci(),
                feedbackText = "Dobry ruch! Znajdź dokończenie...",
                isErrorFeedback = false
            )
        }
    }

    // --- Online Matchmaking, Challenges & Rematch ---

    fun createOnlineMatch(
        playAsWhite: Boolean,
        timeMinutes: Long,
        incrementSeconds: Long = 0L,
        timeCategory: TimeCategory = TimeCategory.fromMinutes(timeMinutes)
    ) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.createMatch(
                creator = profile,
                playAsWhite = playAsWhite,
                timeControlMinutes = timeMinutes,
                incrementSeconds = incrementSeconds,
                timeCategory = timeCategory
            )
                .onSuccess { matchId -> _activeMatchId.value = matchId }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd tworzenia partii") }
        }
    }

    fun challengePlayer(
        target: UserProfile,
        playAsWhite: Boolean,
        timeMinutes: Long,
        incrementSeconds: Long = 0L,
        timeCategory: TimeCategory = TimeCategory.fromMinutes(timeMinutes)
    ) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        if (target.userId == profile.userId) return
        viewModelScope.launch {
            repository.createMatch(
                creator = profile,
                playAsWhite = playAsWhite,
                timeControlMinutes = timeMinutes,
                incrementSeconds = incrementSeconds,
                timeCategory = timeCategory,
                challengedUser = target
            ).onSuccess { matchId ->
                _selectedTab.value = ClubTab.PLAY
                _activeMatchId.value = matchId
                _snackbarEvents.tryEmit("Wysłano wyzwanie (${timeCategory.labelPl}) do ${target.nickname}!")
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd wysyłania wyzwania")
            }
        }
    }

    fun rematchOnlineMatch(oldMatch: ChessMatch) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        val existingWaitingRematch = (openMatches.value as? UiState.Success)?.data?.firstOrNull { candidate ->
            candidate.status == "WAITING" &&
                candidate.rematchFromId == oldMatch.id &&
                candidate.challengedUid == profile.userId &&
                profile.userId !in candidate.participantUids
        }
        if (existingWaitingRematch != null) {
            joinOpenMatch(existingWaitingRematch)
            return
        }

        val iWasWhite = oldMatch.whiteId == profile.userId
        val opponentId = if (iWasWhite) oldMatch.blackId else oldMatch.whiteId
        val opponentName = if (iWasWhite) oldMatch.blackName else oldMatch.whiteName
        val opponentElo = if (iWasWhite) oldMatch.blackElo else oldMatch.whiteElo
        val opponentRank = if (iWasWhite) oldMatch.blackRank else oldMatch.whiteRank
        if (opponentId.isBlank()) return

        val category = oldMatch.resolvedTimeCategory()
        val opponentStub = UserProfile(
            userId = opponentId,
            nickname = opponentName.ifBlank { "Rywal" },
            elo = opponentElo,
            bulletElo = opponentElo,
            blitzElo = opponentElo,
            rapidElo = opponentElo,
            rank = opponentRank
        )
        viewModelScope.launch {
            repository.createMatch(
                creator = profile,
                playAsWhite = !iWasWhite,
                timeControlMinutes = oldMatch.timeControlMinutes,
                incrementSeconds = oldMatch.incrementSeconds,
                timeCategory = category,
                challengedUser = opponentStub,
                rematchFromId = oldMatch.id
            ).onSuccess { matchId ->
                _activeMatchId.value = matchId
                _snackbarEvents.tryEmit("Wysłano zaproszenie na rewanż do ${opponentStub.nickname}!")
            }.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd tworzenia rewanżu")
            }
        }
    }

    fun declineChallenge(matchId: String) {
        viewModelScope.launch {
            repository.cancelWaitingMatch(matchId)
                .onSuccess { _snackbarEvents.tryEmit("Wyzwanie odrzucone.") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Nie udało się odrzucić wyzwania") }
        }
    }

    fun sendMatchChat(match: ChessMatch, text: String) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.sendMatchChat(match, profile, text)
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Nie udało się wysłać wiadomości") }
        }
    }

    fun quickPlayByElo(category: TimeCategory = _selectedTimeCategory.value) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        _selectedTimeCategory.value = category
        viewModelScope.launch {
            repository.findOrCreateEloMatchedGame(profile, category)
                .onSuccess { (matchId, joinedExisting) ->
                    _activeMatchId.value = matchId
                    val msg = if (joinedExisting) {
                        "Dopasowano rywala ${category.labelPl} (${category.shortSpec}) wg Elo!"
                    } else {
                        "Utworzono stół ${category.labelPl} (${category.shortSpec}) — oczekiwanie na rywala!"
                    }
                    _snackbarEvents.tryEmit(msg)
                }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd dobierania partii wg Elo") }
        }
    }

    fun joinMatchByCode(code: String) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.joinMatchByCode(code, profile)
                .onSuccess { matchId -> _activeMatchId.value = matchId }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Nie znaleziono partii") }
        }
    }

    fun joinOpenMatch(match: ChessMatch) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.joinMatch(match, profile)
                .onSuccess { matchId -> _activeMatchId.value = matchId }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Nie udało się dołączyć") }
        }
    }

    fun cancelWaitingMatch(matchId: String) {
        viewModelScope.launch {
            repository.cancelWaitingMatch(matchId)
                .onSuccess {
                    _activeMatchId.value = null
                    _snackbarEvents.tryEmit("Stół został zamknięty.")
                }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd zamykania stołu") }
        }
    }

    fun submitOnlineMove(
        match: ChessMatch,
        move: ChessMove,
        remainingWhiteMs: Long,
        remainingBlackMs: Long
    ) {
        val position = ChessPosition.fromFen(match.fen)
        val (nextPos, san) = position.makeMoveWithSan(move)
        val eval = nextPos.evaluate()
        val (termResult, termReason) = when (eval) {
            BoardEvaluation.CHECKMATE -> {
                val winner = if (nextPos.turn == PieceColor.BLACK) "WHITE_WIN" else "BLACK_WIN"
                winner to "CHECKMATE"
            }
            BoardEvaluation.STALEMATE -> "DRAW" to "STALEMATE"
            BoardEvaluation.INSUFFICIENT_MATERIAL -> "DRAW" to "INSUFFICIENT_MATERIAL"
            BoardEvaluation.FIFTY_MOVE_RULE -> "DRAW" to "FIFTY_MOVE"
            else -> null to null
        }

        val incMs = if (match.timeControlMinutes > 0L && match.incrementSeconds > 0L) {
            match.incrementSeconds * 1000L
        } else 0L
        val updatedWhiteMs = if (match.turn == "w") remainingWhiteMs + incMs else remainingWhiteMs
        val updatedBlackMs = if (match.turn == "b") remainingBlackMs + incMs else remainingBlackMs

        viewModelScope.launch {
            repository.submitMove(
                match = match,
                newFen = nextPos.toFen(),
                nextTurn = nextPos.turn.fenChar().toString(),
                sanMove = san,
                uciMove = move.toUci(),
                whiteTimeMs = updatedWhiteMs,
                blackTimeMs = updatedBlackMs,
                terminalResult = termResult,
                terminalReason = termReason
            ).onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Nie udało się wysłać ruchu.")
            }
        }
    }

    fun resignMatch(match: ChessMatch) {
        val result = if (match.whiteId == currentUserId) "BLACK_WIN" else "WHITE_WIN"
        viewModelScope.launch {
            repository.finishMatchAndSettleElo(
                match = match,
                result = result,
                reason = "RESIGN"
            ).onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd poddania partii")
            }
        }
    }

    fun claimTimeout(match: ChessMatch) {
        if (match.status != "ACTIVE" || match.timeControlMinutes <= 0L) return
        val result = if (match.turn == "w") "BLACK_WIN" else "WHITE_WIN"
        viewModelScope.launch {
            repository.finishMatchAndSettleElo(
                match = match,
                whiteTimeMs = if (match.turn == "w") 0L else match.whiteTimeMs,
                blackTimeMs = if (match.turn == "b") 0L else match.blackTimeMs,
                result = result,
                reason = "TIMEOUT"
            )
        }
    }

    fun offerDraw(matchId: String) {
        viewModelScope.launch {
            repository.offerDraw(matchId)
                .onSuccess { _snackbarEvents.tryEmit("Wysłano propozycję remisu.") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd propozycji remisu") }
        }
    }

    fun acceptDraw(match: ChessMatch) {
        viewModelScope.launch {
            repository.finishMatchAndSettleElo(
                match = match,
                result = "DRAW",
                reason = "DRAW_AGREED"
            ).onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd akceptacji remisu") }
        }
    }

    fun declineDraw(matchId: String) {
        viewModelScope.launch {
            repository.declineDraw(matchId)
        }
    }

    fun updateProfile(nickname: String, avatarKey: String, avatarBase64: String?) {
        viewModelScope.launch {
            repository.updateProfile(nickname, avatarKey, avatarBase64)
                .onSuccess { _snackbarEvents.tryEmit("Profil zaktualizowany!") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd zapisu profilu") }
        }
    }

    fun updateCustomization(boardTheme: String, pieceStyle: String) {
        viewModelScope.launch {
            repository.updateCustomization(boardTheme, pieceStyle)
                .onSuccess { _snackbarEvents.tryEmit("Zapisano wygląd planszy i figur!") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd zapisu wyglądu") }
        }
    }

    fun createTournament(name: String, format: String, timeMinutes: Long, maxPlayers: Long) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.createTournament(profile, name, format, timeMinutes, maxPlayers)
                .onSuccess { tid ->
                    _activeTournamentId.value = tid
                    _snackbarEvents.tryEmit("Turniej utworzony!")
                }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd tworzenia turnieju") }
        }
    }

    fun joinTournament(tournament: Tournament) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.joinTournament(tournament, profile)
                .onSuccess {
                    _activeTournamentId.value = tournament.id
                    _snackbarEvents.tryEmit("Dołączono do turnieju!")
                }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Nie udało się dołączyć") }
        }
    }

    fun joinTournamentByCode(code: String) {
        val profile = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.joinTournamentByCode(code, profile)
                .onSuccess { tid ->
                    _activeTournamentId.value = tid
                    _snackbarEvents.tryEmit("Dołączono do turnieju!")
                }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Nie znaleziono turnieju") }
        }
    }

    fun startTournament(tournament: Tournament, standings: List<TournamentStanding>) {
        viewModelScope.launch {
            repository.startTournament(tournament, standings)
                .onSuccess { _snackbarEvents.tryEmit("Turniej wystartował! Wygenerowano pary.") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Nie udało się rozpocząć") }
        }
    }

    fun launchTournamentMatch(
        tournament: Tournament,
        pairing: TournamentPairing,
        standings: List<TournamentStanding>
    ) {
        viewModelScope.launch {
            repository.launchTournamentMatch(tournament, pairing, standings)
                .onSuccess { matchId -> _activeMatchId.value = matchId }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Nie udało się otworzyć partii") }
        }
    }

    fun advanceOrFinishTournament(
        tournament: Tournament,
        standings: List<TournamentStanding>,
        pairings: List<TournamentPairing>
    ) {
        viewModelScope.launch {
            repository.advanceOrFinishTournament(tournament, standings, pairings)
                .onSuccess { _snackbarEvents.tryEmit("Turniej zaktualizowany!") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Nie udało się przejść dalej") }
        }
    }

    // --- Developer Console ---

    fun adminRecordIrlMatch(
        winner: UserProfile,
        loser: UserProfile,
        isDraw: Boolean,
        category: TimeCategory,
        note: String
    ) {
        val actor = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.adminRecordIrlMatch(actor, winner, loser, isDraw, category, note)
                .onSuccess {
                    val msg = if (isDraw) "Zapisano remis IRL (${category.labelPl}, 0 Elo)"
                    else "Zapisano wynik IRL (${category.labelPl}): ${winner.nickname} +9 Elo, ${loser.nickname} -6 Elo"
                    _snackbarEvents.tryEmit(msg)
                }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd zapisu IRL") }
        }
    }

    fun adminSetPlayerEloAndRank(
        target: UserProfile,
        newElo: Long,
        newBulletElo: Long,
        newBlitzElo: Long,
        newRapidElo: Long,
        manualRank: ChessRank?,
        note: String
    ) {
        val actor = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.adminSetPlayerEloAndRank(
                actor = actor,
                target = target,
                newElo = newElo,
                newBulletElo = newBulletElo,
                newBlitzElo = newBlitzElo,
                newRapidElo = newRapidElo,
                manualRank = manualRank,
                note = note
            )
                .onSuccess { _snackbarEvents.tryEmit("Zaktualizowano Elo/rangę dla ${target.nickname}!") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd aktualizacji gracza") }
        }
    }

    fun adminGrantCoAdmin(target: UserProfile) {
        val actor = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.adminGrantCoAdmin(actor, target)
                .onSuccess { _snackbarEvents.tryEmit("Nadano uprawnienia administratora graczowi ${target.nickname}.") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd nadawania uprawnień") }
        }
    }

    fun adminRevokeCoAdmin(target: UserProfile) {
        val actor = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.adminRevokeCoAdmin(actor, target)
                .onSuccess { _snackbarEvents.tryEmit("Odebrano uprawnienia administratora graczowi ${target.nickname}.") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd odbierania uprawnień") }
        }
    }

    fun adminSetPlayerBan(target: UserProfile, banned: Boolean, reason: String) {
        val actor = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.adminSetPlayerBan(actor, target, banned, reason)
                .onSuccess {
                    val msg = if (banned) "Zbanowano gracza ${target.nickname}." else "Odbanowano gracza ${target.nickname}."
                    _snackbarEvents.tryEmit(msg)
                }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd zmiany blokady") }
        }
    }

    fun adminUpdatePlayerNickname(target: UserProfile, newNickname: String) {
        val actor = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.adminUpdatePlayerNickname(actor, target, newNickname)
                .onSuccess { _snackbarEvents.tryEmit("Zmieniono nick gracza na $newNickname.") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd zmiany nicku") }
        }
    }

    fun adminResetPlayerStats(target: UserProfile) {
        val actor = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.adminResetPlayerStats(actor, target)
                .onSuccess { _snackbarEvents.tryEmit("Zresetowano statystyki i Elo gracza ${target.nickname} do 1000.") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd resetowania statystyk") }
        }
    }

    fun adminCancelOpenMatch(match: ChessMatch) {
        val actor = (myProfile.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.adminCancelMatch(actor, match)
                .onSuccess { _snackbarEvents.tryEmit("Zamknięto stół #${match.inviteCode}.") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Błąd zamykania stołu") }
        }
    }

    private fun <T> Flow<T>.toUiState(fallbackMsg: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackMsg, rootError)
                emit(UiState.Error(rootError.message ?: fallbackMsg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private fun unwrapFirestoreMessage(error: Throwable, fallback: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return (firestoreError ?: error).message ?: fallback
    }

    private companion object {
        const val TAG = "ClubVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
