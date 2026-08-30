package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserStatsEntity
import com.example.data.model.CountryFocus
import com.example.data.model.GameCategory
import com.example.data.model.GameDifficulty
import com.example.data.model.HintType
import com.example.data.model.LeaderboardUser
import com.example.data.model.LiveReaction
import com.example.data.model.MatchmakingMode
import com.example.data.model.OnlineDuelMatchState
import com.example.data.model.OnlineDuelStatus
import com.example.data.model.OnlineOpponent
import com.example.data.model.PlayerRank
import com.example.data.model.Question
import com.example.data.remote.DuelNetworkEvent
import com.example.data.remote.NetworkMonitor
import com.example.data.remote.OnlineTriviaService
import com.example.data.remote.RealtimeMultiplayerService
import com.example.data.repository.GameRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AppScreen {
    HOME,
    CATEGORY_SELECT,
    LEVEL_SELECT,
    QUIZ,
    ROUND_SUMMARY,
    LEADERBOARD,
    PROFILE,
    ONLINE_DUEL
}

data class QuizRoundState(
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: String? = null,
    val isAnswerRevealed: Boolean = false,
    val isCorrect: Boolean? = null,
    val isTimeOut: Boolean = false,
    val remainingSeconds: Int = 20,
    val totalTimeSeconds: Int = 20,
    val isTimerFrozen: Boolean = false,
    val roundScore: Int = 0,
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val correctCount: Int = 0,
    val eliminatedOptions: Set<String> = emptySet(),
    val revealedFirstLetter: String? = null,
    val isExtraClueRevealed: Boolean = false,
    val pointsGainedOnLastQuestion: Int = 0,
    val speedBonusGained: Int = 0
)

data class GameUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val userStats: UserStatsEntity = UserStatsEntity(),
    val selectedCategory: GameCategory = GameCategory.ALL,
    val selectedDifficulty: GameDifficulty = GameDifficulty.EASY,
    val selectedCountry: CountryFocus = CountryFocus.ALGERIA,
    val showCountrySelectDialog: Boolean = false,
    val quizState: QuizRoundState = QuizRoundState(),
    val onlineDuelState: OnlineDuelMatchState = OnlineDuelMatchState(),
    val activeHintPrompt: HintType? = null,
    val feedbackMessage: String? = null,
    val isLoading: Boolean = false,
    val isSyncingOnline: Boolean = false,
    val isOnline: Boolean = true,
    val showRewardedAdDialog: Boolean = false,
    val isOnlineDailyChallenge: Boolean = false,
    val leaderboard: List<LeaderboardUser> = emptyList()
) {
    val currentQuestion: Question?
        get() = quizState.questions.getOrNull(quizState.currentIndex)

    val isLastQuestion: Boolean
        get() = quizState.currentIndex >= quizState.questions.size - 1

    fun isLevelUnlocked(difficulty: GameDifficulty): Boolean {
        return userStats.totalScore >= difficulty.requiredScore
    }
}

