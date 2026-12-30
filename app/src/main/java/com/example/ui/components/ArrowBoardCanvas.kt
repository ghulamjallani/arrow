package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.ArrowPath
import com.example.core.Direction
import com.example.core.GameThemePalette
import com.example.core.GridPoint
import com.example.core.PuzzleLevel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

data class ActiveEscapeAnim(
    val arrow: ArrowPath,
    val progress: Float // 0f -> 1f
)

data class ActiveBlockedAnim(
    val arrow: ArrowPath,
    val blockerCell: GridPoint?,
    val freeSteps: Int,
    val progress: Float // 0f -> 1f (out and back)
)

/**
 * High-performance vector-based puzzle board rendering engine.
 * - True curved-path slithering escape animation (head glides out along exit ray while tail follows every corner)
 * - Blocked bounce-back animation clamped before collision
 * - Cached rounded polyline geometry
 * - Pinch-to-zoom, drag-to-pan, double-tap to reset
 * - Accurate hit testing across the full arrow path
 * - Always renders LTR regardless of app locale so puzzle mechanics stay consistent
 */
@Composable
fun ArrowBoardCanvas(
    level: PuzzleLevel,
    removedIds: Set<Int>,
    hintArrowId: Int?,
    escapingArrows: Map<Int, ActiveEscapeAnim>,
    blockedArrow: ActiveBlockedAnim?,
    palette: GameThemePalette,
    thicknessScale: Float,
    reducedMotion: Boolean,
    visualFeedbackFlash: Boolean,
    onArrowTap: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Always preserve LTR coordinate layout for the puzzle board itself
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val scope = rememberCoroutineScope()
        var zoom by remember(level.levelNumber, level.seed) { mutableFloatStateOf(1f) }
        var panOffset by remember(level.levelNumber, level.seed) { mutableStateOf(Offset.Zero) }
        var lastTapTime by remember { mutableLongStateOf(0L) }
        var lastBoardMetrics by remember { mutableStateOf(BoardMetrics.Empty) }
        val flashAlpha = remember { Animatable(0f) }

        LaunchedEffect(blockedArrow?.arrow?.id, visualFeedbackFlash) {
            if (blockedArrow != null && visualFeedbackFlash) {
                flashAlpha.snapTo(0.22f)
                flashAlpha.animateTo(0f, tween(320))
            }
        }

        // Subtle breathing hint animation
        val infiniteTransition = rememberInfiniteTransition(label = "hintPulse")
        val hintPulse by if (reducedMotion) {
            remember { mutableFloatStateOf(0.8f) }
        } else {
            infiniteTransition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(750, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "hintAlpha"
            )
        }

        Box(
            modifier = modifier
                .clip(RoundedCornerShape(18.dp))
                .background(palette.boardBackground)
                .testTag("puzzle_board_canvas")
                .semantics {
                    contentDescription = "Puzzle board level ${level.levelNumber}, ${level.arrows.size - removedIds.size} arrows remaining"
                }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    // Pinch zoom & drag pan gesture handler
                    .pointerInput(level.levelNumber, level.seed) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var isMultiTouch = false
                            do {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    isMultiTouch = true
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val newZoom = (zoom * zoomChange).coerceIn(1f, 3.2f)
                                    zoom = newZoom
                                    if (newZoom > 1.01f) {
                                        val maxPanX = size.width * (newZoom - 1f) * 0.55f
                                        val maxPanY = size.height * (newZoom - 1f) * 0.55f
                                        panOffset = Offset(
                                            (panOffset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                            (panOffset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                        )
                                    } else {
                                        panOffset = Offset.Zero
                                    }
                                    event.changes.forEach {
                                        if (it.positionChanged()) it.consume()
                                    }
                                } else if (!isMultiTouch && zoom > 1.05f && pressedCount == 1) {
                                    val panChange = event.calculatePan()
                                    if (panChange.getDistance() > 2.5f) {
                                        val maxPanX = size.width * (zoom - 1f) * 0.55f
                                        val maxPanY = size.height * (zoom - 1f) * 0.55f
                                        panOffset = Offset(
                                            (panOffset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                            (panOffset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                        )
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    }
                    // Single tap (arrow hit test) & double tap (zoom reset)
                    .pointerInput(level.levelNumber, level.seed, removedIds, escapingArrows.keys) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (zoom > 1.02f || panOffset != Offset.Zero) {
                                    scope.launch {
                                        zoom = 1f
                                        panOffset = Offset.Zero
                                    }
                                }
                            },
                            onTap = { tapOffset ->
                                val now = System.currentTimeMillis()
                                if (now - lastTapTime < 90L) return@detectTapGestures
                                lastTapTime = now

                                val metrics = lastBoardMetrics
                                if (metrics.cellSize <= 0f) return@detectTapGestures

                                val boardPoint = Offset(
                                    x = (tapOffset.x - size.width / 2f - panOffset.x) / zoom + size.width / 2f,
                                    y = (tapOffset.y - size.height / 2f - panOffset.y) / zoom + size.height / 2f
                                )

                                val hitArrow = findNearestArrow(
                                    point = boardPoint,
                                    arrows = level.arrows,
                                    removedIds = removedIds,
                                    escapingIds = escapingArrows.keys,
                                    metrics = metrics
                                )
                                if (hitArrow != null) {
                                    onArrowTap(hitArrow.id)
                                }
                            }
                        )
                    }
            ) {
                val pad = min(size.width, size.height) * 0.075f
                val availW = (size.width - pad * 2f).coerceAtLeast(1f)
                val availH = (size.height - pad * 2f).coerceAtLeast(1f)
                val cellSize = min(availW / level.width, availH / level.height)
                val boardW = cellSize * level.width
                val boardH = cellSize * level.height
                val originX = (size.width - boardW) / 2f
                val originY = (size.height - boardH) / 2f

                val metrics = BoardMetrics(originX, originY, cellSize, level.width, level.height)
                lastBoardMetrics = metrics

                val strokeWidth = (cellSize * 0.24f * thicknessScale).coerceIn(5f, cellSize * 0.44f)
                val headSize = (cellSize * 0.34f * thicknessScale.coerceIn(0.85f, 1.2f)).coerceIn(8f, cellSize * 0.48f)

                withTransform({
                    translate(left = size.width / 2f + panOffset.x, top = size.height / 2f + panOffset.y)
                    scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero)
                    translate(left = -size.width / 2f, top = -size.height / 2f)
                }) {
                    // 1. Subtle grid dots (or active silhouette cells in Shape Mode)
                    val dotRadius = (cellSize * 0.065f).coerceIn(1.8f, 4.2f)
                    val mask = level.activeMask
                    for (y in 0 until level.height) {
                        for (x in 0 until level.width) {
                            if (mask != null && GridPoint(x, y) !in mask) continue
                            val cx = originX + (x + 0.5f) * cellSize
                            val cy = originY + (y + 0.5f) * cellSize
                            drawCircle(
                                color = palette.boardGridDot,
                                radius = if (mask != null) dotRadius * 1.35f else dotRadius,
                                center = Offset(cx, cy)
                            )
                        }
                    }

                    // 2. Active stationary arrows
                    for (arrow in level.arrows) {
                        if (arrow.id in removedIds) continue
                        if (arrow.id in escapingArrows) continue
                        if (blockedArrow?.arrow?.id == arrow.id) continue

                        val isHint = arrow.id == hintArrowId
                        val baseColor = if (isHint) {
                            palette.accent
                        } else {
                            palette.arrowColors[arrow.colorIndex % palette.arrowColors.size]
                        }

                        if (isHint) {
                            val haloPts = arrow.cells.map { metrics.centerOf(it) }
                            drawRoundedArrowPath(
                                points = haloPts,
                                exitDir = arrow.exitDirection,
                                color = palette.accent.copy(alpha = 0.24f * hintPulse + 0.10f),
                                strokeWidth = strokeWidth * 2.0f,
                                headSize = headSize * 1.18f,
                                cornerRadius = cellSize * 0.28f
                            )
                        }

                        val pts = arrow.cells.map { metrics.centerOf(it) }
                        drawRoundedArrowPath(
                            points = pts,
                            exitDir = arrow.exitDirection,
                            color = baseColor,
                            strokeWidth = strokeWidth,
                            headSize = headSize,
                            cornerRadius = cellSize * 0.26f
                        )
                    }

                    // 3. Blocked arrow bounce-back animation
                    if (blockedArrow != null) {
                        val anim = blockedArrow
                        val maxShiftCells = (anim.freeSteps + 0.34f).coerceAtMost(anim.freeSteps + 0.38f)
                        val wave = sin(anim.progress * PI).toFloat()
                        val shiftPx = wave * maxShiftCells * cellSize * 0.65f
                        val isErrorTint = anim.progress in 0.08f..0.78f
                        val color = if (isErrorTint) palette.error else {
                            palette.arrowColors[anim.arrow.colorIndex % palette.arrowColors.size]
                        }

                        // Highlight blocking impact ring
                        if (isErrorTint && anim.blockerCell != null) {
                            val impact = metrics.centerOf(anim.blockerCell)
                            drawCircle(
                                color = palette.error.copy(alpha = 0.22f * wave),
                                radius = cellSize * (0.34f + 0.18f * wave),
                                center = impact
                            )
                        }

                        val shiftedPts = sampleSlitherPath(
                            arrow = anim.arrow,
                            metrics = metrics,
                            shiftPx = shiftPx
                        )
                        drawRoundedArrowPath(
                            points = shiftedPts,
                            exitDir = anim.arrow.exitDirection,
                            color = color,
                            strokeWidth = strokeWidth,
                            headSize = headSize,
                            cornerRadius = cellSize * 0.26f
                        )
                    }

                    // 4. Escaping arrows sliding smoothly out along their exact curved path + exit ray
                    escapingArrows.values.forEach { anim ->
                        val eased = anim.progress * anim.progress * (3f - 2f * anim.progress)
                        val boardEscapeDist = (maxOf(level.width, level.height) + anim.arrow.length + 2) * cellSize
                        val shiftPx = eased * boardEscapeDist * 0.85f
                        val fadeAlpha = (1f - ((anim.progress - 0.55f) / 0.45f).coerceIn(0f, 1f))
                        val color = palette.arrowColors[anim.arrow.colorIndex % palette.arrowColors.size]
                            .copy(alpha = fadeAlpha)

                        val slidingPts = sampleSlitherPath(
                            arrow = anim.arrow,
                            metrics = metrics,
                            shiftPx = shiftPx
                        )
                        if (slidingPts.size >= 2) {
                            drawRoundedArrowPath(
                                points = slidingPts,
                                exitDir = anim.arrow.exitDirection,
                                color = color,
                                strokeWidth = strokeWidth,
                                headSize = headSize,
                                cornerRadius = cellSize * 0.26f
                            )
                        }
                    }
                }

                // Accessibility visual feedback flash overlay
                if (flashAlpha.value > 0.01f) {
                    drawRect(color = palette.error.copy(alpha = flashAlpha.value))
                }
            }
        }
    }
}

