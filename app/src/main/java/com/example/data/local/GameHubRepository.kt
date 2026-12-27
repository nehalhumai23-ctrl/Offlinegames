package com.example.data.local

import com.example.data.ALL_ACHIEVEMENTS
import com.example.data.Difficulty
import com.example.data.GameCatalog
import com.example.data.LeaderboardEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

class GameHubRepository(
    private val dao: GameHubDao,
    private val prefs: PreferencesManager
) {
    val preferences: Flow<HubPreferences> = prefs.preferencesFlow
    val allProfiles: Flow<List<PlayerProfileEntity>> = dao.observeProfiles()
    val topScores: Flow<List<ScoreEntryEntity>> = dao.observeTopScores()

    fun observeRecords(profileId: String): Flow<List<GameRecordEntity>> = dao.observeRecords(profileId)
    fun observeFavorites(profileId: String): Flow<List<FavoriteEntity>> = dao.observeFavorites(profileId)
    fun observeAchievements(profileId: String): Flow<List<UnlockedAchievementEntity>> = dao.observeAchievements(profileId)
    fun observeDailyProgress(profileId: String): Flow<List<DailyProgressEntity>> =
        dao.observeDailyProgress(profileId, GameCatalog.todayDateKey())

    suspend fun ensureSeeded() {
        val existingGuest = dao.getProfileById("guest_local")
        if (existingGuest == null) {
            dao.upsertProfile(
                PlayerProfileEntity(
                    id = "guest_local",
                    username = "Guest Player",
                    email = "guest@local",
                    passwordHash = "",
                    isGuest = true,
                    xp = 120,
                    streakDays = 1,
                    avatarColorIndex = 0
                )
            )
        }
        val currentScores = dao.observeTopScores().first()
        if (currentScores.isEmpty()) {
            // Seed baseline local arcade records so the leaderboard feels lively offline
            val seeds = listOf(
                Triple("NovaPulse", "flappy_bird", 420),
                Triple("CyberAce", "game_2048", 2048),
                Triple("PixelViper", "snake", 360),
                Triple("DriftKing", "car_racing", 580),
                Triple("GrandMaster", "chess", 320),
                Triple("ZenSolver", "sudoku", 490),
                Triple("NeonBeat", "piano_tiles", 640),
                Triple("HoopGhost", "basketball", 290),
                Triple("MathWizard", "math_blitz", 410),
                Triple("CardShark", "blackjack", 500)
            )
            seeds.forEach { (name, gameId, score) ->
                dao.insertScoreEntry(
                    ScoreEntryEntity(
                        profileId = "arcade_seed_$name",
                        playerName = name,
                        gameId = gameId,
                        score = score,
                        difficulty = Difficulty.MEDIUM.label,
                        playedAt = System.currentTimeMillis() - (1000L * 60 * 60 * (2..36).random())
                    )
                )
            }
        }
    }

    suspend fun registerAccount(username: String, email: String, password: String): Result<PlayerProfileEntity> {
        val cleanName = username.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Username must be at least 2 characters"))
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) return Result.failure(IllegalArgumentException("Enter a valid email address"))
        if (password.length < 4) return Result.failure(IllegalArgumentException("Password must be at least 4 characters"))

        val existing = dao.getProfileByEmail(cleanEmail)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("An account with this email already exists on this device"))
        }

        val profile = PlayerProfileEntity(
            id = "user_${UUID.randomUUID().toString().take(8)}",
            username = cleanName,
            email = cleanEmail,
            passwordHash = hashPassword(password),
            isGuest = false,
            xp = 150,
            streakDays = 1,
            avatarColorIndex = (1..5).random()
        )
        dao.upsertProfile(profile)
        prefs.setActiveProfileId(profile.id)
        return Result.success(profile)
    }

    suspend fun loginAccount(email: String, password: String): Result<PlayerProfileEntity> {
        val cleanEmail = email.trim().lowercase()
        val existing = dao.getProfileByEmail(cleanEmail)
            ?: return Result.failure(IllegalArgumentException("No local profile found for that email"))
        if (!verifyPassword(password, existing.passwordHash)) {
            return Result.failure(IllegalArgumentException("Incorrect password"))
        }
        prefs.setActiveProfileId(existing.id)
        return Result.success(existing)
    }

    suspend fun switchToGuest() {
        ensureSeeded()
        prefs.setActiveProfileId("guest_local")
    }

    suspend fun switchProfile(profileId: String) {
        prefs.setActiveProfileId(profileId)
    }

    suspend fun toggleFavorite(profileId: String, gameId: String, isCurrentlyFavorite: Boolean) {
        if (isCurrentlyFavorite) {
            dao.deleteFavorite(profileId, gameId)
        } else {
            dao.insertFavorite(FavoriteEntity(profileId = profileId, gameId = gameId))
            checkAchievements(profileId, latestScore = 0)
        }
    }

    suspend fun recordGameSession(
        profileId: String,
        gameId: String,
        score: Int,
        difficulty: Difficulty,
        levelReached: Int = 1
    ): List<String> {
        val profile = dao.getProfileById(profileId) ?: dao.getProfileById("guest_local")
        val playerName = profile?.username ?: "Guest Player"
        val prev = dao.getRecord(profileId, gameId)
        val newHigh = maxOf(prev?.highScore ?: 0, score)
        val newBestLevel = maxOf(prev?.bestLevel ?: 1, levelReached)
        dao.upsertRecord(
            GameRecordEntity(
                profileId = profileId,
                gameId = gameId,
                highScore = newHigh,
                lastScore = score,
                playCount = (prev?.playCount ?: 0) + 1,
                bestLevel = newBestLevel,
                lastPlayedAt = System.currentTimeMillis()
            )
        )
        if (score > 0) {
            dao.insertScoreEntry(
                ScoreEntryEntity(
                    profileId = profileId,
                    playerName = playerName,
                    gameId = gameId,
                    score = score,
                    difficulty = difficulty.label
                )
            )
        }

        // XP reward
        val xpEarned = (15 + (score / 25).coerceAtMost(80))
        dao.addXp(profileId, xpEarned)

        // Daily challenge check
        val dateKey = GameCatalog.todayDateKey()
        val dailyChallenges = GameCatalog.dailyChallenges()
        var dailyNewlyCompleted = false
        dailyChallenges.filter { it.gameId == gameId }.forEach { ch ->
            val currentList = dao.observeDailyProgress(profileId, dateKey).first()
            val prevCh = currentList.firstOrNull { it.challengeId == ch.id }
            val wasDone = prevCh?.completed == true
            val isNowDone = wasDone || score >= ch.targetScore
            dao.upsertDailyProgress(
                DailyProgressEntity(
                    profileId = profileId,
                    challengeDateKey = dateKey,
                    challengeId = ch.id,
                    bestScore = maxOf(prevCh?.bestScore ?: 0, score),
                    completed = isNowDone
                )
            )
            if (!wasDone && isNowDone) {
                dao.addXp(profileId, ch.xpReward)
                dailyNewlyCompleted = true
            }
        }

        return checkAchievements(profileId, score, dailyNewlyCompleted)
    }

    private suspend fun checkAchievements(
        profileId: String,
        latestScore: Int,
        dailyCompleted: Boolean = false
    ): List<String> {
        val records = dao.observeRecords(profileId).first()
        val favs = dao.observeFavorites(profileId).first()
        val uniqueGames = records.size
        val totalPlays = records.sumOf { it.playCount }
        val maxScore = maxOf(latestScore, records.maxOfOrNull { it.highScore } ?: 0)

        val eligible = mutableListOf<String>()
        if (totalPlays >= 1) eligible += "first_play"
        if (uniqueGames >= 5) eligible += "explorer_5"
        if (uniqueGames >= 15) eligible += "explorer_15"
        if (uniqueGames >= 30) eligible += "explorer_30"
        if (maxScore >= 100) eligible += "score_100"
        if (maxScore >= 500) eligible += "score_500"
        if (maxScore >= 1000) eligible += "score_1000"
        if (favs.size >= 3) eligible += "fav_3"
        if (favs.size >= 10) eligible += "fav_10"
        if (dailyCompleted) eligible += "daily_done"
        if (totalPlays >= 10) eligible += "play_10"
        if (totalPlays >= 50) eligible += "play_50"

        val unlockedNow = mutableListOf<String>()
        for (achId in eligible) {
            val inserted = dao.insertAchievement(
                UnlockedAchievementEntity(profileId = profileId, achievementId = achId)
            )
            if (inserted != -1L) {
                val def = ALL_ACHIEVEMENTS.firstOrNull { it.id == achId }
                if (def != null) {
                    dao.addXp(profileId, def.xpReward)
                    unlockedNow += def.title
                }
            }
        }
        return unlockedNow
    }

    suspend fun setSoundEnabled(enabled: Boolean) = prefs.setSoundEnabled(enabled)
    suspend fun setMusicEnabled(enabled: Boolean) = prefs.setMusicEnabled(enabled)
    suspend fun setHapticsEnabled(enabled: Boolean) = prefs.setHapticsEnabled(enabled)
    suspend fun setDefaultDifficulty(difficulty: Difficulty) = prefs.setDefaultDifficulty(difficulty)

    fun buildLeaderboardEntries(raw: List<ScoreEntryEntity>, activeProfileId: String): List<LeaderboardEntry> {
        return raw.sortedByDescending { it.score }
            .take(25)
            .mapIndexed { idx, entry ->
                val game = GameCatalog.byId[entry.gameId]
                LeaderboardEntry(
                    rank = idx + 1,
                    playerName = entry.playerName,
                    gameId = entry.gameId,
                    gameTitle = game?.title ?: entry.gameId,
                    score = entry.score,
                    isCurrentPlayer = entry.profileId == activeProfileId,
                    badge = when (idx) {
                        0 -> "GOLD"
                        1 -> "SILVER"
                        2 -> "BRONZE"
                        else -> entry.difficulty.uppercase()
                    }
                )
            }
    }

    private fun hashPassword(password: String): String {
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val salt = saltBytes.joinToString("") { "%02x".format(it) }
        val hash = sha256("$salt:$password")
        return "$salt$$hash"
    }

    private fun verifyPassword(password: String, stored: String): Boolean {
        val parts = stored.split("$")
        if (parts.size != 2) return false
        val expected = sha256("${parts[0]}:$password")
        return MessageDigest.isEqual(expected.toByteArray(), parts[1].toByteArray())
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
