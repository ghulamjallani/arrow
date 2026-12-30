package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.core.AppLanguage
import com.example.core.GameMode
import com.example.core.GameThemes
import com.example.core.ThemeMode
import com.example.ui.GameViewModel
import com.example.ui.components.RewardedAdDialog
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.DailyChallengeScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.ModesScreen
import com.example.ui.screens.RankingsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.theme.ArrowEscapeTheme
import kotlinx.coroutines.launch

private object Routes {
    const val SPLASH = "splash"
    const val MENU = "menu"
    const val GAMEPLAY = "gameplay"
    const val LEVELS = "levels"
    const val MODES = "modes"
    const val DAILY = "daily"
    const val RANKINGS = "rankings"
    const val THEMES = "themes"
    const val ACHIEVEMENTS = "achievements"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {

    private var gameViewModelRef: GameViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as ArrowEscapeApp).container

        setContent {
            val vm: GameViewModel = viewModel(
                factory = GameViewModel.Factory(
                    repository = appContainer.repository,
                    soundEngine = appContainer.soundEngine,
                    hapticsEngine = appContainer.hapticsEngine,
                    adsController = appContainer.adsController
                )
            )
            gameViewModelRef = vm
            ArrowEscapeRoot(
                vm = vm,
                wifiMonitor = appContainer.wifiMonitor,
                rankingRepository = appContainer.rankingRepository
            )
        }
    }

    override fun onPause() {
        super.onPause()
        gameViewModelRef?.onAppPaused()
    }
}

