package com.example.core

import kotlin.math.abs
import kotlin.random.Random

/**
 * Deterministic procedural puzzle generator guaranteeing 100% solvability via
 * reverse placement / ray-clearance checks plus full PuzzleSolver validation.
 *
 * Supports:
 * - Easy Warm-Up Levels 1–10
 * - 15,000 progressive Classic stages (sharp difficulty jump from level 11+)
 * - Daily Challenge deterministic seed by date key
 * - Shape Mode masks
 * - Time Attack, Endless, Zen, and Expert modes
 */
object PuzzleGenerator {

    private const val SALT_CLASSIC = 0x5EED_CAFE_1029L
    private const val SALT_DAILY = 0xDA11_7B0D_91F3L
    private const val SALT_SHAPE = 0x54A9_E102_4488L

    fun seedForLevel(levelNumber: Int, mode: GameMode = GameMode.CLASSIC): Long {
        val base = when (mode) {
            GameMode.CLASSIC -> SALT_CLASSIC
            GameMode.TIME_ATTACK -> SALT_CLASSIC xor 0x3333_AAAA_1111L
            GameMode.ENDLESS -> SALT_CLASSIC xor 0x7777_5555_2222L
            GameMode.ZEN -> SALT_CLASSIC xor 0x9999_1111_CCCCL
            GameMode.EXPERT -> SALT_CLASSIC xor 0xBBBB_4444_EEEEL
            GameMode.DAILY -> SALT_DAILY
            GameMode.SHAPE -> SALT_SHAPE
        }
        return mix64(base + levelNumber.toLong() * 0x9E37_79B9_7F4A_7C15UL.toLong())
    }

    fun seedForDailyDate(yyyymmdd: Int): Long =
        mix64(SALT_DAILY + yyyymmdd.toLong() * 0xBF58_476D_1CE4_E5B9UL.toLong())

    fun generateLevel(
        levelNumber: Int,
        mode: GameMode = GameMode.CLASSIC,
        customSeed: Long? = null,
        shapeType: ShapeType? = null
    ): PuzzleLevel {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val seed = customSeed ?: seedForLevel(safeLevel, mode)

        if (mode == GameMode.SHAPE) {
            val shape = shapeType ?: ShapeType.entries[(safeLevel - 1) % ShapeType.entries.size]
            return generateShapeLevel(safeLevel, shape, seed)
        }

        if (mode == GameMode.CLASSIC && safeLevel in 1..10 && customSeed == null) {
            val curated = buildCuratedTutorial(safeLevel, seed)
            if (PuzzleSolver.validateSolvability(curated).isSolvable) {
                return curated
            }
        }

        val tier = when (mode) {
            GameMode.EXPERT -> DifficultyTier.forLevel((safeLevel * 200).coerceAtLeast(1_200))
            GameMode.DAILY -> DifficultyTier.MEDIUM
            GameMode.ZEN -> DifficultyTier.forLevel(safeLevel.coerceAtMost(600))
            else -> DifficultyTier.forLevel(safeLevel)
        }

        val (width, height, targetArrows, minLen, maxLen, turnProb) = paramsFor(safeLevel, mode, tier)
        val level = buildValidatedPuzzle(
            levelNumber = safeLevel,
            mode = mode,
            tier = tier,
            seed = seed,
            width = width,
            height = height,
            targetArrows = targetArrows,
            minLen = minLen,
            maxLen = maxLen,
            turnProb = turnProb,
            allowedMask = null,
            shapeType = null
        )

        val timeLimit = if (mode == GameMode.TIME_ATTACK) {
            (level.arrows.size * 6 + 20).coerceIn(45, 240)
        } else 0

        return level.copy(timeLimitSeconds = timeLimit)
    }

    fun generateDailyChallenge(yyyymmdd: Int): PuzzleLevel {
        val seed = seedForDailyDate(yyyymmdd)
        val dayIndex = (yyyymmdd % 365).coerceAtLeast(1)
        val width = 8 + (dayIndex % 3)
        val height = 9 + (dayIndex % 3)
        val target = 16 + (dayIndex % 10)
        return buildValidatedPuzzle(
            levelNumber = yyyymmdd,
            mode = GameMode.DAILY,
            tier = DifficultyTier.HARD,
            seed = seed,
            width = width,
            height = height,
            targetArrows = target,
            minLen = 2,
            maxLen = 7,
            turnProb = 0.58f,
            allowedMask = null,
            shapeType = null
        )
    }

