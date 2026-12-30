package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DifficultyTier
import com.example.data.GameRepository
import com.example.data.PlayerProfileEntity
import com.example.ui.components.Animated3DArrowBackdrop
import com.example.ui.components.Animated3DHeroStage
import com.example.ui.components.DepthCard3D
import com.example.ui.components.ResourcePill
import com.example.ui.components.Tactile3DPlayButton
import com.example.ui.components.TestBannerAdBar
import com.example.ui.components.shadeColor
import com.example.ui.theme.LocalGamePalette

@Composable
fun MainMenuScreen(
    profile: PlayerProfileEntity,
    totalStars: Int,
    reducedMotion: Boolean,
    showBannerAd: Boolean,
    isWifiConnected: Boolean,
    onPlayContinue: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenRankings: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenModes: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
    onClaimDailyReward: () -> Unit,
    onRemoveAds: () -> Unit,
    onBuyHintPack: () -> Unit
) {
    val palette = LocalGamePalette.current
    val todayKey = GameRepository.todayDateKey()
    val dailyRewardAvailable = profile.lastDailyRewardDate != todayKey
    val dailyDoneToday = profile.lastDailyCompletedDate == todayKey
    val currentTier = DifficultyTier.forLevel(profile.currentLevel)
    val isDark = (palette.background.red + palette.background.green + palette.background.blue) / 3f < 0.42f
    val cardLip = remember(palette.surface, palette.boardGridDot, isDark) {
        if (isDark) shadeColor(palette.surface, 0.56f) else lerp(palette.surface, palette.primaryText, 0.13f)
    }

    // Crisp staggered 3D reveal on menu entry
    val entrance = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            entrance.snapTo(1f)
        } else {
            entrance.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
    }
    val e = entrance.value

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // Spatial 3D atmosphere with perspective floor grid & drifting extruded arrow prisms
        Animated3DArrowBackdrop(
            primaryColor = palette.primaryText,
            accentColor = palette.accent,
            surfaceColor = palette.surface,
            isDark = isDark,
            reducedMotion = reducedMotion
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: resources + achievements + settings (all 48dp+ touch targets)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ResourcePill(
                    coins = profile.coins,
                    hints = profile.hints,
                    onClick = onBuyHintPack,
                    modifier = Modifier.testTag("menu_resource_pill")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surface.copy(alpha = 0.9f),
                        modifier = Modifier.border(1.dp, palette.boardGridDot, RoundedCornerShape(14.dp))
                    ) {
                        IconButton(
                            onClick = onOpenAchievements,
                            modifier = Modifier.testTag("menu_achievements_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = stringResource(R.string.achievements),
                                tint = palette.primaryText
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surface.copy(alpha = 0.9f),
                        modifier = Modifier.border(1.dp, palette.boardGridDot, RoundedCornerShape(14.dp))
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("menu_settings_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.settings),
                                tint = palette.primaryText
                            )
                        }
                    }
                }
            }

            // Main scrollable body centered for both phones and tablets
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(4.dp))

                // Interactive 3D Animated Arrow Maze Diorama
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = e
                            translationY = (1f - e) * -28f
                            rotationX = (1f - e) * 14f
                            cameraDistance = 12f * density
                            scaleX = 0.92f + 0.08f * e
                            scaleY = 0.92f + 0.08f * e
                        }
                ) {
                    Animated3DHeroStage(
                        primaryColor = palette.primaryText,
                        accentColor = palette.accent,
                        successColor = palette.success,
                        surfaceColor = palette.surface,
                        isDark = isDark,
                        reducedMotion = reducedMotion,
                        height = 204.dp
                    )
                }

                // Title & Stats Pill
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = e
                        translationY = (1f - e) * 18f
                    }
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primaryText
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(palette.surface.copy(alpha = 0.92f))
                            .border(1.dp, palette.boardGridDot, RoundedCornerShape(20.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color(0xFFD99B26),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$totalStars Stars · ${profile.totalLevelsCompleted} Cleared",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primaryText
                        )
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(palette.accent)
                        )
                        Text(
                            text = "15,000 Stages",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.accent
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Extruded 3D Primary Play / Continue Action
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = e
                            translationY = (1f - e) * 24f
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Tactile3DPlayButton(
                        text = "${stringResource(R.string.play)} · Level ${profile.currentLevel}",
                        onClick = onPlayContinue,
                        reducedMotion = reducedMotion,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = palette.onAccent,
                                modifier = Modifier.size(28.dp)
                            )
                        },
                        testTag = "play_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (profile.currentLevel <= 10) {
                            "Easy Warm-Up (1–10) · Harder from Level 11"
                        } else {
                            "${currentTier.label} Tier · Classic Mode"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText
                    )
                }

                Spacer(Modifier.height(18.dp))

                // 3D Depth Action Cards
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = e
                            translationY = (1f - e) * 32f
                        },
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Daily Challenge Card
                    DepthCard3D(
                        onClick = onOpenDaily,
                        surfaceColor = palette.surface,
                        lipColor = cardLip,
                        borderColor = palette.boardGridDot,
                        testTag = "daily_challenge_card",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(palette.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.daily_challenge),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primaryText
                                )
                                Text(
                                    text = if (dailyDoneToday) {
                                        "Completed · ${profile.currentStreak}-day streak"
                                    } else {
                                        "Today's puzzle ready · ${profile.currentStreak}-day streak"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (dailyDoneToday) palette.success else palette.secondaryText
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (dailyDoneToday) palette.success.copy(alpha = 0.14f)
                                        else palette.accent.copy(alpha = 0.12f)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (dailyDoneToday) "DONE" else "PLAY",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (dailyDoneToday) palette.success else palette.accent
                                )
                            }
                        }
                    }

                    // Player Rankings Row (Wi-Fi gated)
                    DepthCard3D(
                        onClick = onOpenRankings,
                        surfaceColor = palette.surface,
                        lipColor = cardLip,
                        borderColor = palette.boardGridDot,
                        testTag = "rankings_card",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        if (isWifiConnected) palette.accent.copy(alpha = 0.14f)
                                        else palette.error.copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isWifiConnected) Icons.Rounded.Leaderboard else Icons.Rounded.WifiOff,
                                    contentDescription = null,
                                    tint = if (isWifiConnected) palette.accent else palette.error,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.rankings),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primaryText
                                )
                                Text(
                                    text = if (isWifiConnected) {
                                        "Levels, stars & times by division"
                                    } else {
                                        "No Wi-Fi · Connect to view rankings"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isWifiConnected) palette.secondaryText else palette.error
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isWifiConnected) palette.accent.copy(alpha = 0.12f)
                                        else palette.error.copy(alpha = 0.12f)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (isWifiConnected) "VIEW" else "NO WI-FI",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isWifiConnected) palette.accent else palette.error
                                )
                            }
                        }
                    }

                    // 2x2 3D Navigation Tile Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MenuTile3D(
                            title = stringResource(R.string.levels),
                            subtitle = "15,000 Stages",
                            icon = Icons.Rounded.GridView,
                            lipColor = cardLip,
                            onClick = onOpenLevels,
                            testTag = "levels_tile",
                            modifier = Modifier.weight(1f)
                        )
                        MenuTile3D(
                            title = stringResource(R.string.game_modes),
                            subtitle = "7 Ways to Play",
                            icon = Icons.Rounded.Extension,
                            lipColor = cardLip,
                            onClick = onOpenModes,
                            testTag = "modes_tile",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MenuTile3D(
                            title = stringResource(R.string.themes),
                            subtitle = "10 Styles",
                            icon = Icons.Rounded.Palette,
                            lipColor = cardLip,
                            onClick = onOpenThemes,
                            testTag = "themes_tile",
                            modifier = Modifier.weight(1f)
                        )
                        MenuTile3D(
                            title = stringResource(R.string.daily_reward),
                            subtitle = if (dailyRewardAvailable) "Claim Today!" else "Claimed",
                            icon = Icons.Rounded.CardGiftcard,
                            highlight = dailyRewardAvailable,
                            lipColor = if (dailyRewardAvailable) shadeColor(palette.accent, 0.72f) else cardLip,
                            onClick = onClaimDailyReward,
                            testTag = "daily_reward_tile",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!profile.adsRemoved) {
                        DepthCard3D(
                            onClick = onRemoveAds,
                            surfaceColor = palette.surfaceVariant,
                            lipColor = cardLip,
                            borderColor = palette.boardGridDot,
                            depth = 3.dp,
                            testTag = "remove_ads_row",
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = null,
                                    tint = palette.primaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Remove Ads · One-Time Purchase",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.primaryText
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
            }

            if (showBannerAd) {
                TestBannerAdBar()
            }
        }
    }
}

@Composable
private fun MenuTile3D(
    title: String,
    subtitle: String,
    icon: ImageVector,
    lipColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val palette = LocalGamePalette.current
    DepthCard3D(
        onClick = onClick,
        surfaceColor = palette.surface,
        lipColor = lipColor,
        borderColor = if (highlight) palette.accent else palette.boardGridDot,
        depth = 4.dp,
        cornerRadius = 16.dp,
        testTag = testTag,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (highlight) palette.accent.copy(alpha = 0.16f)
                        else palette.primaryText.copy(alpha = 0.06f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlight) palette.accent else palette.primaryText,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primaryText
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (highlight) palette.accent else palette.secondaryText
                )
            }
        }
    }
}
