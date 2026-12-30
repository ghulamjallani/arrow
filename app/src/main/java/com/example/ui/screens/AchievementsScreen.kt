package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AchievementCatalog
import com.example.data.AchievementEntity
import com.example.ui.theme.LocalGamePalette

@Composable
fun AchievementsScreen(
    items: List<AchievementEntity>,
    onClaim: (String) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalGamePalette.current
    val entityMap = remember(items) { items.associateBy { it.id } }
    val unlockedCount = items.count { it.unlocked }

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
                .widthIn(max = 680.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = palette.primaryText)
            }
            Column {
                Text(
                    text = stringResource(R.string.achievements),
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.primaryText
                )
                Text(
                    text = "$unlockedCount / ${AchievementCatalog.all.size} Unlocked",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
        ) {
            items(AchievementCatalog.all, key = { it.id }) { def ->
                val state = entityMap[def.id]
                val progress = (state?.progress ?: 0).coerceAtMost(def.target)
                val unlocked = state?.unlocked == true
                val claimed = state?.rewardClaimed == true

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = if (unlocked && !claimed) 1.5.dp else 1.dp,
                            color = if (unlocked && !claimed) palette.success else palette.boardGridDot,
                            shape = RoundedCornerShape(14.dp)
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = if (unlocked) palette.success else palette.secondaryText.copy(alpha = 0.45f),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(def.title, style = MaterialTheme.typography.titleMedium, color = palette.primaryText)
                            Text(def.description, style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (progress.toFloat() / def.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                color = if (unlocked) palette.success else palette.accent,
                                trackColor = palette.boardGridDot,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$progress / ${def.target} · +${def.coinReward} coins",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText
                            )
                        }
                        if (unlocked && !claimed) {
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = { onClaim(def.id) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.success),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Claim")
                            }
                        }
                    }
                }
            }
        }
    }
}