    fun generateShapeLevel(
        levelNumber: Int,
        shape: ShapeType,
        seed: Long = seedForLevel(levelNumber, GameMode.SHAPE) + shape.ordinal * 97L
    ): PuzzleLevel {
        val (dims, mask) = ShapeMasks.buildMask(shape)
        val (width, height) = dims
        return buildValidatedPuzzle(
            levelNumber = levelNumber,
            mode = GameMode.SHAPE,
            tier = DifficultyTier.MEDIUM,
            seed = seed,
            width = width,
            height = height,
            targetArrows = (mask.size / 3).coerceAtLeast(8),
            minLen = 2,
            maxLen = 6,
            turnProb = 0.62f,
            allowedMask = mask,
            shapeType = shape
        )
    }

    private data class GenParams(
        val width: Int,
        val height: Int,
        val targetArrows: Int,
        val minLen: Int,
        val maxLen: Int,
        val turnProb: Float
    )

    private fun paramsFor(level: Int, mode: GameMode, tier: DifficultyTier): GenParams {
        val jitter = (level * 7) % 3
        val withinTierRamp = when (tier) {
            DifficultyTier.TUTORIAL -> 0
            DifficultyTier.EASY -> ((level - 11) / 16).coerceIn(0, 3)
            DifficultyTier.NORMAL -> ((level - 61) / 60).coerceIn(0, 3)
            DifficultyTier.MEDIUM -> ((level - 251) / 250).coerceIn(0, 3)
            DifficultyTier.HARD -> ((level - 1_001) / 500).coerceIn(0, 3)
            DifficultyTier.EXPERT -> ((level - 2_501) / 1_100).coerceIn(0, 3)
            DifficultyTier.MASTER -> ((level - 6_001) / 1_300).coerceIn(0, 3)
            DifficultyTier.LEGENDARY -> ((level - 10_001) / 1_600).coerceIn(0, 3)
        }
        val base = when (tier) {
            // Levels 1–10: intentionally easy, open boards, short arrows, low bends
            DifficultyTier.TUTORIAL -> GenParams(5, 5, 3 + (level % 3), 2, 3, 0.22f)
            // Level 11+ jump immediately to larger boards, more arrows, longer multi-turn chains
            DifficultyTier.EASY -> GenParams(7, 8, 12 + withinTierRamp + (level % 2), 2, 5, 0.52f)
            DifficultyTier.NORMAL -> GenParams(8, 9, 16 + withinTierRamp + (level % 3), 2, 6, 0.58f)
            DifficultyTier.MEDIUM -> GenParams(9, 10, 20 + withinTierRamp + (level % 4), 2, 7, 0.64f)
            DifficultyTier.HARD -> GenParams(10, 11, 24 + withinTierRamp + (level % 4), 2, 7, 0.68f)
            DifficultyTier.EXPERT -> GenParams(10 + (jitter % 2), 12, 27 + withinTierRamp + (level % 5), 2, 8, 0.72f)
            DifficultyTier.MASTER -> GenParams(11 + (jitter % 2), 13, 31 + withinTierRamp + (level % 5), 2, 8, 0.75f)
            DifficultyTier.LEGENDARY -> GenParams(12, 14, 35 + withinTierRamp + (level % 5), 2, 9, 0.78f)
        }
        return if (mode == GameMode.EXPERT) {
            base.copy(
                width = (base.width + 1).coerceAtMost(13),
                height = (base.height + 1).coerceAtMost(15),
                targetArrows = base.targetArrows + 4
            )
        } else {
            base
        }
    }

