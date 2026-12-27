package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profiles")
data class PlayerProfileEntity(
    @PrimaryKey val id: String,
    val username: String,
    val email: String,
    val passwordHash: String,
    val isGuest: Boolean,
    val xp: Int = 0,
    val streakDays: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val avatarColorIndex: Int = 0
)

@Entity(tableName = "game_records", primaryKeys = ["profileId", "gameId"])
data class GameRecordEntity(
    val profileId: String,
    val gameId: String,
    val highScore: Int = 0,
    val lastScore: Int = 0,
    val playCount: Int = 0,
    val bestLevel: Int = 1,
    val lastPlayedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites", primaryKeys = ["profileId", "gameId"])
data class FavoriteEntity(
    val profileId: String,
    val gameId: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "score_history")
data class ScoreEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val profileId: String,
    val playerName: String,
    val gameId: String,
    val score: Int,
    val difficulty: String,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "unlocked_achievements", primaryKeys = ["profileId", "achievementId"])
data class UnlockedAchievementEntity(
    val profileId: String,
    val achievementId: String,
    val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_progress", primaryKeys = ["profileId", "challengeDateKey", "challengeId"])
data class DailyProgressEntity(
    val profileId: String,
    val challengeDateKey: String,
    val challengeId: String,
    val bestScore: Int,
    val completed: Boolean,
    val completedAt: Long = System.currentTimeMillis()
)