class GameViewModel(
    private val repository: GameRepository,
    private val onlineService: OnlineTriviaService,
    private val networkMonitor: NetworkMonitor,
    private val realtimeMultiplayerService: RealtimeMultiplayerService = RealtimeMultiplayerService(networkMonitor)
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var duelTimerJob: Job? = null
    private var opponentSimulationJob: Job? = null
    private var autoAdvanceJob: Job? = null

    init {
        viewModelScope.launch {
            repository.initializeDatabaseIfNeeded()
            repository.userStatsFlow.collect { stats ->
                val currentStats = stats ?: UserStatsEntity()
                val resolvedCountry = CountryFocus.fromCode(currentStats.countryCode)
                _uiState.update { state ->
                    state.copy(
                        userStats = currentStats,
                        selectedCountry = resolvedCountry,
                        leaderboard = repository.getSimulatedLeaderboard(currentStats)
                    )
                }
            }
        }

        viewModelScope.launch {
            networkMonitor.isOnlineFlow.collect { isOnline ->
                _uiState.update { it.copy(isOnline = isOnline) }
            }
        }

        observeRealtimeNetworkEvents()
    }

    fun navigateTo(screen: AppScreen) {
        autoAdvanceJob?.cancel()
        autoAdvanceJob = null
        if (screen != AppScreen.QUIZ) {
            stopTimer()
        }
        if (screen != AppScreen.ONLINE_DUEL) {
            stopDuelTimer()
        }
        _uiState.update { it.copy(currentScreen = screen, feedbackMessage = null) }
        if (screen == AppScreen.LEADERBOARD) {
            refreshLeaderboard()
        }
    }

    private fun observeRealtimeNetworkEvents() {
        viewModelScope.launch {
            realtimeMultiplayerService.incomingEvents.collect { event ->
                handleDuelNetworkEvent(event)
            }
        }
    }

    private fun handleDuelNetworkEvent(event: DuelNetworkEvent) {
        val currentState = _uiState.value.onlineDuelState
        when (event) {
            is DuelNetworkEvent.PlayerJoined -> {
                // Host receives player join
                if (currentState.isHost && currentState.roomCode == event.roomCode && currentState.status == OnlineDuelStatus.SEARCHING) {
                    viewModelScope.launch {
                        val questions = repository.getRoundQuestions(
                            category = GameCategory.ALL,
                            difficulty = GameDifficulty.MEDIUM,
                            countryFocus = _uiState.value.selectedCountry,
                            count = 5
                        )
                        val hostOpponent = getLocalPlayerAsOpponent()
                        _uiState.update {
                            it.copy(
                                onlineDuelState = it.onlineDuelState.copy(
                                    status = OnlineDuelStatus.OPPONENT_FOUND,
                                    opponent = event.opponent,
                                    questions = questions
                                )
                            )
                        }
                        showFeedback("انضم اللاعب ${event.opponent.name}! 🚀 تبدأ المباراة الآن...")
                        delay(1500)
                        realtimeMultiplayerService.sendStartMatch(event.roomCode, hostOpponent, questions)
                        startRealtimeDuelInProgress(event.opponent, questions, isHost = true)
                    }
                }
            }

            is DuelNetworkEvent.MatchStarted -> {
                // Guest receives match start
                if (!currentState.isHost && (currentState.roomCode == event.roomCode || currentState.status == OnlineDuelStatus.SEARCHING)) {
                    viewModelScope.launch {
                        _uiState.update {
                            it.copy(
                                onlineDuelState = it.onlineDuelState.copy(
                                    status = OnlineDuelStatus.OPPONENT_FOUND,
                                    opponent = event.host,
                                    questions = event.questions,
                                    roomCode = event.roomCode
                                )
                            )
                        }
                        showFeedback("تم الاتصال بالمنافس ${event.host.name}! ⚔️")
                        delay(1200)
                        startRealtimeDuelInProgress(event.host, event.questions, isHost = false)
                    }
                }
            }

            is DuelNetworkEvent.OpponentAnswered -> {
                // Live real-time answer from opponent
                if (currentState.status == OnlineDuelStatus.IN_PROGRESS && currentState.currentQuestionIndex == event.questionIndex) {
                    val statusText = if (event.isCorrect) {
                        "أجاب المنافس بشكل صحيح! ⚡ (+${event.pointsEarned})"
                    } else {
                        "أخطأ المنافس في الإجابة! ❌"
                    }
                    val shouldTransition = currentState.playerSelectedOption != null

                    _uiState.update {
                        it.copy(
                            onlineDuelState = it.onlineDuelState.copy(
                                opponentHasAnswered = true,
                                opponentIsCorrect = event.isCorrect,
                                opponentScore = event.newTotalScore,
                                opponentStatusText = statusText,
                                status = if (shouldTransition) OnlineDuelStatus.ROUND_TRANSITION else it.onlineDuelState.status
                            )
                        )
                    }
                }
            }

            is DuelNetworkEvent.LiveReactionReceived -> {
                val reaction = LiveReaction(emoji = event.emoji, sender = "opponent")
                _uiState.update {
                    it.copy(
                        onlineDuelState = it.onlineDuelState.copy(
                            activeReactions = it.onlineDuelState.activeReactions + reaction
                        )
                    )
                }
            }

            is DuelNetworkEvent.NextQuestionSync -> {
                if (currentState.status == OnlineDuelStatus.ROUND_TRANSITION) {
                    proceedToNextRoundLocally(event.questionIndex)
                }
            }

            is DuelNetworkEvent.MatchLeave -> {
                if (currentState.status == OnlineDuelStatus.IN_PROGRESS || currentState.status == OnlineDuelStatus.ROUND_TRANSITION) {
                    showFeedback("انسحب المنافس من المباراة! تم احتساب الفوز لك 🏆")
                    finishDuelMatch(forceWinDueToForfeit = true)
                }
            }

            is DuelNetworkEvent.QuickMatchOffer -> {
                if (currentState.status == OnlineDuelStatus.SEARCHING && currentState.matchmakingMode == MatchmakingMode.QUICK_MATCH) {
                    viewModelScope.launch {
                        realtimeMultiplayerService.stopQuickMatchQueue()
                        realtimeMultiplayerService.subscribeToRoom(event.roomCode, viewModelScope)
                        val localOpponent = getLocalPlayerAsOpponent()
                        realtimeMultiplayerService.sendPlayerJoined(event.roomCode, localOpponent)
                        _uiState.update {
                            it.copy(
                                onlineDuelState = it.onlineDuelState.copy(
                                    roomCode = event.roomCode,
                                    opponent = event.opponent
                                )
                            )
                        }
                    }
                }
            }

            is DuelNetworkEvent.QuickMatchAccepted -> {
                // Handled in player joined
            }
        }
    }

    private fun getLocalPlayerAsOpponent(): OnlineOpponent {
        val stats = _uiState.value.userStats
        val country = _uiState.value.selectedCountry
        val rank = when {
            stats.trophies >= 2000 -> "أسطورة المعرفة"
            stats.trophies >= 1500 -> "خبير وعبقري"
            stats.trophies >= 1000 -> "لاعب محترف"
            else -> "مغامر ذكي"
        }
        return OnlineOpponent(
            id = realtimeMultiplayerService.localPlayerId,
            name = stats.userName,
            avatar = stats.selectedAvatar,
            countryFlag = stats.countryFlag,
            countryName = country.name,
            trophies = stats.trophies,
            rankTitle = rank,
            pingMs = 28
        )
    }

    private fun startRealtimeDuelInProgress(opponent: OnlineOpponent, questions: List<Question>, isHost: Boolean) {
        _uiState.update {
            it.copy(
                onlineDuelState = it.onlineDuelState.copy(
                    status = OnlineDuelStatus.IN_PROGRESS,
                    opponent = opponent,
                    questions = questions,
                    isHost = isHost,
                    currentQuestionIndex = 0,
                    remainingSeconds = 20,
                    totalTimeSeconds = 20,
                    playerScore = 0,
                    opponentScore = 0,
                    playerSelectedOption = null,
                    playerIsCorrect = null,
                    opponentHasAnswered = false,
                    opponentIsCorrect = null,
                    opponentStatusText = "المنافس يفكر... 💭"
                )
            )
        }
        startDuelQuestionTimer(20)
    }

    private fun proceedToNextRoundLocally(nextIndex: Int) {
        val currentDuel = _uiState.value.onlineDuelState
        _uiState.update {
            it.copy(
                onlineDuelState = currentDuel.copy(
                    status = OnlineDuelStatus.IN_PROGRESS,
                    currentQuestionIndex = nextIndex,
                    remainingSeconds = 20,
                    totalTimeSeconds = 20,
                    playerSelectedOption = null,
                    playerIsCorrect = null,
                    opponentHasAnswered = false,
                    opponentIsCorrect = null,
                    opponentStatusText = "المنافس يفكر... 💭"
                )
            )
        }
        startDuelQuestionTimer(20)
    }

    // -------------------------------------------------------------
    // Dynamic Country Focus Handling
    // -------------------------------------------------------------
    fun openCountrySelectDialog() {
        _uiState.update { it.copy(showCountrySelectDialog = true) }
    }

    fun dismissCountrySelectDialog() {
        _uiState.update { it.copy(showCountrySelectDialog = false) }
    }

    fun selectCountryFocus(country: CountryFocus) {
        viewModelScope.launch {
            repository.updateCountryFocus(country)
            _uiState.update {
                it.copy(
                    selectedCountry = country,
                    showCountrySelectDialog = false
                )
            }
            showFeedback("تم تعيين ${country.name} ${country.flag} كبلدك المفضل!")
        }
    }

    // -------------------------------------------------------------
    // Solo Game Flow
    // -------------------------------------------------------------
    fun selectCategory(category: GameCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
        navigateTo(AppScreen.LEVEL_SELECT)
    }

    fun selectDifficulty(difficulty: GameDifficulty) {
        val currentState = _uiState.value
        if (currentState.isLevelUnlocked(difficulty)) {
            _uiState.update { it.copy(selectedDifficulty = difficulty) }
            startNewRound(currentState.selectedCategory, difficulty)
        } else {
            showFeedback("المستوى مقفل! يلزمك ${difficulty.requiredScore} نقطة لفتحه 🔒")
        }
    }

    fun startQuickPlay() {
        val highestUnlocked = GameDifficulty.entries.lastOrNull { _uiState.value.isLevelUnlocked(it) } ?: GameDifficulty.EASY
        startNewRound(GameCategory.ALL, highestUnlocked)
    }

    fun startNextStage() {
        val currentState = _uiState.value
        val currentDiff = currentState.selectedDifficulty
        val nextDiff = when (currentDiff) {
            GameDifficulty.EASY -> GameDifficulty.MEDIUM
            GameDifficulty.MEDIUM -> GameDifficulty.HARD
            GameDifficulty.HARD -> GameDifficulty.EXPERT
            GameDifficulty.EXPERT -> GameDifficulty.LEGENDARY
            GameDifficulty.LEGENDARY -> GameDifficulty.LEGENDARY
        }
        val category = currentState.selectedCategory
        startNewRound(category, nextDiff)
    }

    fun startNewRound(category: GameCategory = GameCategory.ALL, difficulty: GameDifficulty = GameDifficulty.EASY) {
        stopTimer()
        autoAdvanceJob?.cancel()
        autoAdvanceJob = null
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isOnlineDailyChallenge = false) }
            val country = _uiState.value.selectedCountry
            val questions = repository.getRoundQuestions(category, difficulty, countryFocus = country, count = 8)
            val timeLimit = difficulty.timeLimitSeconds

            _uiState.update {
                it.copy(
                    isLoading = false,
                    selectedCategory = category,
                    selectedDifficulty = difficulty,
                    currentScreen = AppScreen.QUIZ,
                    quizState = QuizRoundState(
                        questions = questions,
                        currentIndex = 0,
                        roundScore = 0,
                        currentStreak = 0,
                        maxStreak = 0,
                        correctCount = 0,
                        remainingSeconds = timeLimit,
                        totalTimeSeconds = timeLimit
                    )
                )
            }
            startTimer(timeLimit)
        }
    }

    fun startOnlineDailyChallenge() {
        stopTimer()
        viewModelScope.launch {
            if (!_uiState.value.isOnline) {
                showFeedback("يجب الاتصال بالإنترنت لبدء تحدي اليوم المباشر! 🌐")
                return@launch
            }

            _uiState.update { it.copy(isLoading = true, isOnlineDailyChallenge = true) }
            val remoteEntities = onlineService.fetchOnlineDailyChallenge()
            
            if (remoteEntities.isEmpty()) {
                showFeedback("تعذر تحميل تحدي اليوم من الخادم، يرجى المحاولة لاحقاً.")
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }

            repository.insertQuestions(remoteEntities)
            val questions = remoteEntities.map { it.toDomain() }
            val difficulty = GameDifficulty.HARD
            val timeLimit = difficulty.timeLimitSeconds

            _uiState.update {
                it.copy(
                    isLoading = false,
                    selectedCategory = GameCategory.ALL,
                    selectedDifficulty = difficulty,
                    currentScreen = AppScreen.QUIZ,
                    quizState = QuizRoundState(
                        questions = questions,
                        currentIndex = 0,
                        roundScore = 0,
                        currentStreak = 0,
                        maxStreak = 0,
                        correctCount = 0,
                        remainingSeconds = timeLimit,
                        totalTimeSeconds = timeLimit
                    )
                )
            }
            startTimer(timeLimit)
            showFeedback("🌐 بدأ تحدي اليوم المباشر عبر الإنترنت! احصل على مكافأة مضاعفة.")
        }
    }

    fun syncOnlineQuestions() {
        viewModelScope.launch {
            if (!_uiState.value.isOnline) {
                showFeedback("لا يوجد اتصال بالإنترنت للمزامنة! 🌐")
                return@launch
            }
            _uiState.update { it.copy(isSyncingOnline = true) }
            val result = onlineService.syncRemoteQuestions()
            if (result.success) {
                val pack = onlineService.getRemoteCloudQuestionPack()
                repository.insertQuestions(pack)
                showFeedback(result.message)
            } else {
                showFeedback(result.message)
            }
            _uiState.update { it.copy(isSyncingOnline = false) }
        }
    }

    private fun startTimer(seconds: Int) {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                quizState = it.quizState.copy(
                    remainingSeconds = seconds,
                    totalTimeSeconds = seconds,
                    isTimerFrozen = false,
                    isTimeOut = false
                )
            )
        }

        timerJob = viewModelScope.launch {
            var currentSec = seconds
            while (currentSec > 0) {
                delay(1000)
                val isFrozen = _uiState.value.quizState.isTimerFrozen
                val isRevealed = _uiState.value.quizState.isAnswerRevealed
                if (isRevealed) break

                if (!isFrozen) {
                    currentSec -= 1
                    _uiState.update {
                        it.copy(quizState = it.quizState.copy(remainingSeconds = currentSec))
                    }
                }
            }

            if (currentSec <= 0 && !_uiState.value.quizState.isAnswerRevealed) {
                handleTimeout()
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun handleTimeout() {
        val currentState = _uiState.value
        val quizState = currentState.quizState
        val question = currentState.currentQuestion ?: return

        _uiState.update {
            it.copy(
                quizState = quizState.copy(
                    selectedOption = null,
                    isAnswerRevealed = true,
                    isCorrect = false,
                    isTimeOut = true,
                    currentStreak = 0,
                    pointsGainedOnLastQuestion = 0,
                    speedBonusGained = 0
                )
            )
        }

        viewModelScope.launch {
            repository.markQuestionAnswered(question.id, isCorrect = false)
        }
        showFeedback("انتهى الوقت المحدد للإجابة! ⌛ الانتقال للسؤال التالي...")

        // Auto advance to next question
        autoAdvanceJob?.cancel()
        autoAdvanceJob = viewModelScope.launch {
            delay(1700)
            nextQuestionOrFinish()
        }
    }

    fun selectAnswer(option: String) {
        stopTimer()
        val currentState = _uiState.value
        val quizState = currentState.quizState
        val question = currentState.currentQuestion ?: return

        if (quizState.isAnswerRevealed) return

        val isCorrect = option == question.correctAnswer
        val basePoints = 100
        val streakBonus = (quizState.currentStreak * 15)
        val levelMultiplier = currentState.selectedDifficulty.scoreMultiplier
        val speedBonus = if (isCorrect && quizState.remainingSeconds > 0) {
            (quizState.remainingSeconds * 4)
        } else 0

        val totalPoints = if (isCorrect) {
            (((basePoints + streakBonus) * levelMultiplier) + speedBonus).toInt()
        } else 0

        val newStreak = if (isCorrect) quizState.currentStreak + 1 else 0
        val newMaxStreak = maxOf(quizState.maxStreak, newStreak)
        val newCorrectCount = if (isCorrect) quizState.correctCount + 1 else quizState.correctCount
        val newRoundScore = quizState.roundScore + totalPoints

        _uiState.update {
            it.copy(
                quizState = quizState.copy(
                    selectedOption = option,
                    isAnswerRevealed = true,
                    isCorrect = isCorrect,
                    isTimeOut = false,
                    roundScore = newRoundScore,
                    currentStreak = newStreak,
                    maxStreak = newMaxStreak,
                    correctCount = newCorrectCount,
                    pointsGainedOnLastQuestion = totalPoints,
                    speedBonusGained = speedBonus
                )
            )
        }

        viewModelScope.launch {
            repository.markQuestionAnswered(question.id, isCorrect)
        }

        // Auto-advance directly to the next question
        autoAdvanceJob?.cancel()
        autoAdvanceJob = viewModelScope.launch {
            delay(1600)
            nextQuestionOrFinish()
        }
    }

    fun nextQuestionOrFinish() {
        autoAdvanceJob?.cancel()
        autoAdvanceJob = null
        val currentState = _uiState.value
        val quizState = currentState.quizState

        if (currentState.isLastQuestion) {
            stopTimer()
            viewModelScope.launch {
                val updatedStats = repository.saveRoundResults(
                    roundScore = quizState.roundScore,
                    correctCount = quizState.correctCount,
                    totalCount = quizState.questions.size,
                    roundMaxStreak = quizState.maxStreak
                )
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.ROUND_SUMMARY,
                        userStats = updatedStats,
                        leaderboard = repository.getSimulatedLeaderboard(updatedStats)
                    )
                }
            }
        } else {
            val timeLimit = currentState.selectedDifficulty.timeLimitSeconds
            _uiState.update {
                it.copy(
                    quizState = quizState.copy(
                        currentIndex = quizState.currentIndex + 1,
                        selectedOption = null,
                        isAnswerRevealed = false,
                        isCorrect = null,
                        isTimeOut = false,
                        eliminatedOptions = emptySet(),
                        revealedFirstLetter = null,
                        isExtraClueRevealed = false,
                        isTimerFrozen = false,
                        remainingSeconds = timeLimit,
                        totalTimeSeconds = timeLimit,
                        pointsGainedOnLastQuestion = 0,
                        speedBonusGained = 0
                    )
                )
            }
            startTimer(timeLimit)
        }
    }

    fun requestHint(hintType: HintType) {
        val currentState = _uiState.value
        if (currentState.quizState.isAnswerRevealed) return

        if (currentState.userStats.hintBalance < hintType.cost) {
            showFeedback("نقاط التلميحات غير كافية (${hintType.cost} مطلوبة)! شاهد إعلاناً لكسب 100 🪙")
            return
        }

        _uiState.update { it.copy(activeHintPrompt = hintType) }
    }

    fun dismissHintPrompt() {
        _uiState.update { it.copy(activeHintPrompt = null) }
    }

    fun confirmApplyHint(hintType: HintType) {
        val currentState = _uiState.value
        val quizState = currentState.quizState
        val currentQ = currentState.currentQuestion ?: return

        viewModelScope.launch {
            val success = repository.deductHintCost(hintType.cost)
            if (success) {
                when (hintType) {
                    HintType.FIFTY_FIFTY -> {
                        val wrongOptions = currentQ.options.filter { it != currentQ.correctAnswer }
                        val toEliminate = wrongOptions.shuffled().take(2).toSet()
                        _uiState.update {
                            it.copy(
                                activeHintPrompt = null,
                                quizState = quizState.copy(eliminatedOptions = toEliminate)
                            )
                        }
                        showFeedback("تم حذف إجابتين خاطئتين! ✂️")
                    }
                    HintType.FIRST_LETTER -> {
                        val cleanAnswer = currentQ.correctAnswer.replace(" ال", "").trim()
                        val firstChar = cleanAnswer.firstOrNull()?.toString() ?: currentQ.correctAnswer.take(2)
                        _uiState.update {
                            it.copy(
                                activeHintPrompt = null,
                                quizState = quizState.copy(revealedFirstLetter = firstChar)
                            )
                        }
                        showFeedback("يبدأ الجواب بحرف: ($firstChar) 🔤")
                    }
                    HintType.EXTRA_CLUE -> {
                        _uiState.update {
                            it.copy(
                                activeHintPrompt = null,
                                quizState = quizState.copy(isExtraClueRevealed = true)
                            )
                        }
                        showFeedback("تم كشف المعلومة الإضافية! 🔍")
                    }
                    HintType.FREEZE_TIMER -> {
                        _uiState.update {
                            it.copy(
                                activeHintPrompt = null,
                                quizState = quizState.copy(isTimerFrozen = true)
                            )
                        }
                        showFeedback("تم تجميد العداد بنجاح! ⏳ خذ وقتك في التفكير.")
                    }
                }
            } else {
                showFeedback("رصيد التلميحات غير كافٍ!")
            }
        }
    }

    // -------------------------------------------------------------
    // Online Remote 1v1 Multiplayer Engine
    // -------------------------------------------------------------
    fun startQuickMatch() {
        if (!_uiState.value.isOnline) {
            showFeedback("يجب الاتصال بالإنترنت للمنافسة عن بعد! 🌐")
            return
        }

        val randomCode = (1000..9999).random().toString()
        val localOpponent = getLocalPlayerAsOpponent()

        navigateTo(AppScreen.ONLINE_DUEL)
        _uiState.update {
            it.copy(
                onlineDuelState = OnlineDuelMatchState(
                    status = OnlineDuelStatus.SEARCHING,
                    roomCode = randomCode,
                    isHost = true,
                    matchmakingMode = MatchmakingMode.QUICK_MATCH
                )
            )
        }

        // 1. Subscribe to local room
        realtimeMultiplayerService.subscribeToRoom(randomCode, viewModelScope)
        // 2. Broadcast on global matchmaking hub
        realtimeMultiplayerService.startQuickMatchQueue(viewModelScope, localOpponent, randomCode)

        // Fallback after 4.5s if no live player joins to avoid hanging
        viewModelScope.launch {
            delay(4500)
            val currentStatus = _uiState.value.onlineDuelState.status
            if (currentStatus == OnlineDuelStatus.SEARCHING) {
                realtimeMultiplayerService.stopQuickMatchQueue()
                val opponent = OnlineOpponent.getRandomOpponent(_uiState.value.userStats.trophies)
                val questions = repository.getRoundQuestions(
                    category = GameCategory.ALL,
                    difficulty = GameDifficulty.MEDIUM,
                    countryFocus = _uiState.value.selectedCountry,
                    count = 5
                )

                _uiState.update {
                    it.copy(
                        onlineDuelState = it.onlineDuelState.copy(
                            status = OnlineDuelStatus.OPPONENT_FOUND,
                            opponent = opponent,
                            questions = questions
                        )
                    )
                }
                delay(1500)
                startRealtimeDuelInProgress(opponent, questions, isHost = true)
                simulateOpponentBehavior()
            }
        }
    }

    fun createOnlineRoom() {
        if (!_uiState.value.isOnline) {
            showFeedback("يجب الاتصال بالإنترنت لإنشاء غرفة منافسة! 🌐")
            return
        }

        val randomCode = (1000..9999).random().toString()
        val localOpponent = getLocalPlayerAsOpponent()

        _uiState.update {
            it.copy(
                onlineDuelState = OnlineDuelMatchState(
                    status = OnlineDuelStatus.SEARCHING,
                    roomCode = randomCode,
                    isHost = true,
                    matchmakingMode = MatchmakingMode.CREATE_ROOM
                )
            )
        }
        navigateTo(AppScreen.ONLINE_DUEL)
        showFeedback("تم إنشاء الغرفة #$randomCode! شارك الرمز مع صديقك 🎮")

        // Subscribe to room topic
        realtimeMultiplayerService.subscribeToRoom(randomCode, viewModelScope)
    }

    fun joinOnlineRoom(code: String) {
        val trimmedCode = code.trim()
        if (trimmedCode.isBlank()) {
            showFeedback("يرجى إدخال رمز الغرفة المكون من 4 أرقام! ⚠️")
            return
        }
        if (!_uiState.value.isOnline) {
            showFeedback("يجب الاتصال بالإنترنت للانضمام إلى الغرفة! 🌐")
            return
        }

        val localOpponent = getLocalPlayerAsOpponent()

        _uiState.update {
            it.copy(
                onlineDuelState = OnlineDuelMatchState(
                    status = OnlineDuelStatus.SEARCHING,
                    roomCode = trimmedCode,
                    isHost = false,
                    matchmakingMode = MatchmakingMode.JOIN_ROOM
                )
            )
        }
        navigateTo(AppScreen.ONLINE_DUEL)
        showFeedback("جاري الانضمام إلى الغرفة #$trimmedCode... ⏳")

        viewModelScope.launch {
            // Subscribe to target room topic
            realtimeMultiplayerService.subscribeToRoom(trimmedCode, viewModelScope)
            delay(400)
            // Broadcast join notification to host
            realtimeMultiplayerService.sendPlayerJoined(trimmedCode, localOpponent)

            // Fallback connection timeout if room code is invalid/no host responds after 10s
            delay(10000)
            if (_uiState.value.onlineDuelState.status == OnlineDuelStatus.SEARCHING) {
                showFeedback("تعذر الاتصال بمضيف الغرفة #$trimmedCode. يرجى التأكد من الرمز! ⚠️")
                cancelMatchmaking()
            }
        }
    }

    fun cancelMatchmaking() {
        stopDuelTimer()
        val currentCode = _uiState.value.onlineDuelState.roomCode
        viewModelScope.launch {
            if (currentCode.isNotBlank()) {
                realtimeMultiplayerService.sendMatchLeave(currentCode)
            }
            realtimeMultiplayerService.unsubscribe()
            realtimeMultiplayerService.stopQuickMatchQueue()
        }
        _uiState.update {
            it.copy(
                onlineDuelState = OnlineDuelMatchState(status = OnlineDuelStatus.IDLE)
            )
        }
    }

    private fun startDuelQuestionTimer(seconds: Int) {
        duelTimerJob?.cancel()
        duelTimerJob = viewModelScope.launch {
            var currentSec = seconds
            while (currentSec > 0) {
                delay(1000)
                if (_uiState.value.onlineDuelState.status == OnlineDuelStatus.ROUND_TRANSITION) break
                currentSec -= 1
                _uiState.update {
                    it.copy(
                        onlineDuelState = it.onlineDuelState.copy(remainingSeconds = currentSec)
                    )
                }
            }

            if (currentSec <= 0 && _uiState.value.onlineDuelState.status == OnlineDuelStatus.IN_PROGRESS) {
                handleDuelTimeout()
            }
        }
    }

    private fun stopDuelTimer() {
        duelTimerJob?.cancel()
        duelTimerJob = null
        opponentSimulationJob?.cancel()
        opponentSimulationJob = null
    }

    private fun simulateOpponentBehavior() {
        opponentSimulationJob?.cancel()
        opponentSimulationJob = viewModelScope.launch {
            val thinkDuration = Random.nextLong(3000, 7500)
            delay(thinkDuration)

            val currentDuel = _uiState.value.onlineDuelState
            if (currentDuel.status != OnlineDuelStatus.IN_PROGRESS) return@launch

            // Opponent accuracy ~ 75%
            val isOpponentCorrect = Random.nextFloat() < 0.78f
            val basePts = if (isOpponentCorrect) 100 else 0
            val speedBonus = if (isOpponentCorrect) (currentDuel.remainingSeconds * 3) else 0
            val opponentTotal = basePts + speedBonus

            val newScore = currentDuel.opponentScore + opponentTotal
            val statusText = if (isOpponentCorrect) "أجاب المنافس بشكل صحيح! ⚡ (+$opponentTotal)" else "أخطأ المنافس في الإجابة! ❌"

            _uiState.update {
                it.copy(
                    onlineDuelState = it.onlineDuelState.copy(
                        opponentHasAnswered = true,
                        opponentIsCorrect = isOpponentCorrect,
                        opponentScore = newScore,
                        opponentStatusText = statusText
                    )
                )
            }

            // If player also answered, transition round
            if (_uiState.value.onlineDuelState.playerSelectedOption != null) {
                _uiState.update {
                    it.copy(
                        onlineDuelState = it.onlineDuelState.copy(status = OnlineDuelStatus.ROUND_TRANSITION)
                    )
                }
            }
        }
    }

    fun selectDuelAnswer(option: String) {
        val currentDuel = _uiState.value.onlineDuelState
        val currentQ = currentDuel.currentQuestion ?: return
        if (currentDuel.playerSelectedOption != null) return

        val isCorrect = option == currentQ.correctAnswer
        val speedBonus = if (isCorrect) (currentDuel.remainingSeconds * 4) else 0
        val basePoints = if (isCorrect) 100 else 0
        val streakBonus = if (isCorrect) (currentDuel.playerStreak * 15) else 0
        val earnedScore = if (isCorrect) (basePoints + streakBonus + speedBonus) else 0

        val newStreak = if (isCorrect) currentDuel.playerStreak + 1 else 0
        val newPlayerScore = currentDuel.playerScore + earnedScore

        val shouldTransition = currentDuel.opponentHasAnswered

        _uiState.update {
            it.copy(
                onlineDuelState = currentDuel.copy(
                    playerSelectedOption = option,
                    playerIsCorrect = isCorrect,
                    playerScore = newPlayerScore,
                    playerStreak = newStreak,
                    status = if (shouldTransition) OnlineDuelStatus.ROUND_TRANSITION else OnlineDuelStatus.IN_PROGRESS
                )
            )
        }

        // Broadcast answer via real-time network
        viewModelScope.launch {
            if (currentDuel.roomCode.isNotBlank()) {
                realtimeMultiplayerService.sendAnswerSubmitted(
                    roomCode = currentDuel.roomCode,
                    questionIndex = currentDuel.currentQuestionIndex,
                    isCorrect = isCorrect,
                    selectedOption = option,
                    timeTakenSec = (currentDuel.totalTimeSeconds - currentDuel.remainingSeconds).toFloat(),
                    pointsEarned = earnedScore,
                    newTotalScore = newPlayerScore
                )
            }
        }

        if (!shouldTransition && opponentSimulationJob?.isActive == true) {
            // Prompt simulated opponent to finish if not live
            viewModelScope.launch {
                delay(2000)
                if (_uiState.value.onlineDuelState.status == OnlineDuelStatus.IN_PROGRESS) {
                    _uiState.update {
                        it.copy(
                            onlineDuelState = it.onlineDuelState.copy(status = OnlineDuelStatus.ROUND_TRANSITION)
                        )
                    }
                }
            }
        }
    }

    private fun handleDuelTimeout() {
        val currentDuel = _uiState.value.onlineDuelState
        _uiState.update {
            it.copy(
                onlineDuelState = currentDuel.copy(
                    playerSelectedOption = "TIMEOUT",
                    playerIsCorrect = false,
                    status = OnlineDuelStatus.ROUND_TRANSITION
                )
            )
        }

        // Broadcast timeout answer
        viewModelScope.launch {
            if (currentDuel.roomCode.isNotBlank()) {
                realtimeMultiplayerService.sendAnswerSubmitted(
                    roomCode = currentDuel.roomCode,
                    questionIndex = currentDuel.currentQuestionIndex,
                    isCorrect = false,
                    selectedOption = "TIMEOUT",
                    timeTakenSec = currentDuel.totalTimeSeconds.toFloat(),
                    pointsEarned = 0,
                    newTotalScore = currentDuel.playerScore
                )
            }
        }
    }

    fun sendDuelReaction(emoji: String) {
        val reaction = LiveReaction(emoji = emoji, sender = "player")
        val currentRoom = _uiState.value.onlineDuelState.roomCode
        _uiState.update {
            it.copy(
                onlineDuelState = it.onlineDuelState.copy(
                    activeReactions = it.onlineDuelState.activeReactions + reaction
                )
            )
        }

        // Broadcast live reaction over network
        viewModelScope.launch {
            if (currentRoom.isNotBlank()) {
                realtimeMultiplayerService.sendLiveReaction(currentRoom, emoji)
            }
        }

        // Random counter reaction if in simulation mode
        if (opponentSimulationJob?.isActive == true && Random.nextFloat() < 0.4f) {
            viewModelScope.launch {
                delay(1200)
                val counterEmojis = listOf("🔥", "👏", "⚡", "🧠", "😂")
                val opponentReaction = LiveReaction(emoji = counterEmojis.random(), sender = "opponent")
                _uiState.update {
                    it.copy(
                        onlineDuelState = it.onlineDuelState.copy(
                            activeReactions = it.onlineDuelState.activeReactions + opponentReaction
                        )
                    )
                }
            }
        }
    }

    fun nextDuelQuestion() {
        val currentDuel = _uiState.value.onlineDuelState
        if (currentDuel.isLastQuestion) {
            finishDuelMatch()
        } else {
            val nextIndex = currentDuel.currentQuestionIndex + 1
            if (currentDuel.isHost && currentDuel.roomCode.isNotBlank()) {
                viewModelScope.launch {
                    realtimeMultiplayerService.sendNextQuestionSync(currentDuel.roomCode, nextIndex)
                }
            }
            proceedToNextRoundLocally(nextIndex)
            if (opponentSimulationJob?.isActive == true) {
                simulateOpponentBehavior()
            }
        }
    }

    private fun finishDuelMatch(forceWinDueToForfeit: Boolean = false) {
        stopDuelTimer()
        val duel = _uiState.value.onlineDuelState
        val pScore = duel.playerScore
        val oScore = duel.opponentScore

        val isWin = forceWinDueToForfeit || (pScore > oScore)
        val isDraw = !forceWinDueToForfeit && (pScore == oScore)
        val trophyDelta = when {
            isWin -> 35
            isDraw -> 10
            else -> -15
        }
        val bonusCoins = when {
            isWin -> 150
            isDraw -> 50
            else -> 20
        }

        viewModelScope.launch {
            val updatedStats = repository.recordDuelOutcome(
                isWin = isWin,
                isDraw = isDraw,
                earnedTrophies = trophyDelta,
                earnedScore = pScore,
                bonusCoins = bonusCoins
            )

            _uiState.update {
                it.copy(
                    userStats = updatedStats,
                    leaderboard = repository.getSimulatedLeaderboard(updatedStats),
                    onlineDuelState = duel.copy(
                        status = OnlineDuelStatus.MATCH_FINISHED,
                        earnedTrophies = trophyDelta,
                        earnedCoins = bonusCoins,
                        isWin = isWin,
                        isDraw = isDraw
                    )
                )
            }
        }
    }

    fun rematchDuel() {
        startQuickMatch()
    }

    // -------------------------------------------------------------
    // Ads & Rewards
    // -------------------------------------------------------------
    fun openRewardedAdDialog() {
        _uiState.update { it.copy(showRewardedAdDialog = true) }
    }

    fun dismissRewardedAdDialog() {
        _uiState.update { it.copy(showRewardedAdDialog = false) }
    }

    fun claimAdReward(coins: Int = 100, bonusScore: Int = 50) {
        viewModelScope.launch {
            val updatedStats = repository.addReward(coins, bonusScore)
            _uiState.update {
                it.copy(
                    showRewardedAdDialog = false,
                    userStats = updatedStats,
                    leaderboard = repository.getSimulatedLeaderboard(updatedStats)
                )
            }
            showFeedback("🎉 مبروك! حصلت على +$coins عملة تلميح 🪙 و +$bonusScore نقطة شرف 🌟!")
        }
    }

    fun updateUserProfile(name: String, avatar: String, flag: String) {
        viewModelScope.launch {
            val country = CountryFocus.fromFlag(flag)
            repository.updateUserProfile(name, avatar, flag, country.code)
            _uiState.update {
                it.copy(selectedCountry = country)
            }
            showFeedback("تم حفظ الملف الشخصي بنجاح! ✨")
        }
    }

    fun refreshLeaderboard() {
        val currentStats = _uiState.value.userStats
        _uiState.update {
            it.copy(leaderboard = repository.getSimulatedLeaderboard(currentStats))
        }
    }

    fun showFeedback(message: String) {
        _uiState.update { it.copy(feedbackMessage = message) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
        stopDuelTimer()
    }

    class Factory(
        private val repository: GameRepository,
        private val onlineService: OnlineTriviaService,
        private val networkMonitor: NetworkMonitor
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(repository, onlineService, networkMonitor) as T
        }
    }
}