private data class BoardMetrics(
    val originX: Float,
    val originY: Float,
    val cellSize: Float,
    val width: Int,
    val height: Int
) {
    fun centerOf(point: GridPoint): Offset = Offset(
        x = originX + (point.x + 0.5f) * cellSize,
        y = originY + (point.y + 0.5f) * cellSize
    )

    companion object {
        val Empty = BoardMetrics(0f, 0f, 0f, 0, 0)
    }
}

/**
 * Computes a slithering polyline along the arrow's original cell centerline extended along
 * its exit ray, shifted forward by [shiftPx] while keeping the exact total arrow length.
 * This creates the iconic smooth curved-path escape animation!
 */
private fun sampleSlitherPath(
    arrow: ArrowPath,
    metrics: BoardMetrics,
    shiftPx: Float
): List<Offset> {
    val basePts = arrow.cells.map { metrics.centerOf(it) }.toMutableList()
    if (basePts.size < 2) return basePts

    // Trim slight margin at tail & head for balanced visual weight
    val segLen = metrics.cellSize
    val totalLen = (basePts.size - 1) * segLen

    // Extend the polyline straight out along exitDirection beyond the head
    val extension = shiftPx + segLen * 2f
    val head = basePts.last()
    basePts.add(
        Offset(
            x = head.x + arrow.exitDirection.dx * extension,
            y = head.y + arrow.exitDirection.dy * extension
        )
    )

    val startDist = shiftPx.coerceAtLeast(0f)
    val endDist = startDist + totalLen

    val result = mutableListOf<Offset>()
    var cumDist = 0f

    result.add(pointAtDistance(basePts, startDist))
    for (i in 1 until basePts.size) {
        val d = hypot(basePts[i].x - basePts[i - 1].x, basePts[i].y - basePts[i - 1].y)
        cumDist += d
        if (cumDist > startDist + 0.5f && cumDist < endDist - 0.5f) {
            result.add(basePts[i])
        }
    }
    result.add(pointAtDistance(basePts, endDist))
    return result
}

