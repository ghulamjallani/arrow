package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.GameMode
import com.example.core.ShapeType
import com.example.data.PlayerProfileEntity
import com.example.ui.theme.LocalGamePalette

@Composable
fun ModesScreen(
    profile: PlayerProfileEntity,
    onLaunchMode: (GameMode, ShapeType?) -> Unit,
    onOpenDaily: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalGamePalette.current
    var showShapes by remember { mutableStateOf(false) }

    BackHandler {
        if (showShapes) showShapes = false else onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (showShapes) showShapes = false else onBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = palette.primaryText)
            }
            Text(
                text = if (showShapes) "Shape Mode" else stringResource(R.string.game_modes),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.primaryText
            )
        }

        if (!showShapes) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                items(GameMode.entries) { mode ->
                    val (icon, stat) = when (mode) {
                        GameMode.CLASSIC -> Icons.Rounded.PlayArrow to "Level ${profile.currentLevel} of 15,000"
                        GameMode.DAILY -> Icons.Rounded.CalendarToday to "${profile.currentStreak}-day streak"
                        GameMode.TIME_ATTACK -> Icons.Rounded.Timer to "${profile.timeAttackCompleted} won"
                        GameMode.ENDLESS -> Icons.Rounded.AllInclusive to "Best stage ${profile.endlessBestStage.coerceAtLeast(1)}"
                        GameMode.ZEN -> Icons.Rounded.SelfImprovement to "${profile.zenCompleted} completed"
                        GameMode.EXPERT -> Icons.Rounded.Bolt to "${profile.expertCompleted} cleared"
                        GameMode.SHAPE -> Icons.Rounded.Category to "10 original silhouettes"
                    }
                    ModeRow(
                        title = mode.title,
                        subtitle = mode.subtitle,
                        stat = stat,
                        icon = icon,
                        testTag = "mode_${mode.id}",
                        onClick = {
                            when (mode) {
                                GameMode.DAILY -> onOpenDaily()
                                GameMode.SHAPE -> showShapes = true
                                else -> onLaunchMode(mode, null)
                            }
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                items(ShapeType.entries) { shape ->
                    ModeRow(
                        title = shape.title,
                        subtitle = "Validated ${shape.title.lowercase()} silhouette puzzle",
                        stat = "PLAY",
                        icon = Icons.Rounded.Whatshot,
                        testTag = "shape_${shape.id}",
                        onClick = { onLaunchMode(GameMode.SHAPE, shape) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeRow(
    title: String,
    subtitle: String,
    stat: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalGamePalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, palette.boardGridDot, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = palette.surface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                Spacer(Modifier.height(2.dp))
                Text(stat, style = MaterialTheme.typography.labelSmall, color = palette.accent)
            }
            Icon(
                Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
