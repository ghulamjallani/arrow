package com.example

import com.example.core.AchievementCatalog
import com.example.core.ArrowPath
import com.example.core.DifficultyTier
import com.example.core.Direction
import com.example.core.GameMode
import com.example.core.GridPoint
import com.example.core.PuzzleGenerator
import com.example.core.PuzzleLevel
import com.example.core.PuzzleSolver
import com.example.core.ShapeType
import com.example.monetization.AdsController
import com.example.rankings.sortedByRank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleEngineTest {

    @Test
    fun `collision detection identifies clear and blocked arrows`() {
        val blocker = ArrowPath(
            id = 1,
            cells = listOf(GridPoint(3, 0), GridPoint(3, 1), GridPoint(3, 2)),
            exitDirection = Direction.DOWN
        )
        val blocked = ArrowPath(
            id = 2,
            cells = listOf(GridPoint(0, 1), GridPoint(1, 1)),
            exitDirection = Direction.RIGHT
        )
        val occ = PuzzleSolver.buildOccupancy(listOf(blocker, blocked))

        val rBlocked = PuzzleSolver.checkEscape(blocked, 5, 5, occ)
        assertTrue(rBlocked.isBlocked)
        assertEquals(1, rBlocked.blockerArrowId)
        assertEquals(GridPoint(3, 1), rBlocked.blockerCell)
        assertEquals(1, rBlocked.freeSteps)

        val rBlocker = PuzzleSolver.checkEscape(blocker, 5, 5, occ)
        assertFalse(rBlocker.isBlocked)
    }

    @Test
    fun `deadlock detector rejects circular pinwheel dependency`() {
        // 4 arrows blocking each other in a cycle
        val arrows = listOf(
            ArrowPath(1, listOf(GridPoint(0, 0), GridPoint(1, 0)), Direction.RIGHT),
            ArrowPath(2, listOf(GridPoint(2, 0), GridPoint(2, 1)), Direction.DOWN),
            ArrowPath(3, listOf(GridPoint(2, 2), GridPoint(1, 2)), Direction.LEFT),
            ArrowPath(4, listOf(GridPoint(0, 2), GridPoint(0, 1)), Direction.UP)
        )
        val level = PuzzleLevel(
            levelNumber = 999,
            seed = 1L,
            mode = GameMode.CLASSIC,
            width = 3,
            height = 3,
            arrows = arrows,
            tier = DifficultyTier.EASY,
            difficultyScore = 40
        )
        val report = PuzzleSolver.validateSolvability(level)
        assertFalse(report.isSolvable)
        assertTrue(report.hasDeadlock)
        assertEquals(4, report.remainingIds.size)
    }

    @Test
    fun `same seed produces identical deterministic layout hash`() {
        val a = PuzzleGenerator.generateLevel(42, GameMode.CLASSIC)
        val b = PuzzleGenerator.generateLevel(42, GameMode.CLASSIC)
        assertEquals(a.seed, b.seed)
        assertEquals(a.layoutHash, b.layoutHash)
        assertEquals(a.arrows.size, b.arrows.size)
    }

    @Test
    fun `hint engine solves entire puzzle cleanly without invalid moves`() {
        for (lvlNum in listOf(1, 2, 5, 10, 25, 100, 500, 1500)) {
            val level = PuzzleGenerator.generateLevel(lvlNum, GameMode.CLASSIC)
            val removed = mutableSetOf<Int>()
            var guard = 0
            while (removed.size < level.arrows.size && guard < 200) {
                guard++
                val hint = PuzzleSolver.suggestHint(level, removed)
                assertNotNull("Expected valid hint on level $lvlNum step $guard", hint)
                val occ = PuzzleSolver.buildOccupancy(level.arrows, removed)
                assertTrue(
                    "Hint arrow ${hint!!.id} must be unobstructed",
                    PuzzleSolver.canArrowEscape(hint, level.width, level.height, occ)
                )
                removed.add(hint.id)
            }
            assertEquals("Level $lvlNum should be completely solved via hints", level.arrows.size, removed.size)
        }
    }

    @Test
    fun `all 10 shape mode puzzles generate validly and are solvable`() {
        for (shape in ShapeType.entries) {
            val level = PuzzleGenerator.generateShapeLevel(1, shape)
            assertTrue("Shape ${shape.name} must contain arrows", level.arrows.isNotEmpty())
            val report = PuzzleSolver.validateSolvability(level)
            assertTrue("Shape ${shape.name} must be solvable", report.isSolvable)
            assertFalse(report.hasDeadlock)
        }
    }

    @Test
    fun `daily challenges are deterministic and solvable`() {
        val d1 = PuzzleGenerator.generateDailyChallenge(20261224)
        val d1Repeat = PuzzleGenerator.generateDailyChallenge(20261224)
        val d2 = PuzzleGenerator.generateDailyChallenge(20261225)
        assertEquals(d1.layoutHash, d1Repeat.layoutHash)
        assertTrue(PuzzleSolver.validateSolvability(d1).isSolvable)
        assertTrue(PuzzleSolver.validateSolvability(d2).isSolvable)
    }

    @Test
    fun `batch validate representative sample spanning all 15000 stages and tiers`() {
        // Validate all easy levels 1..20 + stratified sample up to 15,000
        val targets = (1..20).toMutableList()
        var lvl = 25
        while (lvl <= 15_000) {
            targets.add(lvl)
            lvl += 50
        }
        if (!targets.contains(15_000)) targets.add(15_000)
        for (levelNum in targets) {
            val level = PuzzleGenerator.generateLevel(levelNum, GameMode.CLASSIC)
            assertTrue("Level $levelNum must have arrows", level.arrows.isNotEmpty())
            val report = PuzzleSolver.validateSolvability(level)
            assertTrue("Level $levelNum must be solvable (no deadlocks)", report.isSolvable)
        }
    }

    @Test
    fun `first 10 levels are easy and difficulty steps up sharply from level 11`() {
        val easyLevels = (1..10).map { PuzzleGenerator.generateLevel(it, GameMode.CLASSIC) }
        val harderLevels = (11..20).map { PuzzleGenerator.generateLevel(it, GameMode.CLASSIC) }

        easyLevels.forEach { lvl ->
            assertEquals("Level ${lvl.levelNumber} should be Easy tier", DifficultyTier.TUTORIAL, lvl.tier)
            assertTrue("Easy level ${lvl.levelNumber} should stay compact (<= 6 arrows)", lvl.arrows.size <= 6)
        }

        val maxEasyScore = easyLevels.maxOf { it.difficultyScore }
        val avgHarderScore = harderLevels.map { it.difficultyScore }.average()
        assertTrue(
            "Levels 11–20 avg difficulty ($avgHarderScore) should exceed max easy level score ($maxEasyScore)",
            avgHarderScore > maxEasyScore
        )
        harderLevels.forEach { lvl ->
            assertTrue("Level ${lvl.levelNumber} should have >= 10 arrows", lvl.arrows.size >= 10)
        }
    }

    @Test
    fun `achievement catalog has at least 50 unique entries`() {
        assertTrue(AchievementCatalog.all.size >= 50)
        val uniqueIds = AchievementCatalog.all.map { it.id }.toSet()
        assertEquals(AchievementCatalog.all.size, uniqueIds.size)
    }

    @Test
    fun `ads frequency capping blocks ads during tutorial and enforces cooldown`() {
        val ads = AdsController()
        // Never show banner in gameplay or tutorial
        assertFalse(ads.canShowBanner(adsRemoved = false, isGameplayScreen = true, isTutorial = false))
        assertFalse(ads.canShowBanner(adsRemoved = false, isGameplayScreen = false, isTutorial = true))
        assertFalse(ads.canShowBanner(adsRemoved = true, isGameplayScreen = false, isTutorial = false))
        assertTrue(ads.canShowBanner(adsRemoved = false, isGameplayScreen = false, isTutorial = false))

        // Interstitial blocked in tutorial
        assertFalse(ads.shouldShowInterstitial(false, completedLevel = 5, levelsSinceLastAd = 10, lastAdTimestampMs = 0L, nowMs = 500_000L))
        // Blocked before 3 levels
        assertFalse(ads.shouldShowInterstitial(false, completedLevel = 20, levelsSinceLastAd = 2, lastAdTimestampMs = 0L, nowMs = 500_000L))
        // Blocked inside 90s cooldown
        assertFalse(ads.shouldShowInterstitial(false, completedLevel = 20, levelsSinceLastAd = 3, lastAdTimestampMs = 450_000L, nowMs = 500_000L))
        // Allowed after tutorial, 3+ levels, and 90s+ cooldown
        assertTrue(ads.shouldShowInterstitial(false, completedLevel = 20, levelsSinceLastAd = 3, lastAdTimestampMs = 100_000L, nowMs = 200_000L))
        // Never when ads removed
        assertFalse(ads.shouldShowInterstitial(true, completedLevel = 20, levelsSinceLastAd = 5, lastAdTimestampMs = 0L, nowMs = 500_000L))
    }

    @Test
    fun `rank divisions and sorting order players by stars, level, and fastest time`() {
        assertEquals(com.example.rankings.RankTier.BRONZE, com.example.rankings.RankTier.compute(5, 2))
        assertEquals(com.example.rankings.RankTier.SILVER, com.example.rankings.RankTier.compute(20, 4))
        assertEquals(com.example.rankings.RankTier.GOLD, com.example.rankings.RankTier.compute(75, 10))
        assertEquals(com.example.rankings.RankTier.PLATINUM, com.example.rankings.RankTier.compute(180, 20))
        assertEquals(com.example.rankings.RankTier.DIAMOND, com.example.rankings.RankTier.compute(400, 30))
        assertEquals(com.example.rankings.RankTier.LEGEND, com.example.rankings.RankTier.compute(1000, 100))

        val entries = listOf(
            com.example.rankings.RankingEntry(userId = "c", displayName = "C", highestLevel = 15, totalStars = 40, bestTimeSeconds = 20),
            com.example.rankings.RankingEntry(userId = "a", displayName = "A", highestLevel = 15, totalStars = 40, bestTimeSeconds = 10),
            com.example.rankings.RankingEntry(userId = "b", displayName = "B", highestLevel = 22, totalStars = 65, bestTimeSeconds = 30)
        )
        val sorted = entries.sortedByRank()
        assertEquals(listOf("b", "a", "c"), sorted.map { it.userId })
        assertEquals("0:14", com.example.rankings.formatRankTime(14))
        assertEquals("1h 05m", com.example.rankings.formatRankTime(3900))
        assertEquals("--:--", com.example.rankings.formatRankTime(0))
    }
}
