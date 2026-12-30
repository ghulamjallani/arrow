package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.AchievementCatalog
import com.example.core.GameMode
import com.example.core.GameThemes
import com.example.core.PuzzleGenerator
import com.example.core.PuzzleLevel
import com.example.core.PuzzleSolver
import com.example.core.ShapeType
import com.example.core.ThemeMode
import com.example.data.AchievementEntity
import com.example.data.DailyHistoryEntity
import com.example.data.GameRepository
import com.example.data.LevelRecordEntity
import com.example.data.PlayerProfileEntity
import com.example.data.SavedBoardEntity
import com.example.data.SettingsEntity
import com.example.media.HapticsEngine
import com.example.media.SoundEngine
import com.example.monetization.AdsController
import com.example.monetization.RewardedAdPlacement
import com.example.ui.components.ActiveBlockedAnim
import com.example.ui.components.ActiveEscapeAnim
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class GameplayPhase {
    LOADING,
    PLAYING,
    PAUSED,
    COMPLETED,
    GAME_OVER
}

data class ActiveGameState(
    val level: PuzzleLevel? = null,
    val mode: GameMode = GameMode.CLASSIC,
    val shapeType: ShapeType? = null,
    val removedIds: Set<Int> = emptySet(),
    val undoStack: List<Int> = emptyList(),
    val livesRemaining: Int = 3,
    val maxLives: Int = 3,
    val movesCount: Int = 0,
    val mistakesCount: Int = 0,
    val hintsUsedInLevel: Int = 0,
    val elapsedSeconds: Int = 0,
    val remainingTimeSeconds: Int = 0,
    val hintArrowId: Int? = null,
    val phase: GameplayPhase = GameplayPhase.LOADING,
    val starsEarned: Int = 0,
    val coinsEarned: Int = 0,
    val bonusClaimed: Boolean = false,
    val showInterstitialHint: Boolean = false,
    val isTimeOutFailure: Boolean = false,
    val escapingArrows: Map<Int, ActiveEscapeAnim> = emptyMap(),
    val blockedArrow: ActiveBlockedAnim? = null,
    val lastAchievementUnlockedTitle: String? = null
)

