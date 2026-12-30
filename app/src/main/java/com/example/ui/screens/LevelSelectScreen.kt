package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DifficultyTier
import com.example.data.LevelRecordEntity
import com.example.data.PlayerProfileEntity
import com.example.ui.theme.LocalGamePalette

@Composable
fun LevelSelectScreen(
    profile: PlayerProfileEntity,
    records: List<LevelRecordEntity>,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalGamePalette.current
    var selectedTier by remember { mutableStateOf(DifficultyTier.forLevel(profile.currentLevel)) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var jumpInput by remember { mutableStateOf("") }
    var pageOffset by remember(selectedTier) { mutableStateOf(0) }

    val recordsByLevel = remember(records) { records.associateBy { it.levelNumber } }
    val pageSize = 100
    val totalInTier = selectedTier.maxLevel - selectedTier.minLevel + 1
    val totalPages = (totalInTier + pageSize - 1) / pageSize
    val rangeStart = selectedTier.minLevel + pageOffset * pageSize
    val rangeEnd = minOf(selectedTier.maxLevel, rangeStart + pageSize - 1)
    val levels = remember(rangeStart, rangeEnd) { (rangeStart..rangeEnd).toList() }

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = palette.primaryText)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.levels),
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.primaryText
                )
                Text(
                    text = "15,000 Validated Stages · #${profile.highestUnlockedLevel} unlocked",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText
                )
            }
            IconButton(
                onClick = { showJumpDialog = true },
                modifier = Modifier.testTag("jump_level_button")
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Jump to level", tint = palette.primaryText)
            }
        }

        // Difficulty Tier Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DifficultyTier.entries.forEach { tier ->
                val active = tier == selectedTier
                FilterChip(
                    selected = active,
                    onClick = { selectedTier = tier },
                    label = { Text(tier.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent,
                        selectedLabelColor = palette.onAccent,
                        labelColor = palette.primaryText
                    )
                )
            }
        }

        // Range page selector for large tiers
        if (totalPages > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val step = (totalPages / 10).coerceAtLeast(1)
                val pageIndices = (0 until totalPages step step).toMutableList().apply {
                    if (lastOrNull() != totalPages - 1) add(totalPages - 1)
                }
                for (p in pageIndices) {
                    val s = selectedTier.minLevel + p * pageSize
                    val e = minOf(selectedTier.maxLevel, s + pageSize - 1)
                    TextButton(onClick = { pageOffset = p }) {
                        Text(
                            text = "$s–$e",
                            color = if (pageOffset == p) palette.accent else palette.secondaryText,
                            fontWeight = if (pageOffset == p) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // Level Grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 68.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 760.dp)
        ) {
            items(levels, key = { it }) { lvl ->
                val record = recordsByLevel[lvl]
                val isUnlocked = lvl <= profile.highestUnlockedLevel || lvl <= 10
                val isCurrent = lvl == profile.currentLevel
                Surface(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = if (isCurrent) palette.accent else palette.boardGridDot,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(enabled = isUnlocked) { onSelectLevel(lvl) }
                        .testTag("level_cell_$lvl"),
                    color = if (isUnlocked) palette.surface else palette.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!isUnlocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Locked",
                                tint = palette.secondaryText.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = lvl.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isUnlocked) palette.primaryText else palette.secondaryText.copy(alpha = 0.6f)
                        )
                        if (record != null) {
                            Spacer(Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                for (s in 1..3) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = if (s <= record.stars) Color(0xFFD99B26) else palette.boardGridDot,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJumpDialog) {
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            containerColor = palette.surface,
            title = { Text("Jump to Level (1–15,000)", color = palette.primaryText) },
            text = {
                OutlinedTextField(
                    value = jumpInput,
                    onValueChange = { if (it.length <= 5) jumpInput = it.filter(Char::isDigit) },
                    label = { Text("Level number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val target = jumpInput.toIntOrNull()?.coerceIn(1, DifficultyTier.MAX_STAGES)
                    showJumpDialog = false
                    jumpInput = ""
                    if (target != null) {
                        onSelectLevel(target)
                    }
                }) {
                    Text("Play")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) { Text("Cancel") }
            }
        )
    }
}
