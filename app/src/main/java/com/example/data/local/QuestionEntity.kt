package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.GameCategory
import com.example.data.model.GameDifficulty
import com.example.data.model.Question

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val categoryId: String,
    val difficultyLevel: Int,
    val clue1: String,
    val clue2: String,
    val clue3: String,
    val extraClue: String,
    val correctAnswer: String,
    val wrong1: String,
    val wrong2: String,
    val wrong3: String,
    val explanation: String,
    val timesAnswered: Int = 0,
    val isAnsweredCorrectly: Boolean = false
) {
    fun toDomain(): Question {
        val allOptions = listOf(correctAnswer, wrong1, wrong2, wrong3).shuffled()
        return Question(
            id = id,
            category = GameCategory.fromId(categoryId),
            difficulty = GameDifficulty.fromLevelNumber(difficultyLevel),
            clues = listOf(clue1, clue2, clue3).filter { it.isNotBlank() },
            extraClue = extraClue,
            correctAnswer = correctAnswer,
            options = allOptions,
            explanation = explanation
        )
    }
}
