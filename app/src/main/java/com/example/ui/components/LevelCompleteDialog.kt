package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.GameMode
import com.example.ui.theme.LocalGamePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val StarGold = Color(0xFFF0B429)
private val StarGoldDeep = Color(0xFFD99016)

/**
 * Animated 3D Level Complete dialog featuring:
 * - Rotating radiant sunburst backdrop + confetti burst
 * - Bouncy 3D perspective card flip-in with extruded bottom bevel & specular sweep
 * - Popping victory crest badge with expanding celebration ring
 * - Staggered bouncing star crown with individual sparkle burst rings
 * - Smoothly counting coin/time/move stats & tactile 3D Next Level CTA
 */
@Composable
fun AnimatedLevelCompleteOverlay(
    visible: Boolean,
    levelNumber: Int,
    starsEarned: Int,
    coinsEarned: Int,
    movesCount: Int,
    elapsedSeconds: Int,
    livesRemaining: Int,
    maxLives: Int,
    mode: GameMode,
    achievementTitle: String?,
    bonusClaimed: Boolean,
    adsRemoved: Boolean,
    reducedMotion: Boolean,
    onNextLevel: () -> Unit,
    onRestart: () -> Unit,
    onClaimBonusCoins: () -> Unit,
    formatTime: (Int) -> String
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(180))
    ) {
        val palette = LocalGamePalette.current
        val isDark = (palette.background.red + palette.background.green + palette.background.blue) / 3f < 0.42f
        val cardLip = remember(palette.surface, isDark) {
            if (isDark) shadeColor(palette.surface, 0.55f) else lerp(palette.surface, palette.primaryText, 0.14f)
        }

        // Choreographed animation states
        val cardProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
        val badgeProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
        val badgeRing = remember { Animatable(if (reducedMotion) 1f else 0f) }
        val starScales = remember { List(3) { Animatable(if (reducedMotion) 1f else 0f) } }
        val starBursts = remember { List(3) { Animatable(if (reducedMotion) 1f else 0f) } }
        val statsProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
        val countProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
        val buttonsProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
        val cardSheen = remember { Animatable(if (reducedMotion) 1.6f else -0.5f) }

        LaunchedEffect(visible, levelNumber, starsEarned, reducedMotion) {
            if (!visible) return@LaunchedEffect
            if (reducedMotion) {
                cardProgress.snapTo(1f)
                badgeProgress.snapTo(1f)
                badgeRing.snapTo(1f)
                starScales.forEach { it.snapTo(1f) }
                starBursts.forEach { it.snapTo(1f) }
                statsProgress.snapTo(1f)
                countProgress.snapTo(1f)
                buttonsProgress.snapTo(1f)
                cardSheen.snapTo(1.6f)
                return@LaunchedEffect
            }

            // Reset for clean replay on every completion
            cardProgress.snapTo(0f)
            badgeProgress.snapTo(0f)
            badgeRing.snapTo(0f)
            starScales.forEach { it.snapTo(0f) }
            starBursts.forEach { it.snapTo(0f) }
            statsProgress.snapTo(0f)
            countProgress.snapTo(0f)
            buttonsProgress.snapTo(0f)
            cardSheen.snapTo(-0.5f)

            // 1. Bouncy 3D card entrance
            launch {
                cardProgress.animateTo(
                    1f,
                    spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            // 2. Victory badge pop + expanding ring
            launch {
                delay(120)
                badgeProgress.animateTo(1f, spring(dampingRatio = 0.50f, stiffness = 360f))
            }
            launch {
                delay(150)
                badgeRing.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
            }
            // 3. Staggered popping stars with sparkle bursts
            for (i in 0 until 3) {
                launch {
                    delay(190L + i * 145L)
                    if (i < starsEarned) {
                        launch {
                            starScales[i].animateTo(
                                1f,
                                spring(dampingRatio = 0.45f, stiffness = 380f)
                            )
                        }
                        starBursts[i].animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                    } else {
                        starScales[i].animateTo(1f, tween(260, easing = FastOutSlowInEasing))
                    }
                }
            }
            // 4. Stats row slide-in & count-up
            launch {
                delay(320)
                statsProgress.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 320f))
            }
            launch {
                delay(380)
                countProgress.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
            }
            // 5. Action buttons entrance
            launch {
                delay(420)
                buttonsProgress.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = 300f))
            }
            // 6. Specular sheen sweep across the card
            launch {
                delay(520)
                cardSheen.animateTo(1.6f, tween(850, easing = FastOutSlowInEasing))
            }
        }

        // Gentle continuous ambient motion after entrance
        val ambientTransition = rememberInfiniteTransition(label = "completeAmbient")
        val raysRotation by if (reducedMotion) {
            remember { mutableFloatStateOf(0f) }
        } else {
            ambientTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 24_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "sunburstRot"
            )
        }
        val floatPhase by if (reducedMotion) {
            remember { mutableFloatStateOf(0f) }
        } else {
            ambientTransition.animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * PI).toFloat(),
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2_800, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "badgeFloat"
            )
        }

        val cp = cardProgress.value
        val cardShape = RoundedCornerShape(26.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f)),
            contentAlignment = Alignment.Center
        ) {
            // Rotating subtle sunburst glow behind the dialog
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.5f, size.height * 0.44f)
                val maxR = minOf(size.width, size.height) * 0.62f

                // Soft radiant halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            StarGold.copy(alpha = (if (isDark) 0.22f else 0.18f) * cp),
                            palette.accent.copy(alpha = 0.08f * cp),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxR
                    ),
                    center = center,
                    radius = maxR
                )

                if (!reducedMotion && cp > 0.05f) {
                    val rayCount = 12
                    rotate(degrees = raysRotation, pivot = center) {
                        for (i in 0 until rayCount) {
                            val startAngle = i * (360f / rayCount)
                            val a1 = Math.toRadians((startAngle - 7f).toDouble())
                            val a2 = Math.toRadians((startAngle + 7f).toDouble())
                            val rayPath = Path().apply {
                                moveTo(center.x, center.y)
                                lineTo(center.x + (cos(a1) * maxR).toFloat(), center.y + (sin(a1) * maxR).toFloat())
                                lineTo(center.x + (cos(a2) * maxR).toFloat(), center.y + (sin(a2) * maxR).toFloat())
                                close()
                            }
                            drawPath(
                                path = rayPath,
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = (if (isDark) 0.09f else 0.16f) * cp),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = maxR
                                )
                            )
                        }
                    }
                }
            }

            // Confetti shower behind card
            ConfettiBurstOverlay(
                trigger = visible,
                reducedMotion = reducedMotion
            )

            // Main animated 3D dialog wrapper (allows crest badge to protrude above card)
            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 368.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val safeScale = 0.78f + 0.22f * cp
                        scaleX = safeScale
                        scaleY = safeScale
                        alpha = cp.coerceIn(0f, 1f)
                        translationY = (1f - cp) * 70f
                        rotationX = (1f - cp) * 24f
                        cameraDistance = 14f * density
                    }
                    .testTag("level_complete_dialog"),
                contentAlignment = Alignment.TopCenter
            ) {
                // Physical 3D card body pushed down slightly to leave space for floating crest
                Box(
                    modifier = Modifier
                        .padding(top = 34.dp)
                        .fillMaxWidth()
                ) {
                    // Extruded 3D bottom lip
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(y = 7.dp)
                            .clip(cardShape)
                            .background(cardLip)
                    )

                    // Elevated card surface
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(palette.surface)
                            .border(
                                width = 1.2.dp,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (isDark) 0.22f else 0.85f),
                                        palette.boardGridDot
                                    )
                                ),
                                shape = cardShape
                            )
                            .drawWithContent {
                                drawContent()
                                val s = cardSheen.value
                                if (!reducedMotion && s in -0.4f..1.5f) {
                                    val band = size.width * 0.28f
                                    val cx = size.width * s
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.White.copy(alpha = if (isDark) 0.10f else 0.28f),
                                                Color.Transparent
                                            ),
                                            start = Offset(cx - band, 0f),
                                            end = Offset(cx + band, size.height)
                                        )
                                    )
                                }
                            }
                            .padding(start = 22.dp, end = 22.dp, top = 46.dp, bottom = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Subtle level pill
                        Text(
                            text = if (mode == GameMode.DAILY) "DAILY CHALLENGE" else "STAGE $levelNumber",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.accent.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.level_complete),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.primaryText,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(14.dp))

                        // Arched Crown of 3 Animated Bouncing Stars with Burst Rings
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.height(64.dp)
                        ) {
                            AnimatedVictoryStar(
                                earned = starsEarned >= 1,
                                scaleProgress = starScales[0].value,
                                burstProgress = starBursts[0].value,
                                idleBob = if (reducedMotion || starsEarned < 1) 0f else sin(floatPhase).toFloat() * 3f,
                                size = 44.dp,
                                emptyColor = palette.boardGridDot
                            )
                            AnimatedVictoryStar(
                                earned = starsEarned >= 2,
                                scaleProgress = starScales[1].value,
                                burstProgress = starBursts[1].value,
                                idleBob = if (reducedMotion || starsEarned < 2) 0f else sin(floatPhase + 0.9f).toFloat() * 3.5f,
                                size = 54.dp,
                                emptyColor = palette.boardGridDot,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            AnimatedVictoryStar(
                                earned = starsEarned >= 3,
                                scaleProgress = starScales[2].value,
                                burstProgress = starBursts[2].value,
                                idleBob = if (reducedMotion || starsEarned < 3) 0f else sin(floatPhase + 1.8f).toFloat() * 3f,
                                size = 44.dp,
                                emptyColor = palette.boardGridDot
                            )
                        }

                        // Achievement unlock pill
                        if (achievementTitle != null) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .graphicsLayer {
                                        alpha = statsProgress.value.coerceIn(0f, 1f)
                                        translationY = (1f - statsProgress.value) * 14f
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.success.copy(alpha = 0.14f))
                                    .border(1.dp, palette.success.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = palette.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = achievementTitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.success
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        // Animated Counting Stats Row
                        val countK = countProgress.value.coerceIn(0f, 1f)
                        val shownCoins = (coinsEarned * countK).roundToInt()
                        val shownMoves = (movesCount * countK).roundToInt()
                        val shownSeconds = (elapsedSeconds * countK).roundToInt()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = statsProgress.value.coerceIn(0f, 1f)
                                    translationY = (1f - statsProgress.value) * 18f
                                },
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VictoryStatChip(
                                icon = Icons.Rounded.MonetizationOn,
                                iconTint = StarGoldDeep,
                                label = "Coins",
                                value = "+$shownCoins",
                                modifier = Modifier.weight(1f)
                            )
                            VictoryStatChip(
                                icon = Icons.Rounded.TouchApp,
                                iconTint = palette.accent,
                                label = "Moves",
                                value = shownMoves.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            VictoryStatChip(
                                icon = Icons.Rounded.Timer,
                                iconTint = palette.primaryText,
                                label = "Time",
                                value = formatTime(shownSeconds),
                                modifier = Modifier.weight(1f)
                            )
                            if (mode != GameMode.ZEN) {
                                VictoryStatChip(
                                    icon = Icons.Rounded.Favorite,
                                    iconTint = palette.error,
                                    label = "Lives",
                                    value = "$livesRemaining/$maxLives",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(Modifier.height(22.dp))

                        // Buttons container with staggered pop-in
                        val bp = buttonsProgress.value
                        val nextLabel = if (mode == GameMode.DAILY) "Continue Classic" else stringResource(R.string.next_level)
                        val pulseScale = if (reducedMotion) 1f else 1f + sin(floatPhase * 1.4f).toFloat() * 0.015f

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = bp.coerceIn(0f, 1f)
                                    translationY = (1f - bp) * 20f
                                }
                        ) {
                            Tactile3DPlayButton(
                                text = nextLabel,
                                onClick = onNextLevel,
                                reducedMotion = reducedMotion,
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = palette.onAccent,
                                        modifier = Modifier.size(26.dp)
                                    )
                                },
                                testTag = "next_level_button",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = pulseScale
                                        scaleY = pulseScale
                                    }
                            )

                            Spacer(Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onRestart,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = palette.primaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.replay), color = palette.primaryText)
                                }
                                if (!bonusClaimed && !adsRemoved) {
                                    OutlinedButton(
                                        onClick = onClaimBonusCoins,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MonetizationOn,
                                            contentDescription = null,
                                            tint = StarGoldDeep,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("+40 Ad", color = palette.primaryText, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating 3D Victory Crest Badge at top edge with expanding celebration ring
                val bp = badgeProgress.value
                val ringP = badgeRing.value
                val badgeBob = if (reducedMotion) 0f else sin(floatPhase).toFloat() * 3.5f
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer {
                            translationY = badgeBob
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (!reducedMotion && ringP in 0.01f..0.99f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val maxRadius = size.minDimension * 0.92f
                            drawCircle(
                                color = palette.success.copy(alpha = (1f - ringP) * 0.65f),
                                radius = size.minDimension * 0.42f + (maxRadius - size.minDimension * 0.42f) * ringP,
                                style = Stroke(width = 4.dp.toPx() * (1f - ringP * 0.6f))
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .graphicsLayer {
                                val s = bp.coerceAtLeast(0f)
                                scaleX = s
                                scaleY = s
                                rotationZ = (1f - bp) * -28f
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // 3D base lip under the circular crest
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .offset(y = 4.dp)
                                .clip(CircleShape)
                                .background(shadeColor(palette.success, 0.68f))
                        )
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            lerp(palette.success, Color.White, 0.22f),
                                            palette.success
                                        )
                                    )
                                )
                                .border(3.dp, palette.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Completed",
                                tint = Color.White,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedVictoryStar(
    earned: Boolean,
    scaleProgress: Float,
    burstProgress: Float,
    idleBob: Float,
    size: Dp,
    emptyColor: Color,
    modifier: Modifier = Modifier
) {
    val popScale = scaleProgress.coerceAtLeast(0f)
    Box(
        modifier = modifier
            .size(size + 14.dp)
            .graphicsLayer {
                translationY = idleBob
            },
        contentAlignment = Alignment.Center
    ) {
        // Sparkle burst ring & particles for earned stars
        if (earned && burstProgress in 0.01f..0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val maxR = this.size.minDimension * 0.56f
                val fade = (1f - burstProgress).coerceIn(0f, 1f)

                drawCircle(
                    color = StarGold.copy(alpha = fade * 0.6f),
                    radius = this.size.minDimension * 0.22f + maxR * 0.55f * burstProgress,
                    style = Stroke(width = 3.dp.toPx() * fade)
                )

                val rays = 6
                for (i in 0 until rays) {
                    val angle = Math.toRadians((i * 60.0) + 15.0)
                    val inner = this.size.minDimension * 0.24f + maxR * 0.35f * burstProgress
                    val outer = inner + maxR * 0.20f * fade
                    drawLine(
                        color = StarGold.copy(alpha = fade),
                        start = Offset(center.x + (cos(angle) * inner).toFloat(), center.y + (sin(angle) * inner).toFloat()),
                        end = Offset(center.x + (cos(angle) * outer).toFloat(), center.y + (sin(angle) * outer).toFloat()),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Subtle shadow star behind earned star for crisp 3D thickness
        if (earned) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = StarGoldDeep.copy(alpha = popScale.coerceIn(0f, 1f) * 0.85f),
                modifier = Modifier
                    .offset(y = 3.dp)
                    .size(size)
                    .graphicsLayer {
                        scaleX = popScale
                        scaleY = popScale
                        rotationZ = (1f - scaleProgress) * -36f
                    }
            )
        }

        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = if (earned) "Star earned" else "Star empty",
            tint = if (earned) StarGold else emptyColor,
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = popScale
                    scaleY = popScale
                    rotationZ = if (earned) (1f - scaleProgress) * -36f else 0f
                }
        )
    }
}

@Composable
private fun VictoryStatChip(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalGamePalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceVariant.copy(alpha = 0.72f))
            .border(1.dp, palette.boardGridDot, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = palette.primaryText,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.secondaryText,
            maxLines = 1
        )
    }
}
