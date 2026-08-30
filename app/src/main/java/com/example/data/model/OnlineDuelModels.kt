package com.example.data.model

data class OnlineOpponent(
    val id: String,
    val name: String,
    val avatar: String,
    val countryFlag: String,
    val countryName: String,
    val trophies: Int,
    val rankTitle: String,
    val pingMs: Int = 42
) {
    companion object {
        val SAMPLE_RIVALS = listOf(
            OnlineOpponent("p1", "فيصل العتيبي", "🦁", "🇸🇦", "السعودية", 1850, "أسطورة المعرفة", 35),
            OnlineOpponent("p2", "أحمد الشناوي", "🦅", "🇪🇬", "مصر", 1620, "خبير وعبقري", 42),
            OnlineOpponent("p3", "أمين الجزائري", "👑", "🇩🇿", "الجزائر", 2100, "أسطورة المعرفة", 28),
            OnlineOpponent("p4", "يوسف الفاسي", "🌟", "🇲🇦", "المغرب", 1480, "خبير وعبقري", 45),
            OnlineOpponent("p5", "طارق التونسي", "⚡", "🇹🇳", "تونس", 1320, "لاعب محترف", 39),
            OnlineOpponent("p6", "عمر البغدادي", "🎯", "🇮🇶", "العراق", 1540, "خبير وعبقري", 48),
            OnlineOpponent("p7", "سالم الظاهري", "🚀", "🇦🇪", "الإمارات", 1790, "أسطورة المعرفة", 32),
            OnlineOpponent("p8", "محمود القدسي", "🕊️", "🇵🇸", "فلسطين", 1950, "أسطورة المعرفة", 40),
            OnlineOpponent("p9", "حمزة الأردني", "🌴", "🇯🇴", "الأردن", 1210, "لاعب محترف", 46),
            OnlineOpponent("p10", "كريم الشامي", "🌸", "🇸🇾", "سوريا", 1430, "خبير وعبقري", 52)
        )

        fun getRandomOpponent(userTrophies: Int = 120): OnlineOpponent {
            val base = SAMPLE_RIVALS.random()
            val adjustedTrophies = maxOf(50, userTrophies + (-40..60).random())
            val ping = (28..65).random()
            return base.copy(trophies = adjustedTrophies, pingMs = ping)
        }
    }
}

enum class MatchmakingMode {
    QUICK_MATCH,
    CREATE_ROOM,
    JOIN_ROOM
}

enum class OnlineDuelStatus {
    IDLE,
    SEARCHING,
    OPPONENT_FOUND,
    IN_PROGRESS,
    ROUND_TRANSITION,
    MATCH_FINISHED
}

data class LiveReaction(
    val emoji: String,
    val sender: String, // "player" or "opponent"
    val timestamp: Long = System.currentTimeMillis()
)

data class OnlineDuelMatchState(
    val status: OnlineDuelStatus = OnlineDuelStatus.IDLE,
    val roomCode: String = "",
    val isRealOnlineMatch: Boolean = true,
    val isHost: Boolean = false,
    val matchmakingMode: MatchmakingMode = MatchmakingMode.QUICK_MATCH,
    val opponent: OnlineOpponent? = null,
    val questions: List<Question> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val remainingSeconds: Int = 20,
    val totalTimeSeconds: Int = 20,
    
    // Player State
    val playerScore: Int = 0,
    val playerSelectedOption: String? = null,
    val playerIsCorrect: Boolean? = null,
    val playerAnswerTimeSec: Float = 0f,
    val playerStreak: Int = 0,
    val playerEliminatedOptions: Set<String> = emptySet(),
    val playerRoundResults: List<Boolean> = emptyList(),
    
    // Opponent State
    val opponentScore: Int = 0,
    val opponentHasAnswered: Boolean = false,
    val opponentIsCorrect: Boolean? = null,
    val opponentStreak: Int = 0,
    val opponentStatusText: String = "المنافس يفكر... 💭",
    val opponentRoundResults: List<Boolean> = emptyList(),

    // Reactions
    val activeReactions: List<LiveReaction> = emptyList(),

    // Match Finish Summary
    val earnedTrophies: Int = 0,
    val earnedCoins: Int = 0,
    val earnedXp: Int = 0,
    val isWin: Boolean = false,
    val isDraw: Boolean = false
) {
    val currentQuestion: Question?
        get() = questions.getOrNull(currentQuestionIndex)

    val isLastQuestion: Boolean
        get() = currentQuestionIndex >= questions.size - 1
}
