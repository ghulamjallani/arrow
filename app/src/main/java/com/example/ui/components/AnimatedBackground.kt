package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke

private data class DriftArrow(
    val xFrac: Float,
    val yFrac: Float,
    val lengthFrac: Float,
    val horizontal: Boolean,
    val positive: Boolean,
    val speed: Float,
    val phase: Float
)

/**
 * Ultra-subtle minimalist drifting arrow paths for Splash and Main Menu background atmosphere.
 */
@Composable
fun AnimatedArrowBackdrop(
    lineColor: Color,
    accentColor: Color,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            DriftArrow(0.10f, 0.14f, 0.18f, true, true, 1.0f, 0.0f),
            DriftArrow(0.88f, 0.18f, 0.16f, false, true, 0.8f, 0.35f),
            DriftArrow(0.16f, 0.44f, 0.14f, false, false, 0.7f, 0.62f),
            DriftArrow(0.82f, 0.56f, 0.20f, true, false, 0.9f, 0.18f),
            DriftArrow(0.08f, 0.78f, 0.16f, true, true, 0.6f, 0.81f),
            DriftArrow(0.86f, 0.85f, 0.15f, false, false, 0.85f, 0.48f),
            DriftArrow(0.45f, 0.08f, 0.12f, true, false, 0.65f, 0.25f),
            DriftArrow(0.54f, 0.92f, 0.14f, true, true, 0.75f, 0.70f)
        )
    }

    val transition = rememberInfiniteTransition(label = "bgDrift")
    val tick by if (reducedMotion) {
        remember { mutableFloatStateOf(0.2f) }
    } else {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "driftTick"
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val strokeW = (minOf(w, h) * 0.008f).coerceIn(2.5f, 6f)
        val headS = strokeW * 3.2f

        items.forEachIndexed { idx, a ->
            val progress = ((tick * a.speed + a.phase) % 1f)
            val drift = (progress - 0.5f) * minOf(w, h) * 0.16f
            val alpha = kotlin.math.sin(progress * kotlin.math.PI).toFloat().coerceIn(0f, 1f) * 0.11f
            val c = if (idx % 3 == 0) accentColor.copy(alpha = alpha * 1.4f) else lineColor.copy(alpha = alpha)

            val len = minOf(w, h) * a.lengthFrac
            val sx = a.xFrac * w + if (a.horizontal) (if (a.positive) drift else -drift) else 0f
            val sy = a.yFrac * h + if (!a.horizontal) (if (a.positive) drift else -drift) else 0f
            val ex = if (a.horizontal) sx + (if (a.positive) len else -len) else sx
            val ey = if (!a.horizontal) sy + (if (a.positive) len else -len) else sy

            val bend = len * 0.35f
            val mid = if (a.horizontal) Offset(sx + (ex - sx) * 0.45f, sy - bend) else Offset(sx + bend, sy + (ey - sy) * 0.45f)

            val path = Path().apply {
                moveTo(sx, sy)
                if (idx % 2 == 0) {
                    lineTo(mid.x, sy)
                    lineTo(mid.x, ey)
                    lineTo(ex, ey)
                } else {
                    lineTo(ex, ey)
                }
            }
            drawPath(
                path = path,
                color = c,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val dirX = if (a.horizontal) (if (a.positive) 1f else -1f) else 0f
            val dirY = if (!a.horizontal) (if (a.positive) 1f else -1f) else 0f
            val perpX = -dirY
            val perpY = dirX

            val headPath = Path().apply {
                moveTo(ex + dirX * headS * 0.3f, ey + dirY * headS * 0.3f)
                lineTo(ex - dirX * headS * 0.7f + perpX * headS * 0.55f, ey - dirY * headS * 0.7f + perpY * headS * 0.55f)
                lineTo(ex - dirX * headS * 0.7f - perpX * headS * 0.55f, ey - dirY * headS * 0.7f - perpY * headS * 0.55f)
                close()
            }
            drawPath(path = headPath, color = c)
        }
    }
}