private fun pointAtDistance(points: List<Offset>, distance: Float): Offset {
    if (distance <= 0f) return points.first()
    var remaining = distance
    for (i in 0 until points.lastIndex) {
        val a = points[i]
        val b = points[i + 1]
        val len = hypot(b.x - a.x, b.y - a.y)
        if (remaining <= len || i == points.lastIndex - 1) {
            val t = if (len > 0.001f) (remaining / len).coerceIn(0f, 1f) else 0f
            return Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
        }
        remaining -= len
    }
    return points.last()
}

private fun DrawScope.drawRoundedArrowPath(
    points: List<Offset>,
    exitDir: Direction,
    color: Color,
    strokeWidth: Float,
    headSize: Float,
    cornerRadius: Float
) {
    if (points.size < 2) return

    val headTip = points.last()
    // Slightly retract the shaft end so the crisp arrowhead sits cleanly on top
    val shaftRetract = headSize * 0.45f
    val shaftPoints = points.toMutableList()
    val prev = shaftPoints[shaftPoints.lastIndex - 1]
    val segLen = hypot(headTip.x - prev.x, headTip.y - prev.y)
    if (segLen > shaftRetract + 1f) {
        val t = shaftRetract / segLen
        shaftPoints[shaftPoints.lastIndex] = Offset(
            headTip.x - (headTip.x - prev.x) * t,
            headTip.y - (headTip.y - prev.y) * t
        )
    }

    // Build smooth rounded corner path
    val path = Path()
    path.moveTo(shaftPoints.first().x, shaftPoints.first().y)
    for (i in 1 until shaftPoints.lastIndex) {
        val p0 = shaftPoints[i - 1]
        val p1 = shaftPoints[i]
        val p2 = shaftPoints[i + 1]

        val v1x = p1.x - p0.x
        val v1y = p1.y - p0.y
        val l1 = hypot(v1x, v1y)

        val v2x = p2.x - p1.x
        val v2y = p2.y - p1.y
        val l2 = hypot(v2x, v2y)

        if (l1 < 0.5f || l2 < 0.5f) {
            path.lineTo(p1.x, p1.y)
            continue
        }

        val r = min(cornerRadius, min(l1 * 0.48f, l2 * 0.48f))
        val entry = Offset(p1.x - (v1x / l1) * r, p1.y - (v1y / l1) * r)
        val exit = Offset(p1.x + (v2x / l2) * r, p1.y + (v2y / l2) * r)
        path.lineTo(entry.x, entry.y)
        path.quadraticTo(p1.x, p1.y, exit.x, exit.y)
    }
    path.lineTo(shaftPoints.last().x, shaftPoints.last().y)

    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )

    // Crisp triangular directional arrowhead aligned with exitDirection
    val fx = exitDir.dx.toFloat()
    val fy = exitDir.dy.toFloat()
    val px = -fy
    val py = fx

    val tip = Offset(headTip.x + fx * headSize * 0.25f, headTip.y + fy * headSize * 0.25f)
    val baseCenter = Offset(headTip.x - fx * headSize * 0.62f, headTip.y - fy * headSize * 0.62f)
    val halfWidth = headSize * 0.54f
    val leftWing = Offset(baseCenter.x + px * halfWidth, baseCenter.y + py * halfWidth)
    val rightWing = Offset(baseCenter.x - px * halfWidth, baseCenter.y - py * halfWidth)

    val headPath = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(leftWing.x, leftWing.y)
        lineTo(rightWing.x, rightWing.y)
        close()
    }
    drawPath(path = headPath, color = color)
}

private fun findNearestArrow(
    point: Offset,
    arrows: List<ArrowPath>,
    removedIds: Set<Int>,
    escapingIds: Set<Int>,
    metrics: BoardMetrics
): ArrowPath? {
    val maxHitDist = metrics.cellSize * 0.52f
    var bestArrow: ArrowPath? = null
    var bestDist = maxHitDist

    for (arrow in arrows) {
        if (arrow.id in removedIds || arrow.id in escapingIds) continue
        val pts = arrow.cells.map { metrics.centerOf(it) }
        for (i in 0 until pts.lastIndex) {
            val d = pointToSegmentDistance(point, pts[i], pts[i + 1])
            if (d < bestDist) {
                bestDist = d
                bestArrow = arrow
            }
        }
    }
    return bestArrow
}

private fun pointToSegmentDistance(p: Offset, a: Offset, b: Offset): Float {
    val abx = b.x - a.x
    val aby = b.y - a.y
    val lenSq = abx * abx + aby * aby
    if (lenSq < 0.001f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * abx + (p.y - a.y) * aby) / lenSq).coerceIn(0f, 1f)
    val projX = a.x + t * abx
    val projY = a.y + t * aby
    return hypot(p.x - projX, p.y - projY)
}
