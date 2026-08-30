package com.example.data.model

data class Question(
    val id: Int,
    val category: GameCategory,
    val difficulty: GameDifficulty,
    val clues: List<String>,
    val extraClue: String,
    val correctAnswer: String,
    val options: List<String>,
    val explanation: String
)

data class LeaderboardUser(
    val rank: Int,
    val name: String,
    val score: Int,
    val levelTitle: String,
    val avatarEmoji: String,
    val countryFlag: String,
    val isCurrentUser: Boolean = false
)

enum class HintType(val title: String, val cost: Int, val emoji: String, val description: String) {
    FIFTY_FIFTY("حذف إجابتين", 30, "✂️", "يحذف اختيارين خاطئين ويترك الإجابة الصحيحة وخياراً واحداً"),
    FIRST_LETTER("أول حرف", 25, "🔤", "يكشف الحرف الأول من الإجابة الصحيحة"),
    EXTRA_CLUE("معلومة إضافية", 20, "🔍", "يكشف دليلاً إضافياً قوياً حول الشيء المطلوب"),
    FREEZE_TIMER("تجميد المؤقت", 15, "⏳", "يوقف عداد الوقت لمنحك فرصة للتفكير والتركيز بهدوء")
}
