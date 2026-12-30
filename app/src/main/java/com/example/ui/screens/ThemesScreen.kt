package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.GameThemePalette
import com.example.core.GameThemes
import com.example.data.PlayerProfileEntity
import com.example.data.SettingsEntity
import com.example.ui.components.ResourcePill
import com.example.ui.theme.LocalGamePalette

@Composable
fun ThemesScreen(
    profile: PlayerProfileEntity,
    settings: SettingsEntity,
    onSelectOrBuyTheme: (String) -> Unit,
    onThicknessChange: (Float) -> Unit,
    onBuyHints: (Int, Int) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalGamePalette.current
    val unlockedSet = profile.unlockedThemeIds.split(',').filter { it.isNotBlank() }.toSet()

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
                .widthIn(max = 720.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = palette.primaryText)
            }
            Text(
                text = stringResource(R.string.themes),
                style = MaterialTheme.typography.headlineSmall,
                color = palette.primaryText,
                modifier = Modifier.weight(1f)
            )
            ResourcePill(coins = profile.coins, hints = profile.hints)
            Spacer(Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 720.dp)
        ) {
            // Arrow thickness customization
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .border(1.dp, palette.boardGridDot, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Arrow Thickness", style = MaterialTheme.typography.titleSmall, color = palette.primaryText)
                        Text("${(settings.arrowThicknessScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                    }
                    Slider(
                        value = settings.arrowThicknessScale,
                        onValueChange = onThicknessChange,
                        valueRange = 0.75f..1.35f,
                        steps = 5
                    )
                }
            }

            // Hint Shop strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onBuyHints(3, 75) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceVariant, contentColor = palette.primaryText),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("3 Hints · 75")
                }
                Button(
                    onClick = { onBuyHints(10, 200) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceVariant, contentColor = palette.primaryText),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("10 Hints · 200")
                }
            }

            // 10 Theme Gallery Cards
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(GameThemes.all, key = { it.id }) { item ->
                    val unlocked = item.price == 0 || item.id in unlockedSet
                    val selected = profile.selectedThemeId == item.id
                    ThemeCard(
                        theme = item,
                        unlocked = unlocked,
                        selected = selected,
                        onClick = { onSelectOrBuyTheme(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: GameThemePalette,
    unlocked: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalGamePalette.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) palette.accent else palette.boardGridDot,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .testTag("theme_${theme.id}"),
        color = palette.surface
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // Live miniature vector board preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(theme.boardBackground)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c1 = theme.arrowColors.first()
                    val c2 = theme.arrowColors.getOrElse(1) { theme.accent }
                    val stroke = size.height * 0.14f
                    val p1 = Path().apply {
                        moveTo(size.width * 0.15f, size.height * 0.65f)
                        lineTo(size.width * 0.15f, size.height * 0.30f)
                        lineTo(size.width * 0.56f, size.height * 0.30f)
                    }
                    drawPath(p1, c1, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawCircle(c1, stroke * 0.55f, Offset(size.width * 0.59f, size.height * 0.30f))

                    val p2 = Path().apply {
                        moveTo(size.width * 0.85f, size.height * 0.35f)
                        lineTo(size.width * 0.85f, size.height * 0.72f)
                        lineTo(size.width * 0.44f, size.height * 0.72f)
                    }
                    drawPath(p2, c2, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawCircle(c2, stroke * 0.55f, Offset(size.width * 0.41f, size.height * 0.72f))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(theme.name, style = MaterialTheme.typography.titleSmall, color = palette.primaryText)
                    if (theme.isColorblindFriendly) {
                        Text("Colorblind-safe", style = MaterialTheme.typography.labelSmall, color = palette.success)
                    }
                }
                when {
                    selected -> Icon(Icons.Rounded.Check, contentDescription = "Active", tint = palette.accent, modifier = Modifier.size(18.dp))
                    unlocked -> Text("Use", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    else -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = Color(0xFFD99B26), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = theme.price.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryText
                        )
                    }
                }
            }
        }
    }
}
