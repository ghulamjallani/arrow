package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val profile: PlayerProfileEntity,
    val settings: SettingsEntity,
    val records: List<LevelRecordEntity>,
    val achievements: List<AchievementEntity>,
    val dailyHistory: List<DailyHistoryEntity>
)

/**
 * Local JSON backup serializer/deserializer using built-in org.json.
 * Designed for Android Storage Access Framework (including Google Drive via system picker).
 */
object BackupManager {

    private const val FORMAT_VERSION = 1

    fun serialize(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("formatVersion", FORMAT_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val p = payload.profile
        root.put("profile", JSONObject().apply {
            put("currentLevel", p.currentLevel)
            put("highestUnlockedLevel", p.highestUnlockedLevel)
            put("coins", p.coins)
            put("totalCoinsEarned", p.totalCoinsEarned)
            put("hints", p.hints)
            put("unlockedThemeIds", p.unlockedThemeIds)
            put("selectedThemeId", p.selectedThemeId)
            put("currentStreak", p.currentStreak)
            put("bestStreak", p.bestStreak)
            put("lastDailyCompletedDate", p.lastDailyCompletedDate)
            put("lastDailyRewardDate", p.lastDailyRewardDate)
            put("dailyRewardDay", p.dailyRewardDay)
            put("totalLevelsCompleted", p.totalLevelsCompleted)
            put("perfectLevels", p.perfectLevels)
            put("noHintLevels", p.noHintLevels)
            put("totalArrowsEscaped", p.totalArrowsEscaped)
            put("fastSolves", p.fastSolves)
            put("totalHintsUsed", p.totalHintsUsed)
            put("zenCompleted", p.zenCompleted)
            put("timeAttackCompleted", p.timeAttackCompleted)
            put("endlessCompleted", p.endlessCompleted)
            put("endlessBestStage", p.endlessBestStage)
            put("expertCompleted", p.expertCompleted)
            put("shapeCompleted", p.shapeCompleted)
            put("adsRemoved", p.adsRemoved)
        })

        val s = payload.settings
        root.put("settings", JSONObject().apply {
            put("musicEnabled", s.musicEnabled)
            put("sfxEnabled", s.sfxEnabled)
            put("vibrationEnabled", s.vibrationEnabled)
            put("themeModeId", s.themeModeId)
            put("languageCode", s.languageCode)
            put("arrowThicknessScale", s.arrowThicknessScale.toDouble())
            put("highContrast", s.highContrast)
            put("reducedMotion", s.reducedMotion)
            put("visualFeedbackForAudio", s.visualFeedbackForAudio)
            put("privacyConsentAccepted", s.privacyConsentAccepted)
        })

        val recArr = JSONArray()
        for (r in payload.records) {
            recArr.put(JSONObject().apply {
                put("levelNumber", r.levelNumber)
                put("modeId", r.modeId)
                put("seed", r.seed)
                put("stars", r.stars)
                put("bestMoves", r.bestMoves)
                put("bestTimeSeconds", r.bestTimeSeconds)
                put("completedAt", r.completedAt)
            })
        }
        root.put("records", recArr)

        val achArr = JSONArray()
        for (a in payload.achievements) {
            achArr.put(JSONObject().apply {
                put("id", a.id)
                put("progress", a.progress)
                put("unlocked", a.unlocked)
                put("rewardClaimed", a.rewardClaimed)
                put("unlockedAt", a.unlockedAt)
            })
        }
        root.put("achievements", achArr)

        val dailyArr = JSONArray()
        for (d in payload.dailyHistory) {
            dailyArr.put(JSONObject().apply {
                put("dateKey", d.dateKey)
                put("completed", d.completed)
                put("stars", d.stars)
                put("timeSeconds", d.timeSeconds)
                put("moves", d.moves)
            })
        }
        root.put("dailyHistory", dailyArr)

        return root.toString(2)
    }

    fun deserialize(json: String): BackupPayload? = runCatching {
        val root = JSONObject(json)
        val p = root.getJSONObject("profile")
        val profile = PlayerProfileEntity(
            id = 1,
            currentLevel = p.optInt("currentLevel", 1).coerceAtLeast(1),
            highestUnlockedLevel = p.optInt("highestUnlockedLevel", 1).coerceAtLeast(1),
            coins = p.optInt("coins", 100).coerceAtLeast(0),
            totalCoinsEarned = p.optInt("totalCoinsEarned", 100).coerceAtLeast(0),
            hints = p.optInt("hints", 5).coerceAtLeast(0),
            unlockedThemeIds = p.optString("unlockedThemeIds", "classic_bw,midnight_dark"),
            selectedThemeId = p.optString("selectedThemeId", "classic_bw"),
            currentStreak = p.optInt("currentStreak", 0),
            bestStreak = p.optInt("bestStreak", 0),
            lastDailyCompletedDate = p.optInt("lastDailyCompletedDate", 0),
            lastDailyRewardDate = p.optInt("lastDailyRewardDate", 0),
            dailyRewardDay = p.optInt("dailyRewardDay", 0),
            totalLevelsCompleted = p.optInt("totalLevelsCompleted", 0),
            perfectLevels = p.optInt("perfectLevels", 0),
            noHintLevels = p.optInt("noHintLevels", 0),
            totalArrowsEscaped = p.optInt("totalArrowsEscaped", 0),
            fastSolves = p.optInt("fastSolves", 0),
            totalHintsUsed = p.optInt("totalHintsUsed", 0),
            zenCompleted = p.optInt("zenCompleted", 0),
            timeAttackCompleted = p.optInt("timeAttackCompleted", 0),
            endlessCompleted = p.optInt("endlessCompleted", 0),
            endlessBestStage = p.optInt("endlessBestStage", 0),
            expertCompleted = p.optInt("expertCompleted", 0),
            shapeCompleted = p.optInt("shapeCompleted", 0),
            adsRemoved = p.optBoolean("adsRemoved", false)
        )

        val s = root.optJSONObject("settings") ?: JSONObject()
        val settings = SettingsEntity(
            id = 1,
            musicEnabled = s.optBoolean("musicEnabled", false),
            sfxEnabled = s.optBoolean("sfxEnabled", true),
            vibrationEnabled = s.optBoolean("vibrationEnabled", true),
            themeModeId = s.optString("themeModeId", "system"),
            languageCode = s.optString("languageCode", "en"),
            arrowThicknessScale = s.optDouble("arrowThicknessScale", 1.0).toFloat().coerceIn(0.75f, 1.35f),
            highContrast = s.optBoolean("highContrast", false),
            reducedMotion = s.optBoolean("reducedMotion", false),
            visualFeedbackForAudio = s.optBoolean("visualFeedbackForAudio", false),
            privacyConsentAccepted = s.optBoolean("privacyConsentAccepted", false)
        )

        val records = mutableListOf<LevelRecordEntity>()
        root.optJSONArray("records")?.let { arr ->
            for (i in 0 until arr.length()) {
                val r = arr.getJSONObject(i)
                records.add(
                    LevelRecordEntity(
                        levelNumber = r.getInt("levelNumber"),
                        modeId = r.getString("modeId"),
                        seed = r.optLong("seed", 0L),
                        stars = r.optInt("stars", 1).coerceIn(1, 3),
                        bestMoves = r.optInt("bestMoves", 0),
                        bestTimeSeconds = r.optInt("bestTimeSeconds", 0),
                        completedAt = r.optLong("completedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val achievements = mutableListOf<AchievementEntity>()
        root.optJSONArray("achievements")?.let { arr ->
            for (i in 0 until arr.length()) {
                val a = arr.getJSONObject(i)
                achievements.add(
                    AchievementEntity(
                        id = a.getString("id"),
                        progress = a.optInt("progress", 0),
                        unlocked = a.optBoolean("unlocked", false),
                        rewardClaimed = a.optBoolean("rewardClaimed", false),
                        unlockedAt = a.optLong("unlockedAt", 0L)
                    )
                )
            }
        }

        val dailyHistory = mutableListOf<DailyHistoryEntity>()
        root.optJSONArray("dailyHistory")?.let { arr ->
            for (i in 0 until arr.length()) {
                val d = arr.getJSONObject(i)
                dailyHistory.add(
                    DailyHistoryEntity(
                        dateKey = d.getInt("dateKey"),
                        completed = d.optBoolean("completed", false),
                        stars = d.optInt("stars", 1).coerceIn(0, 3),
                        timeSeconds = d.optInt("timeSeconds", 0),
                        moves = d.optInt("moves", 0)
                    )
                )
            }
        }

        BackupPayload(profile, settings, records, achievements, dailyHistory)
    }.getOrNull()
}
