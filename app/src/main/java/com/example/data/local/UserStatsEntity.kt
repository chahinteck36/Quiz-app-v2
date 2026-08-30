package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_stats")
data class UserStatsEntity(
    @PrimaryKey val id: Int = 1,
    val totalScore: Int = 0,
    val highestRoundScore: Int = 0,
    val roundsPlayed: Int = 0,
    val questionsAnswered: Int = 0,
    val correctAnswers: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val hintBalance: Int = 150, // Point credits for hints
    val userName: String = "بطل المعرفة",
    val selectedAvatar: String = "🧠",
    val countryFlag: String = "🇩🇿",
    val countryCode: String = "DZ",
    val trophies: Int = 120, // Rating trophies for online duels
    val duelWins: Int = 0,
    val duelLosses: Int = 0
)

