package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val currentLevel: Int = 1,
    val highestUnlockedLevel: Int = 1,
    val coins: Int = 100,
    val totalCoinsEarned: Int = 100,
    val hints: Int = 5, // 5 free hints for new players
    val unlockedThemeIds: String = "classic_bw,midnight_dark",
    val selectedThemeId: String = "classic_bw",
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val lastDailyCompletedDate: Int = 0,
    val lastDailyRewardDate: Int = 0,
    val dailyRewardDay: Int = 0,
    val totalLevelsCompleted: Int = 0,
    val perfectLevels: Int = 0,
    val noHintLevels: Int = 0,
    val totalArrowsEscaped: Int = 0,
    val fastSolves: Int = 0,
    val totalHintsUsed: Int = 0,
    val zenCompleted: Int = 0,
    val timeAttackCompleted: Int = 0,
    val endlessCompleted: Int = 0,
    val endlessBestStage: Int = 0,
    val expertCompleted: Int = 0,
    val shapeCompleted: Int = 0,
    val adsRemoved: Boolean = false,
    val lastInterstitialTimestamp: Long = 0L,
    val levelsSinceInterstitial: Int = 0
)

@Entity(tableName = "level_records", primaryKeys = ["levelNumber", "modeId"])
data class LevelRecordEntity(
    val levelNumber: Int,
    val modeId: String,
    val seed: Long,
    val stars: Int,
    val bestMoves: Int,
    val bestTimeSeconds: Int,
    val completedAt: Long
)

@Entity(tableName = "saved_boards")
data class SavedBoardEntity(
    @PrimaryKey val key: String, // e.g., "classic:12", "daily:20261224", "shape:heart:1"
    val modeId: String,
    val levelNumber: Int,
    val seed: Long,
    val shapeId: String?,
    val removedIdsCsv: String,
    val moveHistoryCsv: String,
    val livesRemaining: Int,
    val movesCount: Int,
    val mistakesCount: Int,
    val hintsUsedInLevel: Int,
    val elapsedSeconds: Int,
    val updatedAt: Long
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val progress: Int = 0,
    val unlocked: Boolean = false,
    val rewardClaimed: Boolean = false,
    val unlockedAt: Long = 0L
)

@Entity(tableName = "daily_history")
data class DailyHistoryEntity(
    @PrimaryKey val dateKey: Int, // yyyyMMdd
    val completed: Boolean,
    val stars: Int,
    val timeSeconds: Int,
    val moves: Int
)

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val musicEnabled: Boolean = false,
    val sfxEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val themeModeId: String = "system",
    val languageCode: String = "en",
    val arrowThicknessScale: Float = 1.0f, // 0.75 .. 1.35
    val highContrast: Boolean = false,
    val reducedMotion: Boolean = false,
    val visualFeedbackForAudio: Boolean = false,
    val privacyConsentAccepted: Boolean = false
)
