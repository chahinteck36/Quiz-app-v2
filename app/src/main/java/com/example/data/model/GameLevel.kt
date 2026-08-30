package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class GameDifficulty(
    val levelNumber: Int,
    val title: String,
    val emoji: String,
    val requiredScore: Int,
    val scoreMultiplier: Float,
    val color: Color,
    val timeLimitSeconds: Int,
    val description: String
) {
    EASY(1, "سهل", "🌱", 0, 1.0f, EmeraldGreen, 32, "معلومات واضحة ومباشرة (32 ثانية)"),
    MEDIUM(2, "متوسط", "⚡", 500, 1.25f, ElectricBlue, 26, "تلميحات ذكية ومستوى متوازن (26 ثانية)"),
    HARD(3, "صعب", "🔥", 1500, 1.5f, OrangeFlame, 20, "ألغاز دقيقة وتفاصيل عميقة (20 ثانية)"),
    EXPERT(4, "خبير", "👑", 3000, 2.0f, RoyalPurple, 16, "تحدي النخبة وسرعة البديهة (16 ثانية)"),
    LEGENDARY(5, "أسطوري", "🌌", 4500, 2.5f, CrimsonRed, 13, "أعمق الألغاز لأصحاب الذاكرة الخارقة (13 ثانية)");

    companion object {
        fun fromLevelNumber(level: Int): GameDifficulty {
            return entries.find { it.levelNumber == level } ?: EASY
        }
    }
}

data class PlayerRank(
    val title: String,
    val badge: String,
    val minScore: Int,
    val nextRankScore: Int
) {
    companion object {
        fun getRank(score: Int): PlayerRank {
            return when {
                score >= 5000 -> PlayerRank("أسطورة المعرفة", "👑", 5000, 10000)
                score >= 3000 -> PlayerRank("خبير وعبقري", "🎖️", 3000, 5000)
                score >= 1500 -> PlayerRank("لاعب محترف", "🥇", 1500, 3000)
                score >= 500 -> PlayerRank("مستكشف ذكي", "🥈", 500, 1500)
                else -> PlayerRank("مبتدئ واعد", "🥉", 0, 500)
            }
        }
    }
}
