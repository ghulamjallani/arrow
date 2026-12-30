package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Original programmatic vector emblem for Arrow Escape: Mind Maze.
 * Two interlocking L-shaped directional arrows forming a refined geometric knot.
 */
@Composable
fun BrandLogoMark(
    primaryColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Arrow Escape logo" }
    ) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.14f
        val head = w * 0.22f

        // Upper-left to top-right L-arrow in primary ink
        val pathA = Path().apply {
            moveTo(w * 0.22f, h * 0.62f)
            lineTo(w * 0.22f, h * 0.30f)
            quadraticTo(w * 0.22f, h * 0.20f, w * 0.32f, h * 0.20f)
            lineTo(w * 0.68f, h * 0.20f)
        }
        drawPath(
            path = pathA,
            color = primaryColor,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val headA = Path().apply {
            moveTo(w * 0.84f, h * 0.20f)
            lineTo(w * 0.84f - head, h * 0.20f - head * 0.65f)
            lineTo(w * 0.84f - head, h * 0.20f + head * 0.65f)
            close()
        }
        drawPath(path = headA, color = primaryColor)

        // Lower-right to bottom-left L-arrow in cobalt accent
        val pathB = Path().apply {
            moveTo(w * 0.78f, h * 0.38f)
            lineTo(w * 0.78f, h * 0.70f)
            quadraticTo(w * 0.78f, h * 0.80f, w * 0.68f, h * 0.80f)
            lineTo(w * 0.32f, h * 0.80f)
        }
        drawPath(
            path = pathB,
            color = accentColor,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val headB = Path().apply {
            moveTo(w * 0.16f, h * 0.80f)
            lineTo(w * 0.16f + head, h * 0.80f - head * 0.65f)
            lineTo(w * 0.16f + head, h * 0.80f + head * 0.65f)
            close()
        }
        drawPath(path = headB, color = accentColor)

        // Subtle center anchor dot
        drawCircle(
            color = primaryColor.copy(alpha = 0.28f),
            radius = stroke * 0.42f,
            center = Offset(w * 0.50f, h * 0.50f)
        )
    }
}
