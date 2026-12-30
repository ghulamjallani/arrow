package com.example.core

/**
 * Rule-based collision detection, dependency graph analyzer, hint provider,
 * and full solvability verifier.
 */
object PuzzleSolver {

    data class BlockingResult(
        val isBlocked: Boolean,
        val blockerArrowId: Int? = null,
        val blockerCell: GridPoint? = null,
        val freeSteps: Int = 0
    )

    data class SolveReport(
        val isSolvable: Boolean,
        val solutionOrder: List<Int>,
        val maxInitialOptions: Int,
        val dependencyDepth: Int,
        val hasDeadlock: Boolean,
        val remainingIds: Set<Int>
    )

    /**
     * Builds an occupancy map from active arrows (excluding removedIds).
     */
    fun buildOccupancy(
        arrows: List<ArrowPath>,
        removedIds: Set<Int> = emptySet()
    ): Map<GridPoint, Int> {
        val map = HashMap<GridPoint, Int>(arrows.size * 4)
        for (arrow in arrows) {
            if (arrow.id in removedIds) continue
            for (cell in arrow.cells) {
                map[cell] = arrow.id
            }
        }
        return map
    }

    /**
     * Checks whether [arrow] can slide straight out of the board along [ArrowPath.exitDirection]
     * without hitting any cell occupied by another active arrow (or its own earlier body segment).
     */
    fun checkEscape(
        arrow: ArrowPath,
        width: Int,
        height: Int,
        occupancy: Map<GridPoint, Int>
    ): BlockingResult {
        val dir = arrow.exitDirection
        var cursor = arrow.head.move(dir)
        var steps = 0
        while (cursor.x in 0 until width && cursor.y in 0 until height) {
            val occupant = occupancy[cursor]
            if (occupant != null) {
                return BlockingResult(
                    isBlocked = true,
                    blockerArrowId = occupant,
                    blockerCell = cursor,
                    freeSteps = steps
                )
            }
            steps++
            cursor = cursor.move(dir)
        }
        return BlockingResult(isBlocked = false, freeSteps = steps)
    }

    fun canArrowEscape(
        arrow: ArrowPath,
        width: Int,
        height: Int,
        occupancy: Map<GridPoint, Int>
    ): Boolean = !checkEscape(arrow, width, height, occupancy).isBlocked

    /**
     * Returns all currently removable arrows in deterministic order.
     */
    fun getRemovableArrows(
        level: PuzzleLevel,
        removedIds: Set<Int>
    ): List<ArrowPath> {
        val occupancy = buildOccupancy(level.arrows, removedIds)
        return level.arrows.filter { arrow ->
            arrow.id !in removedIds && canArrowEscape(arrow, level.width, level.height, occupancy)
        }
    }

    /**
     * Selects the best valid hint arrow: prefers an arrow whose escape unblocks the most others.
     */
    fun suggestHint(
        level: PuzzleLevel,
        removedIds: Set<Int>
    ): ArrowPath? {
        val removable = getRemovableArrows(level, removedIds)
        if (removable.isEmpty()) return null
        if (removable.size == 1) return removable.first()

        val activeArrows = level.arrows.filter { it.id !in removedIds }
        val baseOcc = buildOccupancy(activeArrows)
        val deps = buildDependencyGraph(level.width, level.height, activeArrows, baseOcc)
        return removable.maxByOrNull { candidate ->
            // Prefer arrows blocking other arrows, then shorter arrows for clarity
            val unblocksCount = deps.count { candidate.id in it.value }
            unblocksCount * 10 - candidate.length
        }
    }

    /**
     * Returns map: arrowId -> set of arrowIds currently blocking its exit ray.
     */
    fun buildDependencyGraph(
        width: Int,
        height: Int,
        arrows: List<ArrowPath>,
        occupancy: Map<GridPoint, Int> = buildOccupancy(arrows)
    ): Map<Int, Set<Int>> {
        val graph = HashMap<Int, Set<Int>>(arrows.size)
        for (arrow in arrows) {
            val blockers = mutableSetOf<Int>()
            var cursor = arrow.head.move(arrow.exitDirection)
            while (cursor.x in 0 until width && cursor.y in 0 until height) {
                val occ = occupancy[cursor]
                if (occ != null) {
                    blockers.add(occ)
                }
                cursor = cursor.move(arrow.exitDirection)
            }
            graph[arrow.id] = blockers
        }
        return graph
    }

