package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DailyHistoryEntity
import com.example.data.GameRepository
import com.example.data.PlayerProfileEntity
import com.example.ui.components.TactilePrimaryButton
import com.example.ui.theme.LocalGamePalette

@Composable
fun DailyChallengeScreen(
    profile: PlayerProfileEntity,
    history: List<DailyHistoryEntity>,
    onPlayToday: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalGamePalette.current
    val todayKey = GameRepository.todayDateKey()
    val doneToday = history.any { it.dateKey == todayKey && it.completed }
    val historyMap = remember(history) { history.associateBy { it.dateKey } }
    val last28Days = remember { (27 downTo 0).map { GameRepository.dateKeyOffset(it) } }

    BackHandler(onBack = onBack)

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
                .widthIn(max = 600.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = palette.primaryText)
            }
            Text(
                text = stringResource(R.string.daily_challenge),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.primaryText
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Streak Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.boardGridDot, RoundedCornerShape(16.dp))
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(28.dp))
                        Text("${profile.currentStreak}", style = MaterialTheme.typography.headlineMedium, color = palette.primaryText)
                        Text("Current Streak", style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                    }
                    Box(Modifier.size(width = 1.dp, height = 44.dp).background(palette.boardGridDot))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.success, modifier = Modifier.size(28.dp))
                        Text("${profile.bestStreak}", style = MaterialTheme.typography.headlineMedium, color = palette.primaryText)
                        Text("Best Streak", style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                    }
                }
            }

            TactilePrimaryButton(
                text = if (doneToday) "Replay Today's Puzzle" else "Play Today's Challenge",
                onClick = onPlayToday,
                testTag = "play_daily_button",
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Last 28 Days",
                style = MaterialTheme.typography.titleMedium,
                color = palette.primaryText
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(last28Days) { dayKey ->
                    val completed = historyMap[dayKey]?.completed == true
                    val isToday = dayKey == todayKey
                    val dayNum = dayKey % 100
                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                when {
                                    completed -> palette.success.copy(alpha = 0.2f)
                                    isToday -> palette.accent.copy(alpha = 0.14f)
                                    else -> palette.surface
                                }
                            )
                            .border(
                                width = if (isToday) 1.5.dp else 1.dp,
                                color = when {
                                    completed -> palette.success
                                    isToday -> palette.accent
                                    else -> palette.boardGridDot
                                },
                                shape = RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dayNum.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal),
                            color = if (completed) palette.success else palette.primaryText
                        )
                    }
                }
            }
        }
    }
}
