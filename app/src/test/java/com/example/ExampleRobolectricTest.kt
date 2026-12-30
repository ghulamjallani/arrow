package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.AchievementCatalog
import com.example.core.GameMode
import com.example.data.AppDatabase
import com.example.data.GameRepository
import com.example.data.SavedBoardEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: GameRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = GameRepository(db.gameDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name matches Arrow Escape`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Arrow Escape", context.getString(R.string.app_name))
    }

    @Test
    fun `initialization seeds 5 free hints and all 54 achievements`() = runTest {
        repo.ensureInitialized()
        val profile = repo.getProfileOnce()
        assertEquals(5, profile.hints)
        assertEquals(1, profile.currentLevel)
        assertEquals(AchievementCatalog.all.size, db.gameDao().getAllAchievementsOnce().size)
    }

    @Test
    fun `saved board state persists and restores accurately`() = runTest {
        repo.ensureInitialized()
        val key = repo.boardKey(GameMode.CLASSIC, 7)
        val board = SavedBoardEntity(
            key = key,
            modeId = GameMode.CLASSIC.id,
            levelNumber = 7,
            seed = 12345L,
            shapeId = null,
            removedIdsCsv = "1,3,4",
            moveHistoryCsv = "1,3,4",
            livesRemaining = 2,
            movesCount = 4,
            mistakesCount = 1,
            hintsUsedInLevel = 1,
            elapsedSeconds = 37,
            updatedAt = System.currentTimeMillis()
        )
        repo.saveBoard(board)

        val restored = repo.getSavedBoard(key)
        assertNotNull(restored)
        assertEquals("1,3,4", restored!!.removedIdsCsv)
        assertEquals(2, restored.livesRemaining)
        assertEquals(37, restored.elapsedSeconds)
    }

    @Test
    fun `backup export and import round-trips full progress`() = runTest {
        repo.ensureInitialized()
        repo.updateProfile { it.copy(currentLevel = 18, coins = 640, hints = 9, totalLevelsCompleted = 17, perfectLevels = 12) }
        repo.recordLevelCompletion(1, GameMode.CLASSIC, 100L, stars = 3, moves = 2, timeSeconds = 8)
        val unlocked = repo.evaluateAchievements()
        assertTrue(unlocked.contains("first_escape"))

        val json = repo.exportBackupJson()
        repo.resetAllProgress()
        assertEquals(1, repo.getProfileOnce().currentLevel)

        val ok = repo.importBackupJson(json)
        assertTrue(ok)
        val restored = repo.getProfileOnce()
        assertEquals(18, restored.currentLevel)
        assertEquals(640, restored.coins)
        assertEquals(9, restored.hints)
        assertEquals(12, restored.perfectLevels)
    }
}
