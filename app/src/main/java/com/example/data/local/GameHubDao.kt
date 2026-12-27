package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameHubDao {

    // Profiles
    @Query("SELECT * FROM player_profiles ORDER BY isGuest DESC, createdAt ASC")
    fun observeProfiles(): Flow<List<PlayerProfileEntity>>

    @Query("SELECT * FROM player_profiles WHERE id = :id LIMIT 1")
    suspend fun getProfileById(id: String): PlayerProfileEntity?

    @Query("SELECT * FROM player_profiles WHERE LOWER(email) = LOWER(:email) AND isGuest = 0 LIMIT 1")
    suspend fun getProfileByEmail(email: String): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("UPDATE player_profiles SET xp = xp + :delta WHERE id = :profileId")
    suspend fun addXp(profileId: String, delta: Int)

    // Records
    @Query("SELECT * FROM game_records WHERE profileId = :profileId ORDER BY lastPlayedAt DESC")
    fun observeRecords(profileId: String): Flow<List<GameRecordEntity>>

    @Query("SELECT * FROM game_records WHERE profileId = :profileId AND gameId = :gameId LIMIT 1")
    suspend fun getRecord(profileId: String, gameId: String): GameRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: GameRecordEntity)

    // Favorites
    @Query("SELECT * FROM favorites WHERE profileId = :profileId ORDER BY savedAt DESC")
    fun observeFavorites(profileId: String): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(fav: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE profileId = :profileId AND gameId = :gameId")
    suspend fun deleteFavorite(profileId: String, gameId: String)

    // Score history & Leaderboard
    @Insert
    suspend fun insertScoreEntry(entry: ScoreEntryEntity)

    @Query("SELECT * FROM score_history ORDER BY score DESC LIMIT 50")
    fun observeTopScores(): Flow<List<ScoreEntryEntity>>

    @Query("SELECT * FROM score_history WHERE gameId = :gameId ORDER BY score DESC LIMIT 20")
    fun observeTopScoresForGame(gameId: String): Flow<List<ScoreEntryEntity>>

    // Achievements
    @Query("SELECT * FROM unlocked_achievements WHERE profileId = :profileId")
    fun observeAchievements(profileId: String): Flow<List<UnlockedAchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievement(ach: UnlockedAchievementEntity): Long

    // Daily Challenges
    @Query("SELECT * FROM daily_progress WHERE profileId = :profileId AND challengeDateKey = :dateKey")
    fun observeDailyProgress(profileId: String, dateKey: String): Flow<List<DailyProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyProgress(progress: DailyProgressEntity)
}
