package com.example.core

import androidx.compose.runtime.Immutable

enum class AchievementCategory(val title: String) {
    PROGRESS("Progression"),
    MASTERY("Mastery"),
    STREAK("Streaks"),
    MODES("Game Modes"),
    COLLECTION("Collection")
}

@Immutable
data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val category: AchievementCategory,
    val target: Int,
    val coinReward: Int
)

/**
 * 54 original offline achievements tracked automatically from Room player stats.
 */
object AchievementCatalog {
    val all: List<AchievementDef> = listOf(
        // Progression (16)
        AchievementDef("first_escape", "First Escape", "Complete your first level", AchievementCategory.PROGRESS, 1, 25),
        AchievementDef("lvl_5", "Warming Up", "Complete 5 levels", AchievementCategory.PROGRESS, 5, 30),
        AchievementDef("lvl_10", "Tutorial Graduate", "Complete 10 levels", AchievementCategory.PROGRESS, 10, 50),
        AchievementDef("lvl_25", "Pathfinder", "Complete 25 levels", AchievementCategory.PROGRESS, 25, 60),
        AchievementDef("lvl_50", "Easy Cleared", "Complete 50 levels", AchievementCategory.PROGRESS, 50, 80),
        AchievementDef("lvl_100", "Century Solver", "Complete 100 levels", AchievementCategory.PROGRESS, 100, 120),
        AchievementDef("lvl_150", "Normal Cleared", "Complete 150 levels", AchievementCategory.PROGRESS, 150, 150),
        AchievementDef("lvl_250", "Grid Tactician", "Complete 250 levels", AchievementCategory.PROGRESS, 250, 180),
        AchievementDef("lvl_500", "Maze Architect", "Complete 500 levels", AchievementCategory.PROGRESS, 500, 250),
        AchievementDef("lvl_750", "Sharp Eye", "Complete 750 levels", AchievementCategory.PROGRESS, 750, 300),
        AchievementDef("lvl_1000", "Grand Solver", "Complete 1,000 levels", AchievementCategory.PROGRESS, 1000, 400),
        AchievementDef("lvl_2000", "Expert Navigator", "Complete 2,000 levels", AchievementCategory.PROGRESS, 2000, 500),
        AchievementDef("lvl_3000", "Master Mind", "Complete 3,000 levels", AchievementCategory.PROGRESS, 3000, 600),
        AchievementDef("lvl_5000", "Master Cleared", "Complete 5,000 levels", AchievementCategory.PROGRESS, 5000, 800),
        AchievementDef("lvl_7500", "Mythic Pathfinder", "Complete 7,500 levels", AchievementCategory.PROGRESS, 7500, 1000),
        AchievementDef("lvl_10000", "Ten-Thousand Club", "Complete 10,000 levels", AchievementCategory.PROGRESS, 10000, 1500),
        AchievementDef("lvl_15000", "Legendary Escape", "Complete all 15,000 stages", AchievementCategory.PROGRESS, 15000, 3000),

        // Mastery (14)
        AchievementDef("perfect_1", "Perfect Escape", "Finish a level with all 3 lives", AchievementCategory.MASTERY, 1, 25),
        AchievementDef("perfect_10", "Clean Hands", "Finish 10 levels without mistakes", AchievementCategory.MASTERY, 10, 60),
        AchievementDef("perfect_25", "Precision", "Finish 25 levels without mistakes", AchievementCategory.MASTERY, 25, 100),
        AchievementDef("perfect_50", "Flawless Run", "Finish 50 levels without mistakes", AchievementCategory.MASTERY, 50, 150),
        AchievementDef("perfect_100", "Untouchable", "Finish 100 levels without mistakes", AchievementCategory.MASTERY, 100, 250),
        AchievementDef("no_hint_10", "Pure Logic", "Solve 10 levels without using hints", AchievementCategory.MASTERY, 10, 50),
        AchievementDef("no_hint_50", "No Hint Challenge", "Solve 50 levels without using hints", AchievementCategory.MASTERY, 50, 140),
        AchievementDef("no_hint_100", "Unassisted Mind", "Solve 100 levels without using hints", AchievementCategory.MASTERY, 100, 240),
        AchievementDef("arrows_100", "Arrow Clearer", "Escape 100 arrows", AchievementCategory.MASTERY, 100, 40),
        AchievementDef("arrows_1000", "Flow State", "Escape 1,000 arrows", AchievementCategory.MASTERY, 1000, 120),
        AchievementDef("arrows_5000", "Unstoppable", "Escape 5,000 arrows", AchievementCategory.MASTERY, 5000, 250),
        AchievementDef("arrows_10000", "Vector Legend", "Escape 10,000 arrows", AchievementCategory.MASTERY, 10000, 400),
        AchievementDef("speed_master", "Speed Master", "Solve a level in under 15 seconds", AchievementCategory.MASTERY, 1, 50),
        AchievementDef("stars_100", "Star Collector", "Earn 100 total stars", AchievementCategory.MASTERY, 100, 120),

        // Streaks (8)
        AchievementDef("streak_3", "Three-Day Habit", "Reach a 3-day daily streak", AchievementCategory.STREAK, 3, 40),
        AchievementDef("streak_7", "Seven-Day Streak", "Reach a 7-day daily streak", AchievementCategory.STREAK, 7, 100),
        AchievementDef("streak_14", "Fortnight Focus", "Reach a 14-day daily streak", AchievementCategory.STREAK, 14, 180),
        AchievementDef("streak_30", "Thirty-Day Streak", "Reach a 30-day daily streak", AchievementCategory.STREAK, 30, 350),
        AchievementDef("daily_1", "Daily Explorer", "Complete 1 Daily Challenge", AchievementCategory.STREAK, 1, 30),
        AchievementDef("daily_7", "Daily Regular", "Complete 7 Daily Challenges", AchievementCategory.STREAK, 7, 90),
        AchievementDef("daily_30", "Daily Devotee", "Complete 30 Daily Challenges", AchievementCategory.STREAK, 30, 250),
        AchievementDef("daily_100", "Daily Legend", "Complete 100 Daily Challenges", AchievementCategory.STREAK, 100, 500),

        // Modes (8)
        AchievementDef("zen_5", "Inner Calm", "Complete 5 Zen Mode puzzles", AchievementCategory.MODES, 5, 40),
        AchievementDef("zen_25", "Zen Master", "Complete 25 Zen Mode puzzles", AchievementCategory.MODES, 25, 100),
        AchievementDef("time_1", "Against the Clock", "Win 1 Time Attack puzzle", AchievementCategory.MODES, 1, 40),
        AchievementDef("time_10", "Sprinter", "Win 10 Time Attack puzzles", AchievementCategory.MODES, 10, 110),
        AchievementDef("endless_5", "Deep Dive", "Clear 5 Endless stages", AchievementCategory.MODES, 5, 50),
        AchievementDef("endless_20", "Infinite Runner", "Clear 20 Endless stages", AchievementCategory.MODES, 20, 160),
        AchievementDef("expert_1", "Edge Walker", "Beat 1 Expert Mode puzzle", AchievementCategory.MODES, 1, 70),
        AchievementDef("shape_5", "Silhouette Artist", "Complete 5 Shape Mode puzzles", AchievementCategory.MODES, 5, 80),

        // Collection & Economy (8)
        AchievementDef("coins_500", "Coin Pouch", "Accumulate 500 total coins earned", AchievementCategory.COLLECTION, 500, 50),
        AchievementDef("coins_2000", "Vault Keeper", "Accumulate 2,000 total coins earned", AchievementCategory.COLLECTION, 2000, 120),
        AchievementDef("coins_5000", "Golden Treasury", "Accumulate 5,000 total coins earned", AchievementCategory.COLLECTION, 5000, 250),
        AchievementDef("theme_2", "Style Shift", "Unlock 2 themes", AchievementCategory.COLLECTION, 2, 40),
        AchievementDef("theme_5", "Curator", "Unlock 5 themes", AchievementCategory.COLLECTION, 5, 100),
        AchievementDef("theme_all", "Complete Gallery", "Unlock all 10 themes", AchievementCategory.COLLECTION, 10, 300),
        AchievementDef("hint_used_1", "Smart Move", "Use your first hint", AchievementCategory.COLLECTION, 1, 15),
        AchievementDef("master_solver", "Master Solver", "Earn 300 total stars", AchievementCategory.COLLECTION, 300, 300)
    )

