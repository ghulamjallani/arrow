package com.example.rankings

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class RankTier(
    val title: String,
    val badgeColor: Color,
    val minStars: Int,
    val minLevels: Int,
    val orderDescending: Int
) {
    LEGEND("Legend", Color(0xFFD97706), 1000, 500, 6),
    DIAMOND("Diamond", Color(0xFF0284C7), 400, 150, 5),
    PLATINUM("Platinum", Color(0xFF0D9488), 180, 60, 4),
    GOLD("Gold", Color(0xFFC29216), 75, 25, 3),
    SILVER("Silver", Color(0xFF64748B), 20, 8, 2),
    BRONZE("Bronze", Color(0xFF9A5B32), 0, 0, 1);

    companion object {
        fun compute(totalStars: Int, levelsCompleted: Int): RankTier = when {
            totalStars >= LEGEND.minStars || levelsCompleted >= LEGEND.minLevels -> LEGEND
            totalStars >= DIAMOND.minStars || levelsCompleted >= DIAMOND.minLevels -> DIAMOND
            totalStars >= PLATINUM.minStars || levelsCompleted >= PLATINUM.minLevels -> PLATINUM
            totalStars >= GOLD.minStars || levelsCompleted >= GOLD.minLevels -> GOLD
            totalStars >= SILVER.minStars || levelsCompleted >= SILVER.minLevels -> SILVER
            else -> BRONZE
        }

        fun fromRaw(raw: String): RankTier =
            entries.firstOrNull { it.name == raw } ?: BRONZE

        val displayOrderDescending: List<RankTier> =
            entries.sortedByDescending { it.orderDescending }
    }
}

@Keep
@IgnoreExtraProperties
data class RankingEntry(
    val userId: String = "",
    val displayName: String = "Player",
    val avatarUrl: String? = null,
    val highestLevel: Int = 1,
    val levelsCompleted: Int = 0,
    val totalStars: Int = 0,
    val bestTimeSeconds: Int = 0,
    val totalTimeSeconds: Int = 0,
    val rankTier: String = RankTier.BRONZE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val tier: RankTier get() = RankTier.fromRaw(rankTier)
}

fun List<RankingEntry>.sortedByRank(): List<RankingEntry> = sortedWith(
    compareByDescending<RankingEntry> { it.totalStars }
        .thenByDescending { it.highestLevel }
        .thenBy { if (it.bestTimeSeconds > 0) it.bestTimeSeconds else Int.MAX_VALUE }
        .thenBy { if (it.totalTimeSeconds > 0) it.totalTimeSeconds else Int.MAX_VALUE }
        .thenBy { it.displayName.lowercase() }
)

fun formatRankTime(seconds: Int): String {
    if (seconds <= 0) return "--:--"
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hrs > 0) {
        "%dh %02dm".format(hrs, mins)
    } else {
        "%d:%02d".format(mins, secs)
    }
}
