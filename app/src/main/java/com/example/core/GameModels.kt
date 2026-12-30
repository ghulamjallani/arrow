package com.example.core

import androidx.compose.runtime.Immutable

enum class Direction(val dx: Int, val dy: Int) {
    RIGHT(1, 0),
    LEFT(-1, 0),
    DOWN(0, 1),
    UP(0, -1);

    val opposite: Direction
        get() = when (this) {
            RIGHT -> LEFT
            LEFT -> RIGHT
            DOWN -> UP
            UP -> DOWN
        }

    companion object {
        fun fromDelta(dx: Int, dy: Int): Direction = when {
            dx > 0 -> RIGHT
            dx < 0 -> LEFT
            dy > 0 -> DOWN
            else -> UP
        }
    }
}

@Immutable
data class GridPoint(val x: Int, val y: Int) {
    fun move(dir: Direction): GridPoint = GridPoint(x + dir.dx, y + dir.dy)
}

/**
 * Represents a single continuous arrow on the grid.
 * [cells] is ordered from tail (index 0) to head (last index).
 * The arrow escapes in the direction of its head ([exitDirection]).
 */
@Immutable
data class ArrowPath(
    val id: Int,
    val cells: List<GridPoint>,
    val exitDirection: Direction,
    val colorIndex: Int = 0
) {
    val head: GridPoint get() = cells.last()
    val tail: GridPoint get() = cells.first()
    val length: Int get() = cells.size

    val turnCount: Int by lazy {
        if (cells.size < 3) return@lazy 0
        var turns = 0
        for (i in 1 until cells.lastIndex) {
            val d1 = Direction.fromDelta(cells[i].x - cells[i - 1].x, cells[i].y - cells[i - 1].y)
            val d2 = Direction.fromDelta(cells[i + 1].x - cells[i].x, cells[i + 1].y - cells[i].y)
            if (d1 != d2) turns++
        }
        turns
    }

    fun isInside(width: Int, height: Int): Boolean =
        cells.all { it.x in 0 until width && it.y in 0 until height }
}

enum class DifficultyTier(
    val label: String,
    val minLevel: Int,
    val maxLevel: Int,
    val coinReward: Int
) {
    TUTORIAL("Easy", 1, 10, 15),
    EASY("Tricky", 11, 60, 25),
    NORMAL("Tactical", 61, 250, 35),
    MEDIUM("Hard", 251, 1_000, 45),
    HARD("Intense", 1_001, 2_500, 60),
    EXPERT("Expert", 2_501, 6_000, 75),
    MASTER("Master", 6_001, 10_000, 95),
    LEGENDARY("Legendary", 10_001, 15_000, 120);

    companion object {
        const val MAX_STAGES = 15_000

        fun forLevel(level: Int): DifficultyTier =
            entries.firstOrNull { level in it.minLevel..it.maxLevel } ?: LEGENDARY
    }
}

enum class GameMode(val id: String, val title: String, val subtitle: String) {
    CLASSIC("classic", "Classic", "Progressive levels, no timer"),
    DAILY("daily", "Daily Challenge", "One unique puzzle each day"),
    TIME_ATTACK("time_attack", "Time Attack", "Beat the clock to escape"),
    ENDLESS("endless", "Endless", "Infinite rising difficulty"),
    ZEN("zen", "Zen", "No lives, no timer, pure calm"),
    EXPERT("expert", "Expert", "Dense boards, 1 hint max"),
    SHAPE("shape", "Shape Mode", "Puzzles crafted in iconic forms");

    companion object {
        fun fromId(id: String): GameMode = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class ShapeType(val id: String, val title: String) {
    HEART("heart", "Heart"),
    BUTTERFLY("butterfly", "Butterfly"),
    STAR("star", "Star"),
    CAT("cat", "Cat"),
    FISH("fish", "Fish"),
    ROCKET("rocket", "Rocket"),
    FLOWER("flower", "Flower"),
    TREE("tree", "Tree"),
    HOUSE("house", "House"),
    DIAMOND("diamond", "Diamond");

    companion object {
        fun fromId(id: String): ShapeType = entries.firstOrNull { it.id == id } ?: HEART
    }
}

@Immutable
data class PuzzleLevel(
    val levelNumber: Int,
    val seed: Long,
    val mode: GameMode,
    val width: Int,
    val height: Int,
    val arrows: List<ArrowPath>,
    val tier: DifficultyTier,
    val difficultyScore: Int,
    val timeLimitSeconds: Int = 0,
    val shapeType: ShapeType? = null,
    val activeMask: Set<GridPoint>? = null,
    val layoutHash: String = ""
)

data class MoveHistoryEntry(
    val arrowId: Int,
    val wasCorrect: Boolean
)

enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromId(id: String): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean = false) {
    ENGLISH("en", "English"),
    URDU("ur", "اردو", true),
    ARABIC("ar", "العربية", true),
    HINDI("hi", "हिन्दी"),
    SPANISH("es", "Español"),
    FRENCH("fr", "Français"),
    GERMAN("de", "Deutsch"),
    PORTUGUESE("pt", "Português"),
    TURKISH("tr", "Türkçe"),
    INDONESIAN("id", "Bahasa Indonesia"),
    JAPANESE("ja", "日本語"),
    KOREAN("ko", "한국어"),
    CHINESE("zh", "中文"),
    RUSSIAN("ru", "Русский");

    companion object {
        fun fromCode(code: String): AppLanguage = entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}
