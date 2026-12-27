package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet

enum class GameCategory(
    val displayName: String,
    val shortName: String,
    val accentHex: Long,
    val accentColor: Color,
    val tagline: String
) {
    PUZZLE("Puzzle Games", "Puzzle", 0xFFA855F7, NeonPurple, "Logic, grids & clever riddles"),
    ARCADE("Arcade Games", "Arcade", 0xFF06B6D4, NeonCyan, "Classic high-score action"),
    RACING("Racing Games", "Racing", 0xFFF43F5E, NeonCoral, "Drift, speed & overtake"),
    SPORTS("Sports Games", "Sports", 0xFF10B981, NeonEmerald, "Strikes, hoops & rallies"),
    CASUAL("Casual Games", "Casual", 0xFF3B82F6, NeonBlue, "Board classics & quick fun"),
    STRATEGY("Strategy Games", "Strategy", 0xFF7C3AED, NeonViolet, "Outthink & conquer"),
    CARD("Card Games", "Cards", 0xFFEC4899, NeonPink, "Decks, hands & bets"),
    REFLEX("Reflex Games", "Reflex", 0xFFF59E0B, NeonAmber, "Test raw speed & timing"),
    PLATFORMER("Platformers", "Platform", 0xFF84CC16, NeonLime, "Jump, climb & flip gravity"),
    ADVENTURE("Adventure", "Adventure", 0xFF06B6D4, NeonCyan, "Quests, mining & lasers"),
    EDUCATIONAL("Educational", "Edu", 0xFF3B82F6, NeonBlue, "Math, words & trivia")
}

enum class Difficulty(val label: String, val speedMultiplier: Float, val scoreMultiplier: Float) {
    EASY("Easy", 0.8f, 1.0f),
    MEDIUM("Medium", 1.0f, 1.5f),
    HARD("Hard", 1.32f, 2.2f)
}

enum class GameThumbStyle {
    GRID, BLOCKS, CARDS, RACER, BALL, SHIP, SNAKE, TOWER, MAZE, BRAIN,
    TROPHY, TARGET, DICE, CHESS, WAVE, LOCK, ROCKET, GEM, CLOCK, TEXT
}

data class GameDefinition(
    val id: String,
    val title: String,
    val category: GameCategory,
    val shortDesc: String,
    val instructions: String,
    val controlsHint: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val thumbStyle: GameThumbStyle,
    val isFeatured: Boolean = false,
    val isTrending: Boolean = false,
    val rating: Float = 4.6f,
    val playsLabel: String = "12k",
    val levelCount: Int = 10,
    val supportsOffline: Boolean = true,
    val tag: String = "CLASSIC",
    val variant: String = "default"
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val xpReward: Int,
    val accent: Color
)

data class DailyChallenge(
    val id: String,
    val gameId: String,
    val title: String,
    val subtitle: String,
    val targetScore: Int,
    val xpReward: Int
)

data class LeaderboardEntry(
    val rank: Int,
    val playerName: String,
    val gameId: String,
    val gameTitle: String,
    val score: Int,
    val isCurrentPlayer: Boolean,
    val badge: String
)

enum class HubTab(val label: String) {
    HOME("Home"),
    CATEGORIES("Categories"),
    SEARCH("Search"),
    FAVORITES("Favorites"),
    PROFILE("Profile")
}

val ALL_ACHIEVEMENTS = listOf(
    AchievementDef("first_play", "First Spark", "Play your first mini-game", 50, NeonCyan),
    AchievementDef("explorer_5", "Arcade Explorer", "Try 5 different games", 100, NeonPurple),
    AchievementDef("explorer_15", "Game Hopper", "Try 15 different games", 250, NeonBlue),
    AchievementDef("explorer_30", "Hub Legend", "Play 30 different mini-games", 500, NeonPink),
    AchievementDef("score_100", "Century Club", "Score 100+ in any game", 80, NeonEmerald),
    AchievementDef("score_500", "Neon Striker", "Score 500+ in any game", 200, NeonAmber),
    AchievementDef("score_1000", "High Roller", "Reach 1,000+ points in a game", 400, NeonCoral),
    AchievementDef("fav_3", "Curator", "Save 3 favorite games", 75, NeonPink),
    AchievementDef("fav_10", "VIP Shelf", "Save 10 favorite games", 200, NeonPurple),
    AchievementDef("daily_done", "Daily Grinder", "Beat a daily challenge", 150, NeonLime),
    AchievementDef("play_10", "Arcade Regular", "Complete 10 total sessions", 150, NeonCyan),
    AchievementDef("play_50", "Unstoppable", "Complete 50 total sessions", 450, NeonAmber)
)
