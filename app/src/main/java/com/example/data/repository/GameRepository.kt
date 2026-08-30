package com.example.data.repository

import com.example.data.data.QuestionBank
import com.example.data.local.GameDao
import com.example.data.local.QuestionEntity
import com.example.data.local.UserStatsEntity
import com.example.data.model.CountryFocus
import com.example.data.model.GameCategory
import com.example.data.model.GameDifficulty
import com.example.data.model.HintType
import com.example.data.model.LeaderboardUser
import com.example.data.model.PlayerRank
import com.example.data.model.Question
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class GameRepository(private val gameDao: GameDao) {

    val userStatsFlow: Flow<UserStatsEntity?> = gameDao.getUserStatsFlow()

    suspend fun initializeDatabaseIfNeeded() = withContext(Dispatchers.IO) {
        val count = gameDao.getQuestionCount()
        if (count == 0) {
            val initialQuestions = QuestionBank.getAllInitialQuestions()
            gameDao.insertQuestions(initialQuestions)
        }

        val existingStats = gameDao.getUserStats()
        if (existingStats == null) {
            gameDao.insertOrUpdateUserStats(
                UserStatsEntity(
                    id = 1,
                    totalScore = 0,
                    highestRoundScore = 0,
                    roundsPlayed = 0,
                    questionsAnswered = 0,
                    correctAnswers = 0,
                    currentStreak = 0,
                    bestStreak = 0,
                    hintBalance = 200, // 200 free hint points to start
                    userName = "بطل المعرفة",
                    selectedAvatar = "🧠",
                    countryFlag = "🇩🇿",
                    countryCode = "DZ",
                    trophies = 120,
                    duelWins = 0,
                    duelLosses = 0
                )
            )
        }
    }

    suspend fun getRoundQuestions(
        category: GameCategory,
        difficulty: GameDifficulty,
        countryFocus: CountryFocus = CountryFocus.ALGERIA,
        count: Int = 8
    ): List<Question> = withContext(Dispatchers.IO) {
        // Fetch matching questions
        val entities: List<QuestionEntity> = when {
            category == GameCategory.ALL -> {
                gameDao.getRandomQuestionsByDifficulty(difficulty.levelNumber, count)
            }
            category == GameCategory.ALGERIA -> {
                // Dynamic country category
                val targetCategoryIds = if (countryFocus.code.equals("DZ", ignoreCase = true)) {
                    listOf("ALGERIA", "COUNTRY_DZ")
                } else {
                    listOf(countryFocus.categoryId, "ALGERIA")
                }

                val matchingQuestions = gameDao.getRandomQuestionsByCategoriesAndDifficulty(
                    targetCategoryIds,
                    difficulty.levelNumber,
                    count
                )

                if (matchingQuestions.size < count) {
                    val fallback = gameDao.getRandomQuestionsByCategories(targetCategoryIds, count)
                    if (fallback.size < count) {
                        // Blend with countries and history
                        val extra = gameDao.getRandomQuestionsByCategories(
                            listOf("ALGERIA", "COUNTRIES", "HISTORY"),
                            count
                        )
                        (fallback + extra).distinctBy { it.id }.take(count)
                    } else {
                        fallback
                    }
                } else {
                    matchingQuestions
                }
            }
            else -> {
                val catQuestions = gameDao.getRandomQuestionsByCategoryAndDifficulty(
                    category.id,
                    difficulty.levelNumber,
                    count
                )
                if (catQuestions.size < count) {
                    // Fallback to category regardless of difficulty
                    gameDao.getRandomQuestionsByCategory(category.id, count)
                } else {
                    catQuestions
                }
            }
        }

        // If still fewer, fallback to general pool
        val finalEntities = if (entities.isEmpty()) {
            gameDao.getRandomQuestions(count)
        } else {
            entities
        }

        finalEntities.take(count).map { it.toDomain() }
    }

    suspend fun markQuestionAnswered(questionId: Int, isCorrect: Boolean) = withContext(Dispatchers.IO) {
        gameDao.updateQuestionStats(questionId, isCorrect)
    }

    suspend fun saveRoundResults(
        roundScore: Int,
        correctCount: Int,
        totalCount: Int,
        roundMaxStreak: Int
    ): UserStatsEntity = withContext(Dispatchers.IO) {
        val currentStats = gameDao.getUserStats() ?: UserStatsEntity()
        val newTotalScore = currentStats.totalScore + roundScore
        val newHighestRound = maxOf(currentStats.highestRoundScore, roundScore)
        val newRoundsPlayed = currentStats.roundsPlayed + 1
        val newQuestionsAnswered = currentStats.questionsAnswered + totalCount
        val newCorrectAnswers = currentStats.correctAnswers + correctCount
        val newBestStreak = maxOf(currentStats.bestStreak, roundMaxStreak)
        
        // Bonus hint points for completing rounds (50 pts per perfect round or 25 pts)
        val bonusHintPoints = if (correctCount == totalCount) 60 else 30
        val newHintBalance = currentStats.hintBalance + bonusHintPoints

        val updated = currentStats.copy(
            totalScore = newTotalScore,
            highestRoundScore = newHighestRound,
            roundsPlayed = newRoundsPlayed,
            questionsAnswered = newQuestionsAnswered,
            correctAnswers = newCorrectAnswers,
            currentStreak = roundMaxStreak,
            bestStreak = newBestStreak,
            hintBalance = newHintBalance
        )

        gameDao.insertOrUpdateUserStats(updated)
        updated
    }

    suspend fun insertQuestions(questions: List<QuestionEntity>) = withContext(Dispatchers.IO) {
        gameDao.insertQuestions(questions)
    }

    suspend fun addReward(coins: Int, bonusScore: Int): UserStatsEntity = withContext(Dispatchers.IO) {
        val currentStats = gameDao.getUserStats() ?: UserStatsEntity()
        val updated = currentStats.copy(
            hintBalance = currentStats.hintBalance + coins,
            totalScore = currentStats.totalScore + bonusScore
        )
        gameDao.insertOrUpdateUserStats(updated)
        updated
    }

    suspend fun recordDuelOutcome(
        isWin: Boolean,
        isDraw: Boolean,
        earnedTrophies: Int,
        earnedScore: Int,
        bonusCoins: Int
    ): UserStatsEntity = withContext(Dispatchers.IO) {
        val currentStats = gameDao.getUserStats() ?: UserStatsEntity()
        val newTrophies = maxOf(0, currentStats.trophies + earnedTrophies)
        val newWins = if (isWin) currentStats.duelWins + 1 else currentStats.duelWins
        val newLosses = if (!isWin && !isDraw) currentStats.duelLosses + 1 else currentStats.duelLosses
        val newTotalScore = currentStats.totalScore + earnedScore
        val newCoins = currentStats.hintBalance + bonusCoins

        val updated = currentStats.copy(
            trophies = newTrophies,
            duelWins = newWins,
            duelLosses = newLosses,
            totalScore = newTotalScore,
            hintBalance = newCoins
        )
        gameDao.insertOrUpdateUserStats(updated)
        updated
    }

    suspend fun deductHintCost(cost: Int): Boolean = withContext(Dispatchers.IO) {
        val currentStats = gameDao.getUserStats() ?: return@withContext false
        if (currentStats.hintBalance >= cost) {
            gameDao.insertOrUpdateUserStats(
                currentStats.copy(hintBalance = currentStats.hintBalance - cost)
            )
            true
        } else {
            false
        }
    }

    suspend fun updateUserProfile(name: String, avatar: String, flag: String, countryCode: String? = null) = withContext(Dispatchers.IO) {
        val currentStats = gameDao.getUserStats() ?: UserStatsEntity()
        val resolvedCode = countryCode ?: CountryFocus.fromFlag(flag).code
        gameDao.insertOrUpdateUserStats(
            currentStats.copy(
                userName = name.ifBlank { "بطل المعرفة" },
                selectedAvatar = avatar,
                countryFlag = flag,
                countryCode = resolvedCode
            )
        )
    }

    suspend fun updateCountryFocus(country: CountryFocus) = withContext(Dispatchers.IO) {
        val currentStats = gameDao.getUserStats() ?: UserStatsEntity()
        gameDao.insertOrUpdateUserStats(
            currentStats.copy(
                countryFlag = country.flag,
                countryCode = country.code
            )
        )
    }

    fun getSimulatedLeaderboard(currentUserStats: UserStatsEntity): List<LeaderboardUser> {
        val userScore = currentUserStats.totalScore
        val userName = currentUserStats.userName
        val userAvatar = currentUserStats.selectedAvatar
        val userFlag = currentUserStats.countryFlag
        val userRankTitle = PlayerRank.getRank(userScore).title

        // Predefined competitive players on global leaderboard
        val baseRivals = mutableListOf(
            LeaderboardUser(1, "أمين الوهراني", 6850, "أسطورة المعرفة", "👑", "🇩🇿"),
            LeaderboardUser(2, "سارة القسنطينية", 5400, "أسطورة المعرفة", "🌟", "🇩🇿"),
            LeaderboardUser(3, "ياسين الجزائري", 4600, "خبير وعبقري", "⚡", "🇩🇿"),
            LeaderboardUser(4, "كريم السطايفي", 3750, "خبير وعبقري", "🎯", "🇩🇿"),
            LeaderboardUser(5, "أحمد التونسي", 2900, "لاعب محترف", "🚀", "🇹🇳"),
            LeaderboardUser(6, "عمر المغربي", 2450, "لاعب محترف", "🦁", "🇲🇦"),
            LeaderboardUser(7, "نور التلمسانية", 1850, "لاعب محترف", "🌸", "🇩🇿"),
            LeaderboardUser(8, "طارق العنابي", 1300, "مستكشف ذكي", "🌊", "🇩🇿"),
            LeaderboardUser(9, "حمزة المصري", 820, "مستكشف ذكي", "🦅", "🇪🇬"),
            LeaderboardUser(10, "خالد الصحراوي", 450, "مبتدئ واعد", "🌴", "🇩🇿")
        )

        // Add current user and sort
        val currentEntry = LeaderboardUser(
            rank = 0,
            name = "$userName (أنت)",
            score = userScore,
            levelTitle = userRankTitle,
            avatarEmoji = userAvatar,
            countryFlag = userFlag,
            isCurrentUser = true
        )

        val combined = (baseRivals + currentEntry).sortedByDescending { it.score }
        
        return combined.mapIndexed { index, rival ->
            rival.copy(rank = index + 1)
        }
    }
}

