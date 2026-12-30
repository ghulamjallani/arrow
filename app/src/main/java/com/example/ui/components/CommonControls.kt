package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.monetization.AdsController
import com.example.monetization.RewardedAdPlacement
import com.example.ui.theme.LocalGamePalette
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ResourcePill(
    coins: Int,
    hints: Int,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalGamePalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(palette.surface)
            .border(1.dp, palette.boardGridDot, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = "Coins",
                tint = Color(0xFFD99B26),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryText
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(14.dp)
                .background(palette.boardGridDot)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = "Hints",
                tint = palette.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = hints.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = palette.primaryText
            )
        }
    }
}

@Composable
fun TactilePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    containerColor: Color = LocalGamePalette.current.accent,
    contentColor: Color = LocalGamePalette.current.onAccent,
    testTag: String = ""
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "btnScale"
    )

    Button(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = modifier
            .scale(scale)
            .height(56.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
    }
}

/**
 * Clean minimal non-gameplay AdMob banner slot placeholder configured for official test ad unit.
 * Hidden automatically when Remove Ads is purchased or during gameplay/tutorial.
 */
@Composable
fun TestBannerAdBar(
    modifier: Modifier = Modifier
) {
    val palette = LocalGamePalette.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("banner_ad_bar"),
        color = palette.surfaceVariant,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.primaryText.copy(alpha = 0.12f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "AD",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryText
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = "AdMob Test Banner · ${AdsController.TEST_BANNER_UNIT_ID.takeLast(10)}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryText
            )
        }
    }
}

@Composable
fun ConfettiBurstOverlay(
    trigger: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    if (!trigger || reducedMotion) return
    val palette = LocalGamePalette.current
    val particles = remember {
        val rng = Random(42)
        val colors = listOf(
            palette.accent,
            palette.success,
            Color(0xFFD99B26),
            palette.error,
            palette.primaryText
        )
        List(48) {
            ConfettiParticle(
                angle = rng.nextFloat() * 360f,
                speed = 0.25f + rng.nextFloat() * 0.65f,
                size = 8f + rng.nextFloat() * 10f,
                spin = (rng.nextFloat() - 0.5f) * 720f,
                color = colors[rng.nextInt(colors.size)]
            )
        }
    }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1500, easing = LinearEasing))
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        val origin = Offset(size.width / 2f, size.height * 0.34f)
        val alpha = (1f - ((p - 0.65f) / 0.35f).coerceIn(0f, 1f))
        particles.forEach { pt ->
            val rad = Math.toRadians(pt.angle.toDouble())
            val dist = pt.speed * p * minOf(size.width, size.height) * 0.72f
            val gravity = p * p * size.height * 0.36f
            val x = origin.x + (cos(rad) * dist).toFloat()
            val y = origin.y + (sin(rad) * dist).toFloat() + gravity
            rotate(degrees = pt.spin * p, pivot = Offset(x, y)) {
                drawRect(
                    color = pt.color.copy(alpha = alpha),
                    topLeft = Offset(x - pt.size / 2f, y - pt.size * 0.3f),
                    size = androidx.compose.ui.geometry.Size(pt.size, pt.size * 0.6f)
                )
            }
        }
    }
}

private data class ConfettiParticle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val spin: Float,
    val color: Color
)

@Composable
fun RewardedAdDialog(
    placement: RewardedAdPlacement,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalGamePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        title = {
            Text(
                text = "Optional Rewarded Ad",
                style = MaterialTheme.typography.titleLarge,
                color = palette.primaryText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Watch a short sponsored preview to earn ${placement.rewardSummary}.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.secondaryText
                )
                Text(
                    text = "Test Ad Unit: ${AdsController.TEST_REWARDED_UNIT_ID.takeLast(12)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText.copy(alpha = 0.75f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onClaim,
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                modifier = Modifier.testTag("claim_reward_ad_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Claim ${placement.rewardSummary}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("No Thanks", color = palette.secondaryText)
            }
        }
    )
}