    /**
     * Reverse-construction generator:
     * Place arrows one at a time such that each newly placed arrow's exit ray is completely
     * unobstructed with respect to ALL previously placed arrows!
     *
     * Proof of guaranteed solvability:
     * If arrows are placed in order [A1, A2, ..., An] where every Ai's exit ray hits NO
     * cell of {A1..A(i-1)}, then removing them in reverse order [An, A(n-1), ..., A1]
     * is ALWAYS a valid, deadlock-free solution!
     *
     * Furthermore, later arrows can intentionally block earlier arrows' exit rays,
     * naturally creating deep, satisfying interlocking escape dependencies!
     */
    private fun buildValidatedPuzzle(
        levelNumber: Int,
        mode: GameMode,
        tier: DifficultyTier,
        seed: Long,
        width: Int,
        height: Int,
        targetArrows: Int,
        minLen: Int,
        maxLen: Int,
        turnProb: Float,
        allowedMask: Set<GridPoint>?,
        shapeType: ShapeType?
    ): PuzzleLevel {
        var attemptSeed = seed
        repeat(6) { attempt ->
            val rng = Random(attemptSeed)
            val occupied = HashSet<GridPoint>()
            val placed = ArrayList<ArrowPath>(targetArrows)
            val availablePool = if (allowedMask != null) {
                allowedMask.toMutableList()
            } else {
                ArrayList<GridPoint>(width * height).apply {
                    for (y in 0 until height) {
                        for (x in 0 until width) add(GridPoint(x, y))
                    }
                }
            }

            // Pick a candidate arrow whose exit ray is clear against ALL already-placed arrows.
            var idCounter = 1
            var maxFailures = (width * height * 6).coerceAtLeast(180)
            var failures = 0

            while (placed.size < targetArrows && failures < maxFailures) {
                val freeCells = availablePool.filter { it !in occupied }
                if (freeCells.size < minLen) break

                // Bias head placement near perimeter early, then fill inward for deeper blocking chains
                val head = freeCells[rng.nextInt(freeCells.size)]
                val dirs = Direction.entries.shuffled(rng)
                var added = false

                for (exitDir in dirs) {
                    if (!isRayClear(head, exitDir, width, height, occupied)) continue

                    // Walk backwards from head to build a curved/multi-turn non-overlapping body
                    val targetLen = rng.nextInt(minLen, maxLen + 1)
                    val pathFromHead = mutableListOf(head)
                    val pathSet = hashSetOf(head)
                    var currentDir = exitDir.opposite
                    val firstStep = head.move(currentDir)
                    if (!canStep(firstStep, width, height, occupied, pathSet, allowedMask)) continue
                    pathFromHead.add(firstStep)
                    pathSet.add(firstStep)

                    // Ensure head ray does not cross our own newly grown tail!
                    val forbiddenRay = computeRay(head, exitDir, width, height)

                    while (pathFromHead.size < targetLen) {
                        val last = pathFromHead.last()
                        val candidates = mutableListOf<Direction>()
                        val turnFirst = rng.nextFloat() < turnProb
                        val perp = listOf(Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT)
                            .filter { it != currentDir && it != currentDir.opposite }
                            .shuffled(rng)
                        if (turnFirst) {
                            candidates.addAll(perp)
                            candidates.add(currentDir)
                        } else {
                            candidates.add(currentDir)
                            candidates.addAll(perp)
                        }

                        var stepped = false
                        for (nextDir in candidates) {
                            val next = last.move(nextDir)
                            if (next !in forbiddenRay &&
                                canStep(next, width, height, occupied, pathSet, allowedMask)
                            ) {
                                pathFromHead.add(next)
                                pathSet.add(next)
                                currentDir = nextDir
                                stepped = true
                                break
                            }
                        }
                        if (!stepped) break
                    }

                    if (pathFromHead.size >= minLen) {
                        val tailToHead = pathFromHead.reversed()
                        val colorIdx = idCounter % 6
                        val arrow = ArrowPath(
                            id = idCounter++,
                            cells = tailToHead,
                            exitDirection = exitDir,
                            colorIndex = colorIdx
                        )
                        placed.add(arrow)
                        occupied.addAll(tailToHead)
                        added = true
                        break
                    }
                }

                if (!added) failures++
            }

            // Fill remaining empty pockets with short 2-cell straight/L arrows that remain valid
            if (placed.size < targetArrows) {
                val extras = availablePool.filter { it !in occupied }.shuffled(rng)
                for (head in extras) {
                    if (head in occupied) continue
                    for (exitDir in Direction.entries.shuffled(rng)) {
                        if (!isRayClear(head, exitDir, width, height, occupied)) continue
                        val tail = head.move(exitDir.opposite)
                        if (canStep(tail, width, height, occupied, emptySet(), allowedMask)) {
                            val arrow = ArrowPath(
                                id = idCounter++,
                                cells = listOf(tail, head),
                                exitDirection = exitDir,
                                colorIndex = idCounter % 6
                            )
                            placed.add(arrow)
                            occupied.add(head)
                            occupied.add(tail)
                            break
                        }
                    }
                }
            }

            // Re-index arrow IDs cleanly 1..N in display order (shuffled so player doesn't spot insertion order!)
            val shuffled = placed.shuffled(rng).mapIndexed { idx, a ->
                a.copy(id = idx + 1, colorIndex = idx % 6)
            }

            val candidate = PuzzleLevel(
                levelNumber = levelNumber,
                seed = seed,
                mode = mode,
                width = width,
                height = height,
                arrows = shuffled,
                tier = tier,
                difficultyScore = 0,
                shapeType = shapeType,
                activeMask = allowedMask,
                layoutHash = PuzzleSolver.computeLayoutHash(width, height, shuffled)
            )

            val report = PuzzleSolver.validateSolvability(candidate)
            if (report.isSolvable && shuffled.isNotEmpty()) {
                val totalTurns = shuffled.sumOf { it.turnCount }
                val score = shuffled.size * 10 + report.dependencyDepth * 15 + totalTurns * 4
                return candidate.copy(difficultyScore = score)
            }
            attemptSeed = mix64(attemptSeed + attempt + 1L)
        }

        // Ultra-safe fallback guaranteed to be solvable (parallel non-blocking arrows)
        val fallbackArrows = buildGuaranteedFallback(width, height, allowedMask)
        return PuzzleLevel(
            levelNumber = levelNumber,
            seed = seed,
            mode = mode,
            width = width,
            height = height,
            arrows = fallbackArrows,
            tier = tier,
            difficultyScore = fallbackArrows.size * 10,
            shapeType = shapeType,
            activeMask = allowedMask,
            layoutHash = PuzzleSolver.computeLayoutHash(width, height, fallbackArrows)
        )
    }