@Composable
private fun ArrowEscapeRoot(
    vm: GameViewModel,
    wifiMonitor: com.example.network.WifiMonitor,
    rankingRepository: com.example.rankings.RankingRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profile by vm.profile.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val gameState by vm.gameState.collectAsStateWithLifecycle()
    val records by vm.classicRecords.collectAsStateWithLifecycle()
    val totalStars by vm.totalStars.collectAsStateWithLifecycle()
    val achievements by vm.achievements.collectAsStateWithLifecycle()
    val dailyHistory by vm.dailyHistory.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val pendingAd by vm.adsController.pendingRewardedAd.collectAsStateWithLifecycle()
    val isWifiConnected by wifiMonitor.isWifiConnected.collectAsStateWithLifecycle()

    val bestTimeSeconds = remember(records) {
        records.mapNotNull { r -> r.bestTimeSeconds.takeIf { it > 0 } }.minOrNull() ?: 0
    }
    val totalTimeSeconds = remember(records) {
        records.sumOf { it.bestTimeSeconds.coerceAtLeast(0) }
    }

    val systemDark = isSystemInDarkTheme()
    val palette = GameThemes.resolve(
        themeId = profile.selectedThemeId,
        themeMode = ThemeMode.fromId(settings.themeModeId),
        systemDark = systemDark,
        highContrast = settings.highContrast
    )
    val language = AppLanguage.fromCode(settings.languageCode)
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    // Storage Access Framework backup export/import (supports Google Drive via system picker!)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val json = vm.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.isSuccess
                vm.showToast(if (ok) "Backup saved successfully." else "Could not write backup file.")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (text != null) {
                    vm.importBackupJson(text)
                } else {
                    vm.showToast("Could not read backup file.")
                }
            }
        }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearToast()
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        ArrowEscapeTheme(palette = palette) {
            Box(modifier = Modifier.fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.SPLASH
                ) {
                    composable(Routes.SPLASH) {
                        SplashScreen(
                            reducedMotion = settings.reducedMotion,
                            onFinished = {
                                navController.navigate(Routes.MENU) {
                                    popUpTo(Routes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(Routes.MENU) {
                        MainMenuScreen(
                            profile = profile,
                            totalStars = totalStars,
                            reducedMotion = settings.reducedMotion,
                            showBannerAd = vm.adsController.canShowBanner(
                                adsRemoved = profile.adsRemoved,
                                isGameplayScreen = false,
                                isTutorial = profile.currentLevel <= 10
                            ),
                            isWifiConnected = isWifiConnected,
                            onPlayContinue = {
                                vm.soundEngine.playTap()
                                vm.startLevel(profile.currentLevel, GameMode.CLASSIC)
                                navController.navigate(Routes.GAMEPLAY)
                            },
                            onOpenDaily = {
                                vm.soundEngine.playTap()
                                navController.navigate(Routes.DAILY)
                            },
                            onOpenRankings = {
                                vm.soundEngine.playTap()
                                wifiMonitor.refresh()
                                navController.navigate(Routes.RANKINGS)
                            },
                            onOpenLevels = {
                                vm.soundEngine.playTap()
                                navController.navigate(Routes.LEVELS)
                            },
                            onOpenModes = {
                                vm.soundEngine.playTap()
                                navController.navigate(Routes.MODES)
                            },
                            onOpenThemes = {
                                vm.soundEngine.playTap()
                                navController.navigate(Routes.THEMES)
                            },
                            onOpenAchievements = {
                                vm.soundEngine.playTap()
                                navController.navigate(Routes.ACHIEVEMENTS)
                            },
                            onOpenSettings = {
                                vm.soundEngine.playTap()
                                navController.navigate(Routes.SETTINGS)
                            },
                            onClaimDailyReward = { vm.claimDailyReward() },
                            onRemoveAds = { vm.purchaseRemoveAds() },
                            onBuyHintPack = {
                                vm.soundEngine.playTap()
                                navController.navigate(Routes.THEMES)
                            }
                        )
                    }

                    composable(Routes.GAMEPLAY) {
                        GameplayScreen(
                            gameState = gameState,
                            profile = profile,
                            settings = settings,
                            onArrowTap = vm::onArrowTap,
                            onHint = vm::useHint,
                            onUndo = vm::undoLastMove,
                            onRestart = vm::restartLevel,
                            onPauseToggle = vm::togglePause,
                            onBack = {
                                vm.onAppPaused()
                                navController.popBackStack()
                            },
                            onNextLevel = vm::nextLevel,
                            onClaimBonusCoins = vm::requestBonusCoinsAd,
                            onRestoreLife = vm::requestRestoreLifeAd
                        )
                    }

                    composable(Routes.LEVELS) {
                        LevelSelectScreen(
                            profile = profile,
                            records = records,
                            onSelectLevel = { lvl ->
                                vm.soundEngine.playTap()
                                vm.startLevel(lvl, GameMode.CLASSIC)
                                navController.navigate(Routes.GAMEPLAY)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.MODES) {
                        ModesScreen(
                            profile = profile,
                            onLaunchMode = { mode, shape ->
                                vm.soundEngine.playTap()
                                vm.startLevel(1, mode, shape, forceRestart = true)
                                navController.navigate(Routes.GAMEPLAY)
                            },
                            onOpenDaily = {
                                vm.soundEngine.playTap()
                                navController.navigate(Routes.DAILY)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.DAILY) {
                        DailyChallengeScreen(
                            profile = profile,
                            history = dailyHistory,
                            onPlayToday = {
                                vm.soundEngine.playTap()
                                vm.startLevel(1, GameMode.DAILY)
                                navController.navigate(Routes.GAMEPLAY)
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.RANKINGS) {
                        RankingsScreen(
                            wifiMonitor = wifiMonitor,
                            rankingRepository = rankingRepository,
                            highestLevel = profile.highestUnlockedLevel,
                            levelsCompleted = profile.totalLevelsCompleted,
                            totalStars = totalStars,
                            bestTimeSeconds = bestTimeSeconds,
                            totalTimeSeconds = totalTimeSeconds,
                            onShowMessage = vm::showToast,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.THEMES) {
                        ThemesScreen(
                            profile = profile,
                            settings = settings,
                            onSelectOrBuyTheme = vm::selectOrBuyTheme,
                            onThicknessChange = { scale ->
                                vm.updateSettings { it.copy(arrowThicknessScale = scale) }
                            },
                            onBuyHints = vm::buyHintPack,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.ACHIEVEMENTS) {
                        AchievementsScreen(
                            items = achievements,
                            onClaim = vm::claimAchievement,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            onUpdateSettings = vm::updateSettings,
                            onExportBackup = {
                                exportLauncher.launch("arrow_escape_backup.json")
                            },
                            onImportBackup = {
                                importLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                            onRestorePurchases = vm::restorePurchases,
                            onResetProgress = vm::resetProgress,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                // Rewarded ad confirmation dialog
                pendingAd?.let { placement ->
                    RewardedAdDialog(
                        placement = placement,
                        onClaim = { vm.adsController.completePendingRewardedAd() },
                        onDismiss = { vm.adsController.dismissPendingRewardedAd() }
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                )
            }
        }
    }
}
