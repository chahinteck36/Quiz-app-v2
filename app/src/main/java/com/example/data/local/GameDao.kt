package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun getQuestionCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<QuestionEntity>)

    @Query("SELECT * FROM questions WHERE difficultyLevel = :difficulty ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomQuestionsByDifficulty(difficulty: Int, limit: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE categoryId = :categoryId AND difficultyLevel = :difficulty ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomQuestionsByCategoryAndDifficulty(categoryId: String, difficulty: Int, limit: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE categoryId IN (:categoryIds) AND difficultyLevel = :difficulty ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomQuestionsByCategoriesAndDifficulty(categoryIds: List<String>, difficulty: Int, limit: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE categoryId = :categoryId ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomQuestionsByCategory(categoryId: String, limit: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE categoryId IN (:categoryIds) ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomQuestionsByCategories(categoryIds: List<String>, limit: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomQuestions(limit: Int): List<QuestionEntity>

    @Query("UPDATE questions SET timesAnswered = timesAnswered + 1, isAnsweredCorrectly = :isCorrect WHERE id = :id")
    suspend fun updateQuestionStats(id: Int, isCorrect: Boolean)

    @Query("SELECT * FROM user_stats WHERE id = 1 LIMIT 1")
    fun getUserStatsFlow(): Flow<UserStatsEntity?>

    @Query("SELECT * FROM user_stats WHERE id = 1 LIMIT 1")
    suspend fun getUserStats(): UserStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateUserStats(stats: UserStatsEntity)
}