    fun evaluateProgress(
        def: AchievementDef,
        completedLevels: Int,
        perfectLevels: Int,
        noHintLevels: Int,
        arrowsEscaped: Int,
        fastSolves: Int,
        totalStars: Int,
        currentStreak: Int,
        dailyCompleted: Int,
        zenCompleted: Int,
        timeCompleted: Int,
        endlessCompleted: Int,
        expertCompleted: Int,
        shapeCompleted: Int,
        totalCoinsEarned: Int,
        unlockedThemesCount: Int,
        hintsUsed: Int
    ): Int = when (def.id) {
        "first_escape", "lvl_5", "lvl_10", "lvl_25", "lvl_50", "lvl_100", "lvl_150",
        "lvl_250", "lvl_500", "lvl_750", "lvl_1000", "lvl_2000", "lvl_3000",
        "lvl_5000", "lvl_7500", "lvl_10000", "lvl_15000" -> completedLevels
        "perfect_1", "perfect_10", "perfect_25", "perfect_50", "perfect_100" -> perfectLevels
        "no_hint_10", "no_hint_50", "no_hint_100" -> noHintLevels
        "arrows_100", "arrows_1000", "arrows_5000", "arrows_10000" -> arrowsEscaped
        "speed_master" -> fastSolves
        "stars_100", "master_solver" -> totalStars
        "streak_3", "streak_7", "streak_14", "streak_30" -> currentStreak
        "daily_1", "daily_7", "daily_30", "daily_100" -> dailyCompleted
        "zen_5", "zen_25" -> zenCompleted
        "time_1", "time_10" -> timeCompleted
        "endless_5", "endless_20" -> endlessCompleted
        "expert_1" -> expertCompleted
        "shape_5" -> shapeCompleted
        "coins_500", "coins_2000", "coins_5000" -> totalCoinsEarned
        "theme_2", "theme_5", "theme_all" -> unlockedThemesCount
        "hint_used_1" -> hintsUsed
        else -> 0
    }
}