    private fun buildGuaranteedFallback(
        width: Int,
        height: Int,
        allowedMask: Set<GridPoint>?
    ): List<ArrowPath> {
        val result = mutableListOf<ArrowPath>()
        var id = 1
        for (y in 0 until height) {
            if (width >= 2) {
                val a = GridPoint(0, y)
                val b = GridPoint(1, y)
                if (allowedMask == null || (a in allowedMask && b in allowedMask)) {
                    result.add(ArrowPath(id++, listOf(b, a), Direction.LEFT, id % 6))
                }
            }
        }
        return result.ifEmpty {
            listOf(ArrowPath(1, listOf(GridPoint(0, 0), GridPoint(1, 0)), Direction.RIGHT, 0))
        }
    }

    private fun isRayClear(
        head: GridPoint,
        dir: Direction,
        width: Int,
        height: Int,
        occupied: Set<GridPoint>
    ): Boolean {
        var cursor = head.move(dir)
        while (cursor.x in 0 until width && cursor.y in 0 until height) {
            if (cursor in occupied) return false
            cursor = cursor.move(dir)
        }
        return true
    }

    private fun computeRay(head: GridPoint, dir: Direction, width: Int, height: Int): Set<GridPoint> {
        val set = HashSet<GridPoint>()
        var cursor = head.move(dir)
        while (cursor.x in 0 until width && cursor.y in 0 until height) {
            set.add(cursor)
            cursor = cursor.move(dir)
        }
        return set
    }

