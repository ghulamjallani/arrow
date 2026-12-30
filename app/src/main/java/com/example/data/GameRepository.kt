package com.example.data

import com.example.core.AchievementCatalog
import com.example.core.GameMode
import com.example.core.ShapeType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

class GameRepository(private val dao: GameDao) {

    val profile: Flow<PlayerProfileEntity> =
        dao.observeProfile().map { it ?: PlayerProfileEntity() }

    val settings: Flow<SettingsEntity> =
        dao.observeSettings().map { it ?: SettingsEntity() }

    val classicRecords: Flow<List<LevelRecordEntity>> =
        dao.observeLevelRecords(GameMode.CLASSIC.id)

    val totalStars: Flow<Int> = dao.observeTotalStars()

    val achievements: Flow<List<AchievementEntity>> = dao.observeAchievements()

    val dailyHistory: Flow<List<DailyHistoryEntity>> = dao.observeDailyHistory()

    suspend fun ensureInitialized() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        if (dao.getSettingsOnce() == null) {
            dao.upsertSettings(SettingsEntity())
        }
        val existingAch = dao.getAllAchievementsOnce().map { it.id }.toSet()
        val missing = AchievementCatalog.all
            .filter { it.id !in existingAch }
            .map { AchievementEntity(id = it.id) }
        if (missing.isNotEmpty()) {
            dao.upsertAchievements(missing)
        }
    }

    suspend fun getProfileOnce(): PlayerProfileEntity =
        dao.getProfileOnce() ?: PlayerProfileEntity().also { dao.upsertProfile(it) }

    suspend fun updateProfile(transform: (PlayerProfileEntity) -> PlayerProfileEntity): PlayerProfileEntity {
        val current = getProfileOnce()
        val updated = transform(current)
        dao.upsertProfile(updated)
        return updated
    }

    suspend fun getSettingsOnce(): SettingsEntity =
        dao.getSettingsOnce() ?: SettingsEntity().also { dao.upsertSettings(it) }

    suspend fun updateSettings(transform: (SettingsEntity) -> SettingsEntity): SettingsEntity {
        val current = getSettingsOnce()
        val updated = transform(current)
        dao.upsertSettings(updated)
        return updated
    }

    fun boardKey(mode: GameMode, levelNumber: Int, shape: ShapeType? = null): String =
        if (mode == GameMode.SHAPE && shape != null) {
            "shape:${shape.id}:$levelNumber"
        } else {
            "${mode.id}:$levelNumber"
        }

    suspend fun getSavedBoard(key: String): SavedBoardEntity? = dao.getSavedBoardOnce(key)

    suspend fun saveBoard(board: SavedBoardEntity) = dao.upsertSavedBoard(board)

    suspend fun clearSavedBoard(key: String) = dao.deleteSavedBoard(key)

    suspend fun recordLevelCompletion(
        levelNumber: Int,
        mode: GameMode,
        seed: Long,
        stars: Int,
        moves: Int,
        timeSeconds: Int
    ) {
        val existing = dao.getLevelRecordOnce(levelNumber, mode.id)
        val bestStars = maxOf(existing?.stars ?: 0, stars)
        val bestMoves = if (existing == null || existing.bestMoves == 0) moves else minOf(existing.bestMoves, moves)
        val bestTime = if (existing == null || existing.bestTimeSeconds == 0) timeSeconds else minOf(existing.bestTimeSeconds, timeSeconds)
        dao.upsertLevelRecord(
            LevelRecordEntity(
                levelNumber = levelNumber,
                modeId = mode.id,
                seed = seed,
                stars = bestStars,
                bestMoves = bestMoves,
                bestTimeSeconds = bestTime,
                completedAt = System.currentTimeMillis()
            )
        )
        if (mode == GameMode.DAILY) {
            dao.upsertDailyHistory(
                DailyHistoryEntity(
                    dateKey = levelNumber,
                    completed = true,
                    stars = bestStars,
                    timeSeconds = bestTime,
                    moves = bestMoves
                )
            )
        }
    }

    /**
     * Re-evaluates all 54 achievements and returns newly unlocked achievement IDs.
     */
    suspend fun evaluateAchievements(): List<String> {
        val p = getProfileOnce()
        val totalStars = dao.getTotalStarsOnce()
        val dailyCount = dao.getAllDailyHistoryOnce().count { it.completed }
        val themeCount = p.unlockedThemeIds.split(',').filter { it.isNotBlank() }.size
        val existingMap = dao.getAllAchievementsOnce().associateBy { it.id }

        val updated = ArrayList<AchievementEntity>(AchievementCatalog.all.size)
        val newlyUnlocked = mutableListOf<String>()

        for (def in AchievementCatalog.all) {
            val prev = existingMap[def.id] ?: AchievementEntity(id = def.id)
            val progress = AchievementCatalog.evaluateProgress(
                def = def,
                completedLevels = p.totalLevelsCompleted,
                perfectLevels = p.perfectLevels,
                noHintLevels = p.noHintLevels,
                arrowsEscaped = p.totalArrowsEscaped,
                fastSolves = p.fastSolves,
                totalStars = totalStars,
                currentStreak = p.currentStreak,
                dailyCompleted = dailyCount,
                zenCompleted = p.zenCompleted,
                timeCompleted = p.timeAttackCompleted,
                endlessCompleted = p.endlessCompleted,
                expertCompleted = p.expertCompleted,
                shapeCompleted = p.shapeCompleted,
                totalCoinsEarned = p.totalCoinsEarned,
                unlockedThemesCount = themeCount,
                hintsUsed = p.totalHintsUsed
            ).coerceAtMost(def.target)

            val nowUnlocked = prev.unlocked || progress >= def.target
            if (nowUnlocked && !prev.unlocked) {
                newlyUnlocked.add(def.id)
            }
            updated.add(
                prev.copy(
                    progress = progress,
                    unlocked = nowUnlocked,
                    unlockedAt = if (nowUnlocked && prev.unlockedAt == 0L) System.currentTimeMillis() else prev.unlockedAt
                )
            )
        }
        dao.upsertAchievements(updated)
        return newlyUnlocked
    }

    suspend fun claimAchievementReward(achievementId: String): Int {
        val def = AchievementCatalog.all.firstOrNull { it.id == achievementId } ?: return 0
        val current = dao.getAllAchievementsOnce().firstOrNull { it.id == achievementId } ?: return 0
        if (!current.unlocked || current.rewardClaimed) return 0
        dao.upsertAchievement(current.copy(rewardClaimed = true))
        updateProfile {
            it.copy(
                coins = it.coins + def.coinReward,
                totalCoinsEarned = it.totalCoinsEarned + def.coinReward
            )
        }
        return def.coinReward
    }

    suspend fun exportBackupJson(): String {
        val payload = BackupPayload(
            profile = getProfileOnce(),
            settings = getSettingsOnce(),
            records = dao.getAllLevelRecordsOnce(),
            achievements = dao.getAllAchievementsOnce(),
            dailyHistory = dao.getAllDailyHistoryOnce()
        )
        return BackupManager.serialize(payload)
    }

    suspend fun importBackupJson(json: String): Boolean {
        val payload = BackupManager.deserialize(json) ?: return false
        dao.clearLevelRecords()
        dao.clearAchievements()
        dao.clearDailyHistory()
        dao.clearSavedBoards()
        dao.upsertProfile(payload.profile)
        dao.upsertSettings(payload.settings)
        payload.records.forEach { dao.upsertLevelRecord(it) }
        dao.upsertAchievements(payload.achievements)
        payload.dailyHistory.forEach { dao.upsertDailyHistory(it) }
        ensureInitialized()
        return true
    }

    suspend fun resetAllProgress() {
        dao.clearLevelRecords()
        dao.clearSavedBoards()
        dao.clearDailyHistory()
        dao.clearAchievements()
        dao.clearProfile()
        ensureInitialized()
    }

    companion object {
        fun todayDateKey(): Int {
            val cal = Calendar.getInstance()
            return cal.get(Calendar.YEAR) * 10000 +
                (cal.get(Calendar.MONTH) + 1) * 100 +
                cal.get(Calendar.DAY_OF_MONTH)
        }

        fun yesterdayDateKey(): Int {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -1)
            return cal.get(Calendar.YEAR) * 10000 +
                (cal.get(Calendar.MONTH) + 1) * 100 +
                cal.get(Calendar.DAY_OF_MONTH)
        }

        fun dateKeyOffset(daysAgo: Int): Int {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            return cal.get(Calendar.YEAR) * 10000 +
                (cal.get(Calendar.MONTH) + 1) * 100 +
                cal.get(Calendar.DAY_OF_MONTH)
        }
    }
}
