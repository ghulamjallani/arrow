package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.GameMode
import com.example.data.PlayerProfileEntity
import com.example.data.SettingsEntity
import com.example.ui.ActiveGameState
import com.example.ui.GameplayPhase
import com.example.ui.components.AnimatedLevelCompleteOverlay
import com.example.ui.components.ArrowBoardCanvas
import com.example.ui.theme.LocalGamePalette

@Composable
fun GameplayScreen(
    gameState: ActiveGameState,
    profile: PlayerProfileEntity,
    settings: SettingsEntity,
    onArrowTap: (Int) -> Unit,
    onHint: () -> Unit,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onPauseToggle: () -> Unit,
    onBack: () -> Unit,
    onNextLevel: () -> Unit,
    onClaimBonusCoins: () -> Unit,
    onRestoreLife: () -> Unit
) {
    val palette = LocalGamePalette.current
    val level = gameState.level

    BackHandler {
        when (gameState.phase) {
            GameplayPhase.PLAYING -> onPauseToggle()
            GameplayPhase.PAUSED -> onPauseToggle()
            else -> onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top HUD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("game_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = palette.primaryText
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val headerText = when (gameState.mode) {
                        GameMode.DAILY -> "Daily Challenge"
                        GameMode.SHAPE -> "${gameState.shapeType?.title ?: "Shape"} Puzzle"
                        GameMode.ZEN -> "Zen · ${level?.levelNumber ?: 1}"
                        GameMode.TIME_ATTACK -> "Time Attack · ${level?.levelNumber ?: 1}"
                        GameMode.ENDLESS -> "Endless · Stage ${level?.levelNumber ?: 1}"
                        GameMode.EXPERT -> "Expert · ${level?.levelNumber ?: 1}"
                        GameMode.CLASSIC -> "Level ${level?.levelNumber ?: 1}"
                    }
                    Text(
                        text = headerText,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.primaryText
                    )

                    Spacer(Modifier.height(3.dp))

                    // Lives or Zen / Timer
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (gameState.mode == GameMode.ZEN) {
                            Icon(
                                imageVector = Icons.Rounded.AllInclusive,
                                contentDescription = "Unlimited lives",
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Relaxed Mode",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText
                            )
                        } else {
                            for (i in 1..gameState.maxLives) {
                                val filled = i <= gameState.livesRemaining
                                val heartScale by animateFloatAsState(
                                    targetValue = if (filled) 1f else 0.78f,
                                    animationSpec = spring(dampingRatio = 0.5f),
                                    label = "heartScale"
                                )
                                Icon(
                                    imageVector = if (filled) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = if (filled) "Life remaining" else "Life lost",
                                    tint = if (filled) palette.error else palette.secondaryText.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .size(18.dp)
                                        .scale(heartScale)
                                )
                            }
                        }

                        if (gameState.mode == GameMode.TIME_ATTACK) {
                            Spacer(Modifier.width(10.dp))
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = if (gameState.remainingTimeSeconds <= 15) palette.error else palette.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = formatTime(gameState.remainingTimeSeconds),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (gameState.remainingTimeSeconds <= 15) palette.error else palette.primaryText
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onPauseToggle,
                    modifier = Modifier.testTag("game_pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = stringResource(R.string.pause),
                        tint = palette.primaryText
                    )
                }
            }

            // Minimal progress indicator
            val totalArrows = level?.arrows?.size ?: 1
            val cleared = gameState.removedIds.size
            val progress by animateFloatAsState(
                targetValue = (cleared.toFloat() / totalArrows.coerceAtLeast(1)).coerceIn(0f, 1f),
                animationSpec = spring(),
                label = "levelProgress"
            )
            LinearProgressIndicator(
                progress = { progress },
                color = palette.accent,
                trackColor = palette.boardGridDot,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 20.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
            )

            // Subtle tutorial guidance line for Levels 1-3 only
            if (gameState.mode == GameMode.CLASSIC && (level?.levelNumber ?: 99) <= 3) {
                Text(
                    text = when (level?.levelNumber) {
                        1 -> "Tap an arrow to slide it out along its path"
                        2 -> "Clear blocking arrows first to open paths"
                        else -> "Pinch to zoom · Double-tap to reset view"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp, start = 20.dp, end = 20.dp)
                )
            }

            // Center interactive puzzle board (dominant screen area)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                if (level == null || gameState.phase == GameplayPhase.LOADING) {
                    CircularProgressIndicator(color = palette.accent)
                } else {
                    ArrowBoardCanvas(
                        level = level,
                        removedIds = gameState.removedIds,
                        hintArrowId = gameState.hintArrowId,
                        escapingArrows = gameState.escapingArrows,
                        blockedArrow = gameState.blockedArrow,
                        palette = palette,
                        thicknessScale = settings.arrowThicknessScale,
                        reducedMotion = settings.reducedMotion,
                        visualFeedbackFlash = settings.visualFeedbackForAudio,
                        onArrowTap = onArrowTap,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Bottom Action Dock (Hint / Undo / Restart)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockActionButton(
                    icon = Icons.Rounded.Lightbulb,
                    label = stringResource(R.string.hint),
                    badgeText = profile.hints.toString(),
                    accent = true,
                    onClick = onHint,
                    testTag = "hint_button"
                )
                DockActionButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = stringResource(R.string.undo),
                    badgeText = null,
                    enabled = gameState.undoStack.isNotEmpty(),
                    onClick = onUndo,
                    testTag = "undo_button"
                )
                DockActionButton(
                    icon = Icons.Rounded.Refresh,
                    label = stringResource(R.string.restart),
                    badgeText = null,
                    onClick = onRestart,
                    testTag = "restart_button"
                )
            }
        }

        // Pause Overlay
        AnimatedVisibility(
            visible = gameState.phase == GameplayPhase.PAUSED,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(onClick = onPauseToggle),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = palette.surface,
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 340.dp)
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.paused),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.primaryText
                        )
                        Text(
                            text = "${gameState.removedIds.size} / ${level?.arrows?.size ?: 0} arrows escaped",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onPauseToggle,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.resume))
                        }
                        OutlinedButton(
                            onClick = onRestart,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Text(stringResource(R.string.restart), color = palette.primaryText)
                        }
                        TextButton(onClick = onBack) {
                            Text(stringResource(R.string.main_menu), color = palette.secondaryText)
                        }
                    }
                }
            }
        }

        // Animated Level Complete Overlay + Sunburst + Confetti
        AnimatedLevelCompleteOverlay(
            visible = gameState.phase == GameplayPhase.COMPLETED,
            levelNumber = level?.levelNumber ?: profile.currentLevel,
            starsEarned = gameState.starsEarned,
            coinsEarned = gameState.coinsEarned,
            movesCount = gameState.movesCount,
            elapsedSeconds = gameState.elapsedSeconds,
            livesRemaining = gameState.livesRemaining,
            maxLives = gameState.maxLives,
            mode = gameState.mode,
            achievementTitle = gameState.lastAchievementUnlockedTitle,
            bonusClaimed = gameState.bonusClaimed,
            adsRemoved = profile.adsRemoved,
            reducedMotion = settings.reducedMotion,
            onNextLevel = onNextLevel,
            onRestart = onRestart,
            onClaimBonusCoins = onClaimBonusCoins,
            formatTime = ::formatTime
        )

        // Game Over Overlay
        AnimatedVisibility(
            visible = gameState.phase == GameplayPhase.GAME_OVER,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.50f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surface,
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 340.dp)
                        .fillMaxWidth()
                        .testTag("game_over_dialog")
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (gameState.isTimeOutFailure) "Time's Up" else stringResource(R.string.game_over),
                            style = MaterialTheme.typography.headlineMedium,
                            color = palette.error
                        )
                        Text(
                            text = if (gameState.isTimeOutFailure) {
                                "The timer ran out before every arrow escaped."
                            } else {
                                "You ran out of lives. Try again or restore a life."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = onRestart,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("gameover_restart_button")
                        ) {
                            Text(stringResource(R.string.restart))
                        }
                        if (!profile.adsRemoved) {
                            OutlinedButton(
                                onClick = onRestoreLife,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = palette.error, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (gameState.isTimeOutFailure) "+45s Time (Ad)" else "Restore 1 Life (Ad)",
                                    color = palette.primaryText
                                )
                            }
                        }
                        TextButton(onClick = onBack) {
                            Text(stringResource(R.string.main_menu), color = palette.secondaryText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    label: String,
    badgeText: String?,
    onClick: () -> Unit,
    testTag: String,
    accent: Boolean = false,
    enabled: Boolean = true
) {
    val palette = LocalGamePalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            !enabled -> palette.surfaceVariant.copy(alpha = 0.45f)
                            accent -> palette.accent.copy(alpha = 0.14f)
                            else -> palette.surface
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (accent && enabled) palette.accent.copy(alpha = 0.4f) else palette.boardGridDot,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = when {
                        !enabled -> palette.secondaryText.copy(alpha = 0.4f)
                        accent -> palette.accent
                        else -> palette.primaryText
                    },
                    modifier = Modifier.size(23.dp)
                )
            }
            if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.onAccent
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) palette.secondaryText else palette.secondaryText.copy(alpha = 0.45f)
        )
    }
}

@Composable
private fun StatBlock(label: String, value: String) {
    val palette = LocalGamePalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.primaryText
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.secondaryText
        )
    }
}

private fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%d:%02d".format(m, s)
}