    private fun canStep(
        point: GridPoint,
        width: Int,
        height: Int,
        occupied: Set<GridPoint>,
        currentPath: Set<GridPoint>,
        allowedMask: Set<GridPoint>?
    ): Boolean {
        if (point.x !in 0 until width || point.y !in 0 until height) return false
        if (allowedMask != null && point !in allowedMask) return false
        if (point in occupied || point in currentPath) return false
        return true
    }

    /**
     * Hand-crafted tutorial levels (1–10) teaching straight escapes, blocking order,
     * L-bends, U-turns, and multi-turn paths gradually with zero frustration.
     */
    private fun buildCuratedTutorial(level: Int, seed: Long): PuzzleLevel {
        fun pts(vararg coords: Int): List<GridPoint> =
            coords.toList().chunked(2).map { GridPoint(it[0], it[1]) }

        fun arrow(id: Int, cells: List<GridPoint>): ArrowPath {
            val head = cells.last()
            val prev = cells[cells.lastIndex - 1]
            return ArrowPath(
                id = id,
                cells = cells,
                exitDirection = Direction.fromDelta(head.x - prev.x, head.y - prev.y),
                colorIndex = (id - 1) % 6
            )
        }

        val (w, h, arrows) = when (level) {
            1 -> Triple(5, 5, listOf(
                arrow(1, pts(1, 1, 2, 1, 3, 1)),
                arrow(2, pts(3, 3, 2, 3, 1, 3))
            ))
            2 -> Triple(5, 5, listOf(
                arrow(1, pts(0, 2, 1, 2, 2, 2)),
                arrow(2, pts(3, 4, 3, 3, 3, 2, 3, 1)),
                arrow(3, pts(2, 0, 1, 0))
            ))
            3 -> Triple(5, 5, listOf(
                arrow(1, pts(0, 1, 1, 1, 1, 2, 2, 2)),
                arrow(2, pts(3, 0, 3, 1, 3, 2, 3, 3)),
                arrow(3, pts(1, 4, 2, 4, 3, 4)),
                arrow(4, pts(0, 3, 1, 3))
            ))
            4 -> Triple(5, 6, listOf(
                arrow(1, pts(0, 0, 1, 0, 2, 0, 2, 1)),
                arrow(2, pts(4, 1, 3, 1, 3, 2, 2, 2)),
                arrow(3, pts(0, 2, 1, 2, 1, 3, 1, 4)),
                arrow(4, pts(2, 4, 2, 5, 3, 5, 4, 5)),
                arrow(5, pts(4, 3, 3, 3, 3, 4))
            ))
            5 -> Triple(6, 6, listOf(
                arrow(1, pts(0, 0, 1, 0, 2, 0, 3, 0)),
                arrow(2, pts(4, 0, 4, 1, 4, 2, 3, 2)),
                arrow(3, pts(1, 2, 1, 1, 2, 1)),
                arrow(4, pts(0, 3, 0, 4, 1, 4, 2, 4)),
                arrow(5, pts(5, 3, 4, 3, 3, 3)),
                arrow(6, pts(3, 5, 4, 5, 5, 5, 5, 4))
            ))
            else -> return buildValidatedPuzzle(
                levelNumber = level,
                mode = GameMode.CLASSIC,
                tier = DifficultyTier.TUTORIAL,
                seed = seed,
                width = if (level <= 8) 5 else 6,
                height = if (level <= 7) 5 else 6,
                targetArrows = when (level) {
                    6 -> 4
                    7 -> 5
                    8 -> 5
                    9 -> 6
                    else -> 6
                },
                minLen = 2,
                maxLen = if (level <= 8) 3 else 4,
                turnProb = if (level <= 8) 0.22f else 0.30f,
                allowedMask = null,
                shapeType = null
            )
        }

        val puzzle = PuzzleLevel(
            levelNumber = level,
            seed = seed,
            mode = GameMode.CLASSIC,
            width = w,
            height = h,
            arrows = arrows,
            tier = DifficultyTier.TUTORIAL,
            difficultyScore = arrows.size * 12,
            layoutHash = PuzzleSolver.computeLayoutHash(w, h, arrows)
        )
        return puzzle
    }

    private fun mix64(x: Long): Long {
        var z = x
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    fun absDiff(a: Int, b: Int): Int = abs(a - b)
}