class GameViewModel(
    private val repository: GameRepository,
    val soundEngine: SoundEngine,
    val hapticsEngine: HapticsEngine,
    val adsController: AdsController
) : ViewModel() {

    val profile: StateFlow<PlayerProfileEntity> = repository.profile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PlayerProfileEntity()
    )

    val settings: StateFlow<SettingsEntity> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsEntity()
    )

    val classicRecords: StateFlow<List<LevelRecordEntity>> = repository.classicRecords.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val totalStars: StateFlow<Int> = repository.totalStars.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val achievements: StateFlow<List<AchievementEntity>> = repository.achievements.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val dailyHistory: StateFlow<List<DailyHistoryEntity>> = repository.dailyHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _gameState = MutableStateFlow(ActiveGameState())
    val gameState: StateFlow<ActiveGameState> = _gameState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _levelCache = HashMap<String, PuzzleLevel>()
    private var timerJob: Job? = null
    private var loadJob: Job? = null
    private val escapeAnimInFlight = HashSet<Int>()
    private var blockedInFlight = false

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            val s = repository.getSettingsOnce()
            applyMediaSettings(s)
            // Warm up level 1 + next couple in background
            val p = repository.getProfileOnce()
            prefetchUpcomingLevels(p.currentLevel, GameMode.CLASSIC)
        }
        viewModelScope.launch {
            settings.collect { applyMediaSettings(it) }
        }
    }

    private fun applyMediaSettings(s: SettingsEntity) {
        soundEngine.sfxEnabled = s.sfxEnabled
        soundEngine.musicEnabled = s.musicEnabled
        hapticsEngine.enabled = s.vibrationEnabled
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun startLevel(
        levelNumber: Int,
        mode: GameMode = GameMode.CLASSIC,
        shapeType: ShapeType? = null,
        forceRestart: Boolean = false
    ) {
        loadJob?.cancel()
        timerJob?.cancel()
        escapeAnimInFlight.clear()
        blockedInFlight = false

        _gameState.value = ActiveGameState(
            mode = mode,
            shapeType = shapeType,
            phase = GameplayPhase.LOADING
        )

        loadJob = viewModelScope.launch {
            val effectiveLevelNum = if (mode == GameMode.DAILY) {
                GameRepository.todayDateKey()
            } else {
                levelNumber.coerceAtLeast(1)
            }

            val key = repository.boardKey(mode, effectiveLevelNum, shapeType)
            val saved = if (!forceRestart) repository.getSavedBoard(key) else null

            val level = withContext(Dispatchers.Default) {
                _levelCache[key] ?: when (mode) {
                    GameMode.DAILY -> PuzzleGenerator.generateDailyChallenge(effectiveLevelNum)
                    GameMode.SHAPE -> PuzzleGenerator.generateShapeLevel(effectiveLevelNum, shapeType ?: ShapeType.HEART)
                    else -> PuzzleGenerator.generateLevel(effectiveLevelNum, mode, customSeed = saved?.seed)
                }.also { _levelCache[key] = it }
            }

            val maxLives = when (mode) {
                GameMode.ZEN -> 99
                else -> 3
            }

            val restoredRemoved = saved?.removedIdsCsv
                ?.split(',')
                ?.mapNotNull { it.toIntOrNull() }
                ?.filter { id -> level.arrows.any { it.id == id } }
                ?.toSet()
                ?: emptySet()

            val restoredUndo = saved?.moveHistoryCsv
                ?.split(',')
                ?.mapNotNull { it.toIntOrNull() }
                ?.filter { id -> id in restoredRemoved }
                ?: emptyList()

            val lives = saved?.livesRemaining?.coerceIn(1, maxLives) ?: maxLives
            val elapsed = saved?.elapsedSeconds ?: 0
            val remainingTime = if (mode == GameMode.TIME_ATTACK) {
                (level.timeLimitSeconds - elapsed).coerceAtLeast(10)
            } else 0

            _gameState.value = ActiveGameState(
                level = level,
                mode = mode,
                shapeType = shapeType,
                removedIds = restoredRemoved,
                undoStack = restoredUndo,
                livesRemaining = lives,
                maxLives = maxLives,
                movesCount = saved?.movesCount ?: 0,
                mistakesCount = saved?.mistakesCount ?: 0,
                hintsUsedInLevel = saved?.hintsUsedInLevel ?: 0,
                elapsedSeconds = elapsed,
                remainingTimeSeconds = remainingTime,
                phase = GameplayPhase.PLAYING
            )

            startTimer()
            if (mode == GameMode.CLASSIC || mode == GameMode.ENDLESS) {
                prefetchUpcomingLevels(effectiveLevelNum + 1, mode)
            }
        }
    }

    private fun prefetchUpcomingLevels(fromLevel: Int, mode: GameMode) {
        viewModelScope.launch(Dispatchers.Default) {
            for (lvl in fromLevel..(fromLevel + 2)) {
                val key = repository.boardKey(mode, lvl)
                if (!_levelCache.containsKey(key)) {
                    _levelCache[key] = PuzzleGenerator.generateLevel(lvl, mode)
                }
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val s = _gameState.value
                if (s.phase != GameplayPhase.PLAYING) continue
                if (s.mode == GameMode.TIME_ATTACK) {
                    val nextRemaining = s.remainingTimeSeconds - 1
                    if (nextRemaining <= 0) {
                        soundEngine.playGameOver()
                        hapticsEngine.error()
                        _gameState.update {
                            it.copy(
                                elapsedSeconds = it.elapsedSeconds + 1,
                                remainingTimeSeconds = 0,
                                phase = GameplayPhase.GAME_OVER,
                                isTimeOutFailure = true
                            )
                        }
                        break
                    } else {
                        _gameState.update {
                            it.copy(
                                elapsedSeconds = it.elapsedSeconds + 1,
                                remainingTimeSeconds = nextRemaining
                            )
                        }
                    }
                } else {
                    _gameState.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1) }
                }
            }
        }
    }

    fun onArrowTap(arrowId: Int) {
        val state = _gameState.value
        val level = state.level ?: return
        if (state.phase != GameplayPhase.PLAYING) return
        if (arrowId in state.removedIds) return
        if (arrowId in escapeAnimInFlight) return
        if (blockedInFlight) return

        val arrow = level.arrows.firstOrNull { it.id == arrowId } ?: return
        // Exclude already-escaping arrows from collision occupancy so swift taps feel fluid!
        val effectiveRemoved = state.removedIds + escapeAnimInFlight
        val occupancy = PuzzleSolver.buildOccupancy(level.arrows, effectiveRemoved)
        val result = PuzzleSolver.checkEscape(arrow, level.width, level.height, occupancy)

        if (!result.isBlocked) {
            handleValidEscape(level, arrow)
        } else {
            handleBlockedMove(level, arrow, result.blockerCell, result.freeSteps)
        }
    }

    private fun handleValidEscape(level: PuzzleLevel, arrow: com.example.core.ArrowPath) {
        soundEngine.playArrowEscape()
        hapticsEngine.success()
        escapeAnimInFlight.add(arrow.id)

        val reduced = settings.value.reducedMotion
        val durationMs = if (reduced) 90L else 380L
        val steps = if (reduced) 3 else 24

        _gameState.update { cur ->
            cur.copy(
                hintArrowId = if (cur.hintArrowId == arrow.id) null else cur.hintArrowId,
                movesCount = cur.movesCount + 1,
                escapingArrows = cur.escapingArrows + (arrow.id to ActiveEscapeAnim(arrow, 0f))
            )
        }

        viewModelScope.launch {
            val frameDelay = durationMs / steps
            for (i in 1..steps) {
                val p = i.toFloat() / steps
                _gameState.update { cur ->
                    val updated = cur.escapingArrows.toMutableMap()
                    updated[arrow.id] = ActiveEscapeAnim(arrow, p)
                    cur.copy(escapingArrows = updated)
                }
                delay(frameDelay)
            }

            escapeAnimInFlight.remove(arrow.id)
            val newRemoved = _gameState.value.removedIds + arrow.id
            val newUndo = _gameState.value.undoStack + arrow.id

            _gameState.update { cur ->
                cur.copy(
                    removedIds = newRemoved,
                    undoStack = newUndo,
                    escapingArrows = cur.escapingArrows - arrow.id
                )
            }

            repository.updateProfile { it.copy(totalArrowsEscaped = it.totalArrowsEscaped + 1) }

            if (newRemoved.size >= level.arrows.size) {
                completeLevel(level)
            } else {
                persistCurrentBoard()
            }
        }
    }

    private fun handleBlockedMove(
        level: PuzzleLevel,
        arrow: com.example.core.ArrowPath,
        blockerCell: com.example.core.GridPoint?,
        freeSteps: Int
    ) {
        blockedInFlight = true
        val state = _gameState.value
        val isZen = state.mode == GameMode.ZEN
        val nextLives = if (isZen) state.livesRemaining else (state.livesRemaining - 1).coerceAtLeast(0)

        soundEngine.playBlocked()
        if (!isZen) soundEngine.playLifeLost()
        hapticsEngine.error()

        _gameState.update { cur ->
            cur.copy(
                livesRemaining = nextLives,
                movesCount = cur.movesCount + 1,
                mistakesCount = cur.mistakesCount + 1,
                blockedArrow = ActiveBlockedAnim(arrow, blockerCell, freeSteps, 0f)
            )
        }

        val reduced = settings.value.reducedMotion
        val durationMs = if (reduced) 120L else 320L
        val steps = if (reduced) 4 else 18

        viewModelScope.launch {
            val frameDelay = durationMs / steps
            for (i in 1..steps) {
                val p = i.toFloat() / steps
                _gameState.update { cur ->
                    cur.copy(blockedArrow = ActiveBlockedAnim(arrow, blockerCell, freeSteps, p))
                }
                delay(frameDelay)
            }
            blockedInFlight = false
            _gameState.update { it.copy(blockedArrow = null) }

            if (!isZen && nextLives <= 0) {
                soundEngine.playGameOver()
                timerJob?.cancel()
                _gameState.update { it.copy(phase = GameplayPhase.GAME_OVER, isTimeOutFailure = false) }
            } else {
                persistCurrentBoard()
            }
        }
    }

    private fun completeLevel(level: PuzzleLevel) {
        timerJob?.cancel()
        soundEngine.playLevelComplete()
        hapticsEngine.levelComplete()

        val state = _gameState.value
        val stars = when {
            state.mistakesCount == 0 -> 3
            state.mistakesCount == 1 -> 2
            else -> 1
        }
        val baseCoins = level.tier.coinReward + (stars * 5) + (if (state.hintsUsedInLevel == 0) 5 else 0)

        viewModelScope.launch {
            val key = repository.boardKey(state.mode, level.levelNumber, state.shapeType)
            repository.clearSavedBoard(key)
            repository.recordLevelCompletion(
                levelNumber = level.levelNumber,
                mode = state.mode,
                seed = level.seed,
                stars = stars,
                moves = state.movesCount,
                timeSeconds = state.elapsedSeconds
            )

            val today = GameRepository.todayDateKey()
            val yesterday = GameRepository.yesterdayDateKey()

            val updatedProfile = repository.updateProfile { p ->
                var newStreak = p.currentStreak
                var newBestStreak = p.bestStreak
                var newLastDaily = p.lastDailyCompletedDate
                if (state.mode == GameMode.DAILY && p.lastDailyCompletedDate != today) {
                    newStreak = if (p.lastDailyCompletedDate == yesterday) p.currentStreak + 1 else 1
                    newBestStreak = maxOf(newBestStreak, newStreak)
                    newLastDaily = today
                }
                val nextHighest = if (state.mode == GameMode.CLASSIC) {
                    maxOf(p.highestUnlockedLevel, level.levelNumber + 1)
                } else p.highestUnlockedLevel
                val nextCurrent = if (state.mode == GameMode.CLASSIC) {
                    maxOf(p.currentLevel, level.levelNumber + 1)
                } else p.currentLevel

                p.copy(
                    currentLevel = nextCurrent,
                    highestUnlockedLevel = nextHighest.coerceAtMost(com.example.core.DifficultyTier.MAX_STAGES),
                    coins = p.coins + baseCoins,
                    totalCoinsEarned = p.totalCoinsEarned + baseCoins,
                    totalLevelsCompleted = p.totalLevelsCompleted + 1,
                    perfectLevels = p.perfectLevels + (if (state.mistakesCount == 0) 1 else 0),
                    noHintLevels = p.noHintLevels + (if (state.hintsUsedInLevel == 0) 1 else 0),
                    fastSolves = p.fastSolves + (if (state.elapsedSeconds in 1..15) 1 else 0),
                    zenCompleted = p.zenCompleted + (if (state.mode == GameMode.ZEN) 1 else 0),
                    timeAttackCompleted = p.timeAttackCompleted + (if (state.mode == GameMode.TIME_ATTACK) 1 else 0),
                    endlessCompleted = p.endlessCompleted + (if (state.mode == GameMode.ENDLESS) 1 else 0),
                    endlessBestStage = if (state.mode == GameMode.ENDLESS) maxOf(p.endlessBestStage, level.levelNumber) else p.endlessBestStage,
                    expertCompleted = p.expertCompleted + (if (state.mode == GameMode.EXPERT) 1 else 0),
                    shapeCompleted = p.shapeCompleted + (if (state.mode == GameMode.SHAPE) 1 else 0),
                    currentStreak = newStreak,
                    bestStreak = newBestStreak,
                    lastDailyCompletedDate = newLastDaily,
                    levelsSinceInterstitial = p.levelsSinceInterstitial + 1
                )
            }

            val shouldShowInterstitial = adsController.shouldShowInterstitial(
                adsRemoved = updatedProfile.adsRemoved,
                completedLevel = level.levelNumber,
                levelsSinceLastAd = updatedProfile.levelsSinceInterstitial,
                lastAdTimestampMs = updatedProfile.lastInterstitialTimestamp
            )
            if (shouldShowInterstitial) {
                repository.updateProfile {
                    it.copy(
                        levelsSinceInterstitial = 0,
                        lastInterstitialTimestamp = System.currentTimeMillis()
                    )
                }
            }

            val newAchIds = repository.evaluateAchievements()
            val achTitle = newAchIds.firstOrNull()?.let { id ->
                soundEngine.playAchievement()
                AchievementCatalog.all.firstOrNull { it.id == id }?.title
            }

            _gameState.update {
                it.copy(
                    phase = GameplayPhase.COMPLETED,
                    starsEarned = stars,
                    coinsEarned = baseCoins,
                    showInterstitialHint = shouldShowInterstitial,
                    lastAchievementUnlockedTitle = achTitle
                )
            }
        }
    }

    fun useHint() {
        val state = _gameState.value
        val level = state.level ?: return
        if (state.phase != GameplayPhase.PLAYING) return

        // Expert mode limits max 1 hint per puzzle
        if (state.mode == GameMode.EXPERT && state.hintsUsedInLevel >= 1) {
            showToast("Expert Mode allows 1 hint per puzzle.")
            return
        }

        val currentHints = profile.value.hints
        if (currentHints <= 0) {
            adsController.requestRewardedAd(RewardedAdPlacement.EXTRA_HINT) {
                viewModelScope.launch {
                    repository.updateProfile { it.copy(hints = it.hints + 1) }
                    soundEngine.playCoin()
                    showToast("+1 Hint earned!")
                }
            }
            return
        }

        val candidate = PuzzleSolver.suggestHint(level, state.removedIds)
        if (candidate == null) {
            showToast("No valid moves remaining.")
            return
        }

        soundEngine.playHint()
        hapticsEngine.tap()
        _gameState.update {
            it.copy(
                hintArrowId = candidate.id,
                hintsUsedInLevel = it.hintsUsedInLevel + 1
            )
        }

        viewModelScope.launch {
            repository.updateProfile {
                it.copy(
                    hints = (it.hints - 1).coerceAtLeast(0),
                    totalHintsUsed = it.totalHintsUsed + 1
                )
            }
            repository.evaluateAchievements()
            persistCurrentBoard()
        }
    }

    fun undoLastMove() {
        val state = _gameState.value
        if (state.phase != GameplayPhase.PLAYING) return
        val lastArrowId = state.undoStack.lastOrNull() ?: run {
            showToast("Nothing to undo.")
            return
        }

        soundEngine.playTap()
        hapticsEngine.tap()

        _gameState.update { cur ->
            cur.copy(
                removedIds = cur.removedIds - lastArrowId,
                undoStack = cur.undoStack.dropLast(1),
                hintArrowId = null
            )
        }
        viewModelScope.launch { persistCurrentBoard() }
    }

    fun restartLevel() {
        val state = _gameState.value
        val level = state.level ?: return
        soundEngine.playTap()
        hapticsEngine.tap()
        startLevel(level.levelNumber, state.mode, state.shapeType, forceRestart = true)
    }

    fun togglePause() {
        val phase = _gameState.value.phase
        soundEngine.playTap()
        if (phase == GameplayPhase.PLAYING) {
            _gameState.update { it.copy(phase = GameplayPhase.PAUSED) }
            viewModelScope.launch { persistCurrentBoard() }
        } else if (phase == GameplayPhase.PAUSED) {
            _gameState.update { it.copy(phase = GameplayPhase.PLAYING) }
        }
    }

    fun requestBonusCoinsAd() {
        val state = _gameState.value
        if (state.bonusClaimed) return
        adsController.requestRewardedAd(RewardedAdPlacement.BONUS_COINS) {
            viewModelScope.launch {
                repository.updateProfile {
                    it.copy(
                        coins = it.coins + 40,
                        totalCoinsEarned = it.totalCoinsEarned + 40
                    )
                }
                _gameState.update { it.copy(bonusClaimed = true, coinsEarned = it.coinsEarned + 40) }
                soundEngine.playCoin()
                showToast("+40 Bonus Coins added!")
            }
        }
    }

    fun requestRestoreLifeAd() {
        adsController.requestRewardedAd(RewardedAdPlacement.RESTORE_LIFE) {
            soundEngine.playCoin()
            _gameState.update {
                it.copy(
                    livesRemaining = 1,
                    remainingTimeSeconds = if (it.isTimeOutFailure) 45 else it.remainingTimeSeconds,
                    isTimeOutFailure = false,
                    phase = GameplayPhase.PLAYING
                )
            }
            startTimer()
            showToast("Life restored! Keep going.")
        }
    }

    fun nextLevel() {
        val state = _gameState.value
        val cur = state.level?.levelNumber ?: 1
        when (state.mode) {
            GameMode.SHAPE -> {
                val shapes = ShapeType.entries
                val nextIdx = ((state.shapeType?.ordinal ?: 0) + 1) % shapes.size
                startLevel(cur + 1, GameMode.SHAPE, shapes[nextIdx], forceRestart = true)
            }
            GameMode.DAILY -> {
                startLevel(profile.value.currentLevel, GameMode.CLASSIC)
            }
            else -> {
                startLevel((cur + 1).coerceAtMost(com.example.core.DifficultyTier.MAX_STAGES), state.mode, forceRestart = true)
            }
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val today = GameRepository.todayDateKey()
            val p = repository.getProfileOnce()
            if (p.lastDailyRewardDate == today) {
                showToast("Today's reward is already claimed.")
                return@launch
            }
            val nextDay = (p.dailyRewardDay % 7) + 1
            val coinBonus = 20 + nextDay * 10
            val hintBonus = if (nextDay == 3 || nextDay == 7) 1 else 0
            repository.updateProfile {
                it.copy(
                    coins = it.coins + coinBonus,
                    totalCoinsEarned = it.totalCoinsEarned + coinBonus,
                    hints = it.hints + hintBonus,
                    lastDailyRewardDate = today,
                    dailyRewardDay = nextDay
                )
            }
            soundEngine.playCoin()
            hapticsEngine.success()
            val hintMsg = if (hintBonus > 0) " & +$hintBonus hint" else ""
            showToast("Day $nextDay reward: +$coinBonus coins$hintMsg!")
        }
    }

    fun selectOrBuyTheme(themeId: String) {
        viewModelScope.launch {
            val theme = GameThemes.byId(themeId)
            val p = repository.getProfileOnce()
            val unlocked = p.unlockedThemeIds.split(',').filter { it.isNotBlank() }.toMutableSet()
            if (themeId in unlocked || theme.price == 0) {
                unlocked.add(themeId)
                repository.updateProfile {
                    it.copy(
                        selectedThemeId = themeId,
                        unlockedThemeIds = unlocked.joinToString(",")
                    )
                }
                soundEngine.playTap()
                showToast("${theme.name} applied.")
            } else if (p.coins >= theme.price) {
                unlocked.add(themeId)
                repository.updateProfile {
                    it.copy(
                        coins = it.coins - theme.price,
                        selectedThemeId = themeId,
                        unlockedThemeIds = unlocked.joinToString(",")
                    )
                }
                repository.evaluateAchievements()
                soundEngine.playCoin()
                hapticsEngine.success()
                showToast("${theme.name} unlocked!")
            } else {
                soundEngine.playBlocked()
                showToast("Need ${theme.price} coins to unlock ${theme.name}.")
            }
        }
    }

    fun buyHintPack(count: Int, cost: Int) {
        viewModelScope.launch {
            val p = repository.getProfileOnce()
            if (p.coins < cost) {
                soundEngine.playBlocked()
                showToast("Not enough coins.")
                return@launch
            }
            repository.updateProfile {
                it.copy(coins = it.coins - cost, hints = it.hints + count)
            }
            soundEngine.playCoin()
            showToast("+$count Hints purchased!")
        }
    }

    fun claimAchievement(id: String) {
        viewModelScope.launch {
            val earned = repository.claimAchievementReward(id)
            if (earned > 0) {
                soundEngine.playCoin()
                hapticsEngine.success()
                showToast("+$earned Coins claimed!")
            }
        }
    }

    fun updateSettings(transform: (SettingsEntity) -> SettingsEntity) {
        viewModelScope.launch {
            val updated = repository.updateSettings(transform)
            applyMediaSettings(updated)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(themeModeId = mode.id) }
    }

    fun purchaseRemoveAds() {
        // Offline-friendly notice wired to Play Billing product SKU
        showToast("Google Play Billing SKU '${com.example.monetization.BillingController.PRODUCT_REMOVE_ADS}' is ready for Store checkout.")
    }

    fun restorePurchases() {
        showToast("No previous Remove Ads purchase found on this device.")
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val ok = repository.importBackupJson(json)
            if (ok) {
                soundEngine.playAchievement()
                showToast("Backup restored successfully.")
            } else {
                soundEngine.playBlocked()
                showToast("Invalid backup file.")
            }
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetAllProgress()
            _levelCache.clear()
            soundEngine.playTap()
            showToast("Progress reset.")
        }
    }

    private suspend fun persistCurrentBoard() {
        val state = _gameState.value
        val level = state.level ?: return
        if (state.phase != GameplayPhase.PLAYING && state.phase != GameplayPhase.PAUSED) return
        val key = repository.boardKey(state.mode, level.levelNumber, state.shapeType)
        repository.saveBoard(
            SavedBoardEntity(
                key = key,
                modeId = state.mode.id,
                levelNumber = level.levelNumber,
                seed = level.seed,
                shapeId = state.shapeType?.id,
                removedIdsCsv = state.removedIds.joinToString(","),
                moveHistoryCsv = state.undoStack.joinToString(","),
                livesRemaining = state.livesRemaining,
                movesCount = state.movesCount,
                mistakesCount = state.mistakesCount,
                hintsUsedInLevel = state.hintsUsedInLevel,
                elapsedSeconds = state.elapsedSeconds,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    fun onAppPaused() {
        viewModelScope.launch { persistCurrentBoard() }
    }

    class Factory(
        private val repository: GameRepository,
        private val soundEngine: SoundEngine,
        private val hapticsEngine: HapticsEngine,
        private val adsController: AdsController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(repository, soundEngine, hapticsEngine, adsController) as T
        }
    }
}
