package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalGamePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class Projected(val offset: Offset, val depth: Float)

private data class FloatingPrism(
    val xFrac: Float,
    val yFrac: Float,
    val sizeFrac: Float,
    val depthLayer: Int, // 0 far, 1 mid, 2 near
    val speed: Float,
    val phase: Float,
    val dirAngle: Float,
    val useAccent: Boolean
)

private data class HeroArrow3D(
    val points: List<Pair<Float, Float>>, // grid coordinates centered around 0
    val dirX: Float,
    val dirY: Float,
    val height: Float,
    val accent: Boolean,
    val secondary: Boolean = false,
    val slidePhase: Float = -1f // >= 0 animates escaping outward
)

/**
 * Spatial 3D atmosphere for the Main Menu:
 * subtle perspective floor grid, soft studio spotlight, and floating depth-sorted 3D arrow prisms.
 */
@Composable
fun Animated3DArrowBackdrop(
    primaryColor: Color,
    accentColor: Color,
    surfaceColor: Color,
    isDark: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val prisms = remember {
        listOf(
            FloatingPrism(0.11f, 0.13f, 0.060f, 1, 1.0f, 0.08f, 0f, true),
            FloatingPrism(0.88f, 0.16f, 0.072f, 2, 0.78f, 0.34f, 90f, false),
            FloatingPrism(0.08f, 0.42f, 0.048f, 0, 0.65f, 0.62f, 270f, false),
            FloatingPrism(0.92f, 0.48f, 0.064f, 1, 0.90f, 0.19f, 180f, true),
            FloatingPrism(0.14f, 0.74f, 0.068f, 2, 0.72f, 0.76f, 0f, false),
            FloatingPrism(0.87f, 0.80f, 0.056f, 1, 0.84f, 0.47f, 270f, true),
            FloatingPrism(0.32f, 0.07f, 0.038f, 0, 0.58f, 0.25f, 180f, false),
            FloatingPrism(0.71f, 0.90f, 0.046f, 0, 0.62f, 0.88f, 90f, false)
        )
    }

    val transition = rememberInfiniteTransition(label = "menu3dBg")
    val tick by if (reducedMotion) {
        remember { mutableFloatStateOf(0.22f) }
    } else {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "menu3dTick"
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val minDim = minOf(w, h)

        // Soft studio glow behind the 3D hero board
        val glowCenter = Offset(w * 0.5f, h * 0.24f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (isDark) 0.20f else 0.13f),
                    accentColor.copy(alpha = 0f)
                ),
                center = glowCenter,
                radius = minDim * 0.72f
            ),
            center = glowCenter,
            radius = minDim * 0.72f
        )

        // Subtle vanishing-point 3D perspective floor grid
        val horizonY = h * 0.56f
        val vanishX = w * 0.5f
        val gridAlpha = if (isDark) 0.075f else 0.065f
        val gridColor = primaryColor.copy(alpha = gridAlpha)

        for (i in -6..6) {
            val bottomX = vanishX + i * (w * 0.145f)
            drawLine(
                color = gridColor,
                start = Offset(vanishX + i * (w * 0.018f), horizonY),
                end = Offset(bottomX, h * 1.04f),
                strokeWidth = 1.2f
            )
        }
        val hLines = 8
        val scrollOffset = if (reducedMotion) 0f else (tick * 2f) % 1f
        for (i in 0 until hLines) {
            val rawT = (i + scrollOffset) / hLines
            val perspT = rawT * rawT
            val y = horizonY + (h * 1.02f - horizonY) * perspT
            val alpha = (perspT * 1.2f).coerceIn(0f, 1f) * gridAlpha
            drawLine(
                color = primaryColor.copy(alpha = alpha),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.1f + perspT * 0.8f
            )
        }

        // Draw floating extruded 3D arrow prisms sorted far -> near
        val ordered = prisms.sortedBy { it.depthLayer }
        ordered.forEach { p ->
            val t = (tick * p.speed + p.phase) % 1f
            val bobY = sin(t * 2.0 * PI).toFloat() * (10f + p.depthLayer * 8f)
            val driftX = cos(t * 2.0 * PI).toFloat() * (5f + p.depthLayer * 4f)
            val cx = p.xFrac * w + driftX
            val cy = p.yFrac * h + bobY
            val tileR = minDim * p.sizeFrac
            val extrude = tileR * 0.44f
            val angleRad = (p.dirAngle + sin(t * 2.0 * PI).toFloat() * 14f) * (PI / 180.0)

            val layerAlpha = when (p.depthLayer) {
                0 -> if (isDark) 0.22f else 0.18f
                1 -> if (isDark) 0.34f else 0.28f
                else -> if (isDark) 0.48f else 0.40f
            }
            val baseTop = if (p.useAccent) {
                accentColor.copy(alpha = layerAlpha)
            } else {
                lerp(surfaceColor, primaryColor, if (isDark) 0.22f else 0.10f).copy(alpha = layerAlpha)
            }
            val baseLeft = shadeColor(baseTop, 0.72f)
            val baseRight = shadeColor(baseTop, 0.50f)

            drawFloatingIsometricTile(
                center = Offset(cx, cy),
                radius = tileR,
                extrudeHeight = extrude,
                topColor = baseTop,
                leftColor = baseLeft,
                rightColor = baseRight,
                chevronColor = if (p.useAccent) Color.White.copy(alpha = layerAlpha * 0.9f) else primaryColor.copy(alpha = layerAlpha * 0.85f),
                arrowAngleRad = angleRad.toFloat()
            )
        }
    }
}

