package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlayerProfileEntity::class,
        GameRecordEntity::class,
        FavoriteEntity::class,
        ScoreEntryEntity::class,
        UnlockedAchievementEntity::class,
        DailyProgressEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GameHubDatabase : RoomDatabase() {
    abstract fun gameHubDao(): GameHubDao

    companion object {
        @Volatile
        private var INSTANCE: GameHubDatabase? = null

        fun getInstance(context: Context): GameHubDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameHubDatabase::class.java,
                    "mini_games_hub.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