    /**
     * Validates that an entire puzzle has zero invalid intersections and can be completely solved
     * (no circular dependencies or deadlocks).
     */
    fun validateSolvability(level: PuzzleLevel): SolveReport {
        // Verify no duplicate occupied cells and valid contiguous paths
        val occupancy = HashMap<GridPoint, Int>(level.arrows.size * 4)
        for (arrow in level.arrows) {
            if (arrow.cells.size < 2) {
                return SolveReport(false, emptyList(), 0, 0, true, level.arrows.map { it.id }.toSet())
            }
            if (!arrow.isInside(level.width, level.height)) {
                return SolveReport(false, emptyList(), 0, 0, true, level.arrows.map { it.id }.toSet())
            }
            for (i in 0 until arrow.cells.lastIndex) {
                val a = arrow.cells[i]
                val b = arrow.cells[i + 1]
                val manhattan = kotlin.math.abs(a.x - b.x) + kotlin.math.abs(a.y - b.y)
                if (manhattan != 1) {
                    return SolveReport(false, emptyList(), 0, 0, true, level.arrows.map { it.id }.toSet())
                }
            }
            val headDir = Direction.fromDelta(
                arrow.cells.last().x - arrow.cells[arrow.cells.lastIndex - 1].x,
                arrow.cells.last().y - arrow.cells[arrow.cells.lastIndex - 1].y
            )
            if (headDir != arrow.exitDirection) {
                return SolveReport(false, emptyList(), 0, 0, true, level.arrows.map { it.id }.toSet())
            }
            for (cell in arrow.cells) {
                if (occupancy.put(cell, arrow.id) != null) {
                    return SolveReport(false, emptyList(), 0, 0, true, level.arrows.map { it.id }.toSet())
                }
            }
        }

        // Peel wave-by-wave to compute exact solvability and dependency depth
        val active = level.arrows.toMutableList()
        val solutionOrder = ArrayList<Int>(active.size)
        var initialOptions = -1
        var waves = 0

        while (active.isNotEmpty()) {
            val free = active.filter { canArrowEscape(it, level.width, level.height, occupancy) }
            if (initialOptions == -1) {
                initialOptions = free.size
            }
            if (free.isEmpty()) {
                return SolveReport(
                    isSolvable = false,
                    solutionOrder = solutionOrder,
                    maxInitialOptions = initialOptions,
                    dependencyDepth = waves,
                    hasDeadlock = true,
                    remainingIds = active.map { it.id }.toSet()
                )
            }
            waves++
            for (arrow in free) {
                solutionOrder.add(arrow.id)
                for (cell in arrow.cells) {
                    occupancy.remove(cell)
                }
            }
            active.removeAll(free.toSet())
        }

        return SolveReport(
            isSolvable = true,
            solutionOrder = solutionOrder,
            maxInitialOptions = initialOptions.coerceAtLeast(0),
            dependencyDepth = waves,
            hasDeadlock = false,
            remainingIds = emptySet()
        )
    }

    /**
     * Computes a deterministic normalized layout hash for duplicate detection.
     */
    fun computeLayoutHash(width: Int, height: Int, arrows: List<ArrowPath>): String {
        val signature = buildString {
            append(width).append('x').append(height).append('|')
            arrows.sortedWith(compareBy({ it.tail.y }, { it.tail.x }, { it.head.y }, { it.head.x }))
                .forEach { arrow ->
                    arrow.cells.forEach { append(it.x).append(',').append(it.y).append(';') }
                    append(arrow.exitDirection.ordinal).append('/')
                }
        }
        var h = 1125899906842597L
        for (c in signature) {
            h = 31L * h + c.code.toLong()
        }
        return h.toULong().toString(16)
    }
}