private fun DrawScope.drawFloatingIsometricTile(
    center: Offset,
    radius: Float,
    extrudeHeight: Float,
    topColor: Color,
    leftColor: Color,
    rightColor: Color,
    chevronColor: Color,
    arrowAngleRad: Float
) {
    val isoY = 0.56f
    val topPt = Offset(center.x, center.y - radius * isoY)
    val rightPt = Offset(center.x + radius, center.y)
    val bottomPt = Offset(center.x, center.y + radius * isoY)
    val leftPt = Offset(center.x - radius, center.y)

    // Left extruded wall
    val leftWall = Path().apply {
        moveTo(leftPt.x, leftPt.y)
        lineTo(bottomPt.x, bottomPt.y)
        lineTo(bottomPt.x, bottomPt.y + extrudeHeight)
        lineTo(leftPt.x, leftPt.y + extrudeHeight)
        close()
    }
    drawPath(leftWall, leftColor)

    // Right extruded wall
    val rightWall = Path().apply {
        moveTo(rightPt.x, rightPt.y)
        lineTo(bottomPt.x, bottomPt.y)
        lineTo(bottomPt.x, bottomPt.y + extrudeHeight)
        lineTo(rightPt.x, rightPt.y + extrudeHeight)
        close()
    }
    drawPath(rightWall, rightColor)

    // Top diamond face
    val topFace = Path().apply {
        moveTo(topPt.x, topPt.y)
        lineTo(rightPt.x, rightPt.y)
        lineTo(bottomPt.x, bottomPt.y)
        lineTo(leftPt.x, leftPt.y)
        close()
    }
    drawPath(topFace, topColor)
    drawPath(topFace, Color.White.copy(alpha = 0.25f), style = Stroke(width = 1.4f))

    // Subtle directional chevron projected onto the isometric top face
    val dx = cos(arrowAngleRad)
    val dy = sin(arrowAngleRad)
    val px = -dy
    val py = dx
    val tip = Offset(center.x + dx * radius * 0.42f, center.y + dy * radius * 0.42f * isoY)
    val backL = Offset(
        center.x + (-dx * 0.20f + px * 0.30f) * radius,
        center.y + (-dy * 0.20f + py * 0.30f) * radius * isoY
    )
    val backR = Offset(
        center.x + (-dx * 0.20f - px * 0.30f) * radius,
        center.y + (-dy * 0.20f - py * 0.30f) * radius * isoY
    )
    val chevron = Path().apply {
        moveTo(backL.x, backL.y)
        lineTo(tip.x, tip.y)
        lineTo(backR.x, backR.y)
    }
    drawPath(
        path = chevron,
        color = chevronColor,
        style = Stroke(width = (radius * 0.14f).coerceAtLeast(2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Interactive 3D animated Arrow Escape hero diorama.
 * Rotates smoothly in 3D perspective, extrudes interlocking arrow paths with real side shading,
 * animates escaping arrows sliding off the slab, and responds to finger drag-to-tilt.
 */
@Composable
fun Animated3DHeroStage(
    primaryColor: Color,
    accentColor: Color,
    successColor: Color,
    surfaceColor: Color,
    isDark: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 212.dp
) {
    var userYaw by remember { mutableFloatStateOf(0f) }
    var userPitch by remember { mutableFloatStateOf(0f) }
    val smoothUserYaw by animateFloatAsState(
        targetValue = userYaw,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 220f),
        label = "heroUserYaw"
    )
    val smoothUserPitch by animateFloatAsState(
        targetValue = userPitch,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 220f),
        label = "heroUserPitch"
    )

    val transition = rememberInfiniteTransition(label = "hero3d")
    val animPhase by if (reducedMotion) {
        remember { mutableFloatStateOf(0.15f) }
    } else {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7_500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "hero3dPhase"
        )
    }

    // Smooth 3D diorama interlocking arrows on a 4x4 grid centered around (0,0)
    val arrows = remember {
        listOf(
            // Escape hero accent L-arrow sliding right
            HeroArrow3D(
                points = listOf(-1.5f to -0.6f, -1.5f to -1.5f, 0.9f to -1.5f),
                dirX = 1f, dirY = 0f, height = 0.38f, accent = true, slidePhase = 0.08f
            ),
            // Primary ink L-arrow sliding down
            HeroArrow3D(
                points = listOf(0.4f to -0.4f, 1.4f to -0.4f, 1.4f to 0.9f),
                dirX = 0f, dirY = 1f, height = 0.34f, accent = false, slidePhase = 0.42f
            ),
            // Emerald success straight arrow sliding left
            HeroArrow3D(
                points = listOf(0.6f to 1.45f, -0.95f to 1.45f),
                dirX = -1f, dirY = 0f, height = 0.32f, accent = false, secondary = true, slidePhase = 0.72f
            ),
            // Interlocking inner Z/L primary piece
            HeroArrow3D(
                points = listOf(-0.65f to 0.45f, 0.45f to 0.45f, 0.45f to -0.45f),
                dirX = 0f, dirY = -1f, height = 0.28f, accent = false
            ),
            // Lower-left anchored U-hook
            HeroArrow3D(
                points = listOf(-1.45f to 0.35f, -1.45f to 1.0f, -0.55f to 1.0f),
                dirX = 1f, dirY = 0f, height = 0.26f, accent = true
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .semantics { contentDescription = "Interactive 3D Arrow Escape maze showcase" }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        userYaw = 0f
                        userPitch = 0f
                    },
                    onDragCancel = {
                        userYaw = 0f
                        userPitch = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        userYaw = (userYaw + dragAmount.x * 0.008f).coerceIn(-0.48f, 0.48f)
                        userPitch = (userPitch + dragAmount.y * 0.006f).coerceIn(-0.22f, 0.24f)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val unit = minOf(w * 0.145f, h * 0.215f)
            val bob = if (reducedMotion) 0f else sin(animPhase * 2.0 * PI).toFloat() * unit * 0.17f
            val yaw = 0.56f + (if (reducedMotion) 0f else sin(animPhase * 2.0 * PI).toFloat() * 0.16f) + smoothUserYaw
            val pitch = 0.72f + (if (reducedMotion) 0f else cos(animPhase * 2.0 * PI).toFloat() * 0.045f) + smoothUserPitch
            val origin = Offset(w * 0.5f, h * 0.49f + bob)

            val cosY = cos(yaw)
            val sinY = sin(yaw)
            val cosP = cos(pitch)
            val sinP = sin(pitch)

            fun project(v: Vec3): Projected {
                val rx = v.x * cosY - v.y * sinY
                val ry = v.x * sinY + v.y * cosY
                // Mild perspective foreshortening factor
                val depth = ry * sinP + v.z * cosP
                val persp = 1f / (1f + depth * 0.065f)
                val sx = origin.x + rx * unit * persp
                val sy = origin.y + (ry * cosP - v.z * sinP) * unit * persp
                return Projected(Offset(sx, sy), depth)
            }

            // Ground ambient shadow that shrinks/fades as slab floats higher
            val shadowScale = 1f - (bob / (unit * 1.6f))
            val shadowCenter = Offset(w * 0.5f, h * 0.79f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = if (isDark) 0.45f else 0.18f),
                        Color.Transparent
                    ),
                    center = shadowCenter,
                    radius = unit * 3.1f * shadowScale
                ),
                topLeft = Offset(shadowCenter.x - unit * 3.1f * shadowScale, shadowCenter.y - unit * 1.05f * shadowScale),
                size = Size(unit * 6.2f * shadowScale, unit * 2.1f * shadowScale)
            )

            // Extruded 3D Board Slab
            val half = 2.25f
            val slabDepth = 0.56f
            val topCorners = listOf(
                Vec3(-half, -half, 0f),
                Vec3(half, -half, 0f),
                Vec3(half, half, 0f),
                Vec3(-half, half, 0f)
            )
            val botCorners = topCorners.map { it.copy(z = -slabDepth) }

            val slabTopColor = if (isDark) lerp(surfaceColor, Color.White, 0.08f) else Color.White
            val slabRimColor = if (isDark) Color.White.copy(alpha = 0.16f) else primaryColor.copy(alpha = 0.10f)
            val slabFaceLeft = if (isDark) shadeColor(surfaceColor, 0.80f) else lerp(surfaceColor, primaryColor, 0.12f)
            val slabFaceRight = if (isDark) shadeColor(surfaceColor, 0.60f) else lerp(surfaceColor, primaryColor, 0.22f)

            // Render visible vertical side walls sorted by midpoint depth
            val sideWalls = (0 until 4).map { i ->
                val j = (i + 1) % 4
                val pA = project(topCorners[i])
                val pB = project(topCorners[j])
                val pC = project(botCorners[j])
                val pD = project(botCorners[i])
                val avgDepth = (pA.depth + pB.depth) * 0.5f
                val wallColor = if (i == 1 || i == 2) slabFaceRight else slabFaceLeft
                Triple(avgDepth, listOf(pA.offset, pB.offset, pC.offset, pD.offset), wallColor)
            }.sortedByDescending { it.first }

            sideWalls.forEach { (_, pts, col) ->
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    lineTo(pts[1].x, pts[1].y)
                    lineTo(pts[2].x, pts[2].y)
                    lineTo(pts[3].x, pts[3].y)
                    close()
                }
                drawPath(path, col)
            }

            // Top face of the 3D slab
            val topPts = topCorners.map { project(it).offset }
            val topPath = Path().apply {
                moveTo(topPts[0].x, topPts[0].y)
                topPts.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            drawPath(
                topPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        slabTopColor,
                        lerp(slabTopColor, accentColor, if (isDark) 0.10f else 0.04f)
                    ),
                    start = topPts[0],
                    end = topPts[2]
                )
            )
            drawPath(topPath, slabRimColor, style = Stroke(width = 2.4f, join = StrokeJoin.Round))

            // Subtle sweeping specular sheen across the board top
            if (!reducedMotion) {
                val sheenPos = ((animPhase * 2f) % 1f) * 2.6f - 1.3f
                val sA = project(Vec3(sheenPos - 0.5f, -half, 0.01f)).offset
                val sB = project(Vec3(sheenPos + 0.5f, half, 0.01f)).offset
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = if (isDark) 0.09f else 0.35f), Color.Transparent),
                        start = sA,
                        end = sB
                    ),
                    start = sA,
                    end = sB,
                    strokeWidth = unit * 0.65f,
                    cap = StrokeCap.Round
                )
            }

            // Recessed 4x4 grid dots on slab top
            val dotColor = primaryColor.copy(alpha = if (isDark) 0.18f else 0.14f)
            for (gx in -1..1) {
                for (gy in -1..1) {
                    val gp = project(Vec3(gx.toFloat(), gy.toFloat(), 0.01f)).offset
                    drawCircle(color = dotColor, radius = unit * 0.065f, center = gp)
                }
            }

            // Depth-sort 3D arrows so nearer pieces cleanly occlude farther pieces
            val sortedArrows = arrows.map { arrow ->
                val centerX = arrow.points.map { it.first }.average().toFloat()
                val centerY = arrow.points.map { it.second }.average().toFloat()
                val d = project(Vec3(centerX, centerY, arrow.height)).depth
                arrow to d
            }.sortedByDescending { it.second }

            sortedArrows.forEach { (arrow, _) ->
                var slideDist = 0f
                var liftZ = 0f
                var alpha = 1f

                if (!reducedMotion && arrow.slidePhase >= 0f) {
                    val localT = (animPhase - arrow.slidePhase + 1f) % 1f
                    // Smooth cycle: rest -> anticipation lift -> slide out -> fade & reset pop-in
                    when {
                        localT < 0.07f -> {
                            val k = FastOutSlowInEasing.transform(localT / 0.07f)
                            liftZ = k * 0.22f
                            slideDist = -k * 0.10f
                        }
                        localT < 0.24f -> {
                            val k = FastOutSlowInEasing.transform((localT - 0.07f) / 0.17f)
                            liftZ = 0.22f + k * 0.35f
                            slideDist = -0.10f + k * 1.45f
                            alpha = (1f - ((k - 0.45f) / 0.55f).coerceIn(0f, 1f))
                        }
                        localT < 0.34f -> {
                            alpha = 0f
                        }
                        localT < 0.44f -> {
                            val k = FastOutSlowInEasing.transform((localT - 0.34f) / 0.10f)
                            alpha = k
                            liftZ = (1f - k) * 0.45f
                        }
                    }
                }

                if (alpha <= 0.02f) return@forEach

                val baseColor = when {
                    arrow.accent -> accentColor
                    arrow.secondary -> successColor
                    else -> if (isDark) lerp(primaryColor, Color.White, 0.08f) else primaryColor
                }
                val topCol = lerp(baseColor, Color.White, 0.16f).copy(alpha = alpha)
                val sideCol = shadeColor(baseColor, 0.62f).copy(alpha = alpha)
                val shadowCol = Color.Black.copy(alpha = (if (isDark) 0.32f else 0.16f) * alpha)

                val ox = arrow.dirX * slideDist
                val oy = arrow.dirY * slideDist
                val zTop = arrow.height + liftZ
                val zBase = liftZ
                val strokePx = unit * 0.44f

                // Projected contact shadow on board surface
                if (slideDist < 0.9f) {
                    val shPath = Path().apply {
                        arrow.points.forEachIndexed { idx, (px, py) ->
                            val pt = project(Vec3(px + ox + 0.08f, py + oy + 0.10f, 0.02f)).offset
                            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(
                        shPath,
                        shadowCol,
                        style = Stroke(width = strokePx * 1.02f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Multi-layer volumetric 3D extrusion from base to top
                val layers = 6
                for (l in 0 until layers) {
                    val frac = l.toFloat() / (layers - 1)
                    val z = zBase + (zTop - zBase) * frac
                    val isTop = l == layers - 1
                    val layerColor = if (isTop) topCol else lerp(sideCol, baseColor.copy(alpha = alpha), frac * 0.45f)
                    val bodyPath = Path().apply {
                        arrow.points.forEachIndexed { idx, (px, py) ->
                            val pt = project(Vec3(px + ox, py + oy, z)).offset
                            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                    }
                    drawPath(
                        bodyPath,
                        layerColor,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Extruded 3D Arrowhead
                    val (hx, hy) = arrow.points.last()
                    val perpX = -arrow.dirY
                    val perpY = arrow.dirX
                    val tip = project(Vec3(hx + ox + arrow.dirX * 0.48f, hy + oy + arrow.dirY * 0.48f, z)).offset
                    val wingL = project(Vec3(hx + ox - arrow.dirX * 0.10f + perpX * 0.36f, hy + oy - arrow.dirY * 0.10f + perpY * 0.36f, z)).offset
                    val wingR = project(Vec3(hx + ox - arrow.dirX * 0.10f - perpX * 0.36f, hy + oy - arrow.dirY * 0.10f - perpY * 0.36f, z)).offset
                    val headPath = Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(wingL.x, wingL.y)
                        lineTo(wingR.x, wingR.y)
                        close()
                    }
                    drawPath(headPath, layerColor)

                    if (isTop) {
                        // Crisp top bevel highlight line down the spine of the arrow
                        drawPath(
                            bodyPath,
                            Color.White.copy(alpha = (if (arrow.accent || arrow.secondary) 0.36f else 0.22f) * alpha),
                            style = Stroke(width = strokePx * 0.22f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }

            // Orbiting tiny 3D accent cubes around the slab for spatial parallax
            val satellites = listOf(
                Triple(3.05f, -1.6f, 0.7f),
                Triple(-3.1f, 0.9f, 0.35f),
                Triple(2.55f, 2.2f, 0.95f)
            )
            satellites.forEachIndexed { idx, (sx, sy, sz) ->
                val orbitBob = if (reducedMotion) 0f else sin((animPhase * 2.0 + idx * 0.65) * PI).toFloat() * 0.26f
                val sp = project(Vec3(sx, sy, sz + orbitBob)).offset
                val r = unit * (0.20f + (idx % 2) * 0.06f)
                val satColor = if (idx == 0) accentColor else if (idx == 1) successColor else primaryColor.copy(alpha = 0.7f)
                drawFloatingIsometricTile(
                    center = sp,
                    radius = r,
                    extrudeHeight = r * 0.78f,
                    topColor = lerp(satColor, Color.White, 0.18f),
                    leftColor = shadeColor(satColor, 0.78f),
                    rightColor = shadeColor(satColor, 0.52f),
                    chevronColor = Color.White.copy(alpha = 0.8f),
                    arrowAngleRad = (idx * 90f * PI / 180f).toFloat()
                )
            }
        }
    }
}

/**
 * Tactile 3D extruded primary button with physical bottom thickness that presses down smoothly
 * and a restrained angled shimmer across the top face.
 */
@Composable
fun Tactile3DPlayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    containerColor: Color = LocalGamePalette.current.accent,
    contentColor: Color = LocalGamePalette.current.onAccent,
    reducedMotion: Boolean = false,
    testTag: String = "play_button"
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val lipHeight by animateDpAsState(
        targetValue = if (pressed) 1.dp else 6.dp,
        animationSpec = spring(stiffness = 900f),
        label = "playLip"
    )
    val pressOffset by animateDpAsState(
        targetValue = if (pressed) 5.dp else 0.dp,
        animationSpec = spring(stiffness = 900f),
        label = "playOffset"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "btnShimmer")
    val shimmer by if (reducedMotion) {
        remember { mutableFloatStateOf(-0.4f) }
    } else {
        shimmerTransition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3_400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmerX"
        )
    }

    val lipColor = shadeColor(containerColor, 0.64f)
    val topHighlight = lerp(containerColor, Color.White, 0.14f)
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .height(64.dp)
            .semantics {
                contentDescription = text
            }
            .testTag(testTag)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        // 3D base extrusion lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .align(Alignment.BottomCenter)
                .clip(shape)
                .background(lipColor)
        )

        // Elevated top interactive face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .offset { IntOffset(0, pressOffset.roundToPx()) }
                .clip(shape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(topHighlight, containerColor)
                    )
                )
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = 0.28f),
                    shape = shape
                )
                .drawWithContent {
                    drawContent()
                    if (!reducedMotion && lipHeight > 2.dp) {
                        val bandW = size.width * 0.26f
                        val cx = size.width * shimmer
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.20f),
                                    Color.Transparent
                                ),
                                start = Offset(cx - bandW, 0f),
                                end = Offset(cx + bandW, size.height)
                            )
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = contentColor,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

/**
 * Physical 3D layered card container with a subtle bottom bevel edge and spring press-down feel.
 */
@Composable
fun DepthCard3D(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    surfaceColor: Color = LocalGamePalette.current.surface,
    lipColor: Color = shadeColor(LocalGamePalette.current.surface, 0.86f),
    borderColor: Color = LocalGamePalette.current.boardGridDot,
    depth: Dp = 4.dp,
    cornerRadius: Dp = 16.dp,
    testTag: String = "",
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val offsetY by animateDpAsState(
        targetValue = if (pressed) depth else 0.dp,
        animationSpec = spring(stiffness = 900f),
        label = "card3dOffset"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.99f else 1f,
        animationSpec = spring(stiffness = 900f),
        label = "card3dScale"
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(bottom = depth)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        // Bottom 3D thickness edge
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = depth)
                .clip(shape)
                .background(lipColor)
        )

        // Elevated top face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, offsetY.roundToPx()) }
                .clip(shape)
                .background(surfaceColor)
                .border(1.dp, borderColor, shape),
            content = content
        )
    }
}

fun shadeColor(color: Color, factor: Float): Color = Color(
    red = (color.red * factor).coerceIn(0f, 1f),
    green = (color.green * factor).coerceIn(0f, 1f),
    blue = (color.blue * factor).coerceIn(0f, 1f),
    alpha = color.alpha
)
