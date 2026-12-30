package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    // Player Profile
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    // Settings
    @Query("SELECT * FROM settings WHERE id = 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun getSettingsOnce(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SettingsEntity)

    // Level Records
    @Query("SELECT * FROM level_records WHERE modeId = :modeId ORDER BY levelNumber ASC")
    fun observeLevelRecords(modeId: String): Flow<List<LevelRecordEntity>>

    @Query("SELECT * FROM level_records")
    suspend fun getAllLevelRecordsOnce(): List<LevelRecordEntity>

    @Query("SELECT * FROM level_records WHERE levelNumber = :levelNumber AND modeId = :modeId")
    suspend fun getLevelRecordOnce(levelNumber: Int, modeId: String): LevelRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevelRecord(record: LevelRecordEntity)

    @Query("SELECT COALESCE(SUM(stars), 0) FROM level_records")
    fun observeTotalStars(): Flow<Int>

    @Query("SELECT COALESCE(SUM(stars), 0) FROM level_records")
    suspend fun getTotalStarsOnce(): Int

    // Saved Boards (exact puzzle state restore)
    @Query("SELECT * FROM saved_boards WHERE `key` = :key")
    suspend fun getSavedBoardOnce(key: String): SavedBoardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedBoard(board: SavedBoardEntity)

    @Query("DELETE FROM saved_boards WHERE `key` = :key")
    suspend fun deleteSavedBoard(key: String)

    // Achievements
    @Query("SELECT * FROM achievements")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAllAchievementsOnce(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(items: List<AchievementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(item: AchievementEntity)

    // Daily History
    @Query("SELECT * FROM daily_history ORDER BY dateKey DESC")
    fun observeDailyHistory(): Flow<List<DailyHistoryEntity>>

    @Query("SELECT * FROM daily_history")
    suspend fun getAllDailyHistoryOnce(): List<DailyHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyHistory(entry: DailyHistoryEntity)

    @Query("DELETE FROM player_profile")
    suspend fun clearProfile()

    @Query("DELETE FROM level_records")
    suspend fun clearLevelRecords()

    @Query("DELETE FROM saved_boards")
    suspend fun clearSavedBoards()

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()

    @Query("DELETE FROM daily_history")
    suspend fun clearDailyHistory()
}
