package com.maxpuzzles.fire.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.data.TraceAssistance
import com.maxpuzzles.fire.game.CometCorrectionKind
import com.maxpuzzles.fire.game.CometDemonstrationFrame
import com.maxpuzzles.fire.game.CometGlyph
import com.maxpuzzles.fire.game.CometGlyphCatalog
import com.maxpuzzles.fire.game.CometRecallTransform
import com.maxpuzzles.fire.game.CometStroke
import com.maxpuzzles.fire.game.pointAt
import com.maxpuzzles.fire.game.pointsUpTo
import com.maxpuzzles.fire.game.recallTransformed
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val PAD_VERTICAL_INSET = 24f
private val cometPaper = Brush.verticalGradient(listOf(Color(0xFF17193B), Color(0xFF090B20)))

/** iOS-parity ruled handwriting surface. Coordinates stay square so paths are never stretched. */
@Composable
internal fun CometTracePad(
    glyph: CometGlyph,
    assistance: TraceAssistance,
    currentStrokeIndex: Int,
    completedTraces: List<List<NormalizedPoint>>,
    activeTrace: List<NormalizedPoint>,
    writingLines: Boolean,
    scalePercent: Int,
    stylusOnly: Boolean,
    correction: CometCorrectionKind?,
    hintVisible: Boolean,
    demonstrationFrame: CometDemonstrationFrame?,
    modifier: Modifier = Modifier,
    onBegin: (NormalizedPoint) -> Unit,
    onMove: (NormalizedPoint) -> Unit,
    onEnd: (NormalizedPoint) -> Unit,
    inputEnabled: Boolean = demonstrationFrame == null,
    showsSurface: Boolean = true,
    recallTransform: CometRecallTransform? = null,
) {
    val surfaceModifier = if (showsSurface) {
        Modifier.clip(RoundedCornerShape(28.dp)).background(cometPaper)
    } else {
        Modifier
    }
    Canvas(
        modifier
            .then(surfaceModifier)
            .semantics { contentDescription = "Handwriting pad" }
            .pointerInput(glyph.character, currentStrokeIndex, stylusOnly, inputEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!inputEnabled) return@awaitEachGesture
                    if (stylusOnly && down.type != PointerType.Stylus) return@awaitEachGesture
                    down.consume()
                    val first = padToModel(down.position, size.width.toFloat(), size.height.toFloat(), scalePercent)
                    onBegin(first)
                    val pointerId = down.id
                    var last = first
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        last = padToModel(change.position, size.width.toFloat(), size.height.toFloat(), scalePercent)
                        if (!change.pressed) break
                        change.consume()
                        onMove(last)
                    }
                    onEnd(last)
                }
            },
    ) {
        drawWritingPaper(writingLines, correction == CometCorrectionKind.BASELINE)
        drawGuides(
            glyph,
            assistance,
            currentStrokeIndex,
            scalePercent,
            correction,
            hintVisible,
            recallTransform,
        )
        completedTraces.forEach { drawCometTrace(it, scalePercent, complete = true) }
        drawCometTrace(activeTrace, scalePercent, complete = false)
        demonstrationFrame?.let { drawDemonstration(glyph, it, scalePercent, recallTransform) }
    }
}

private fun DrawScope.drawWritingPaper(lines: Boolean, baselineCorrection: Boolean) {
    if (!lines) return
    if (baselineCorrection) {
        val top = padRender(NormalizedPoint(-0.15f, 0.82f), size.width, size.height, 100)
        val bottom = padRender(NormalizedPoint(1.15f, 0.90f), size.width, size.height, 100)
        drawRect(
            MaxColors.Gold.copy(alpha = .10f),
            topLeft = Offset(0f, top.y),
            size = androidx.compose.ui.geometry.Size(size.width, bottom.y - top.y),
        )
    }
    listOf(0.08f, 0.35f, 0.82f, 1.04f).forEachIndexed { index, modelY ->
        val start = padRender(NormalizedPoint(-0.15f, modelY), size.width, size.height, 100)
        val end = padRender(NormalizedPoint(1.15f, modelY), size.width, size.height, 100)
        val baseline = index == 2
        drawLine(
            color = when {
                baseline && baselineCorrection -> MaxColors.Gold.copy(alpha = 0.9f)
                baseline -> MaxColors.Cyan.copy(alpha = 0.48f)
                else -> Color.White.copy(alpha = 0.17f)
            },
            start = start,
            end = end,
            strokeWidth = if (baseline) 3.5f else 2f,
            pathEffect = if (index == 1 || index == 3) PathEffect.dashPathEffect(floatArrayOf(10f, 10f)) else null,
        )
        if (baseline && baselineCorrection) {
            drawDirectionArrow(Offset(size.width * .68f, start.y), Offset(size.width * .82f, start.y), false)
        }
    }
}

private fun DrawScope.drawGuides(
    glyph: CometGlyph,
    assistance: TraceAssistance,
    current: Int,
    scalePercent: Int,
    correction: CometCorrectionKind?,
    hintVisible: Boolean,
    recallTransform: CometRecallTransform?,
) {
    glyph.strokes.forEachIndexed { index, stroke ->
        val displayedStroke = stroke.recallTransformed(recallTransform)
        val isCurrent = index == current
        val isFuture = index > current
        val alpha = if (isCurrent) 1f else if (isFuture) 0.28f else 0f
        if (alpha <= 0f) return@forEachIndexed

        val path = displayedStroke.toRenderedPath(size.width, size.height, scalePercent)
        val showPath = hintVisible || assistance == TraceAssistance.FOLLOW_GLOW
        if (showPath && !stroke.isDot) {
            drawPath(path, MaxColors.Cyan.copy(alpha = 0.16f * alpha), style = Stroke(30f, cap = StrokeCap.Round))
            drawPath(
                path,
                MaxColors.Cyan.copy(alpha = 0.72f * alpha),
                style = Stroke(
                    width = 5f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(13f, 11f)),
                ),
            )
        }

        if ((isCurrent && assistance != TraceAssistance.FLY_SOLO) || hintVisible) {
            if (!displayedStroke.isDot) listOf(.27f, .52f, .76f).forEach { fraction ->
                drawCircle(MaxColors.Gold.copy(alpha = .88f), 6f, padRender(displayedStroke.pointAt(fraction), size.width, size.height, scalePercent))
            }
            if (!displayedStroke.isDot) {
                val first = padRender(displayedStroke.pointAt(.10f), size.width, size.height, scalePercent)
                val second = padRender(displayedStroke.pointAt(.18f), size.width, size.height, scalePercent)
                drawDirectionArrow(first, second, false)
            }
        }
        if (assistance != TraceAssistance.FLY_SOLO || hintVisible) {
            val end = padRender(displayedStroke.points.last(), size.width, size.height, scalePercent)
            drawCircle(MaxColors.Gold.copy(alpha = .82f * alpha), 14f, end, style = Stroke(4f))
        }
    }

    val markerIndices = when {
        assistance == TraceAssistance.FLY_SOLO && recallTransform == null && !hintVisible -> emptyList()
        assistance == TraceAssistance.FLY_SOLO -> (current until minOf(current + 1, glyph.strokes.size)).toList()
        else -> (current until glyph.strokes.size).toList()
    }
    markerIndices.forEach { index ->
        val isCurrent = index == current
        drawCheckpoint(
            padRender(
                glyph.strokes[index].recallTransformed(recallTransform).points.first(),
                size.width,
                size.height,
                scalePercent,
            ),
            true,
            index + 1,
            if (isCurrent) 1f else .42f,
        )
    }

    val currentStroke = glyph.strokes.getOrNull(current)?.recallTransformed(recallTransform) ?: return
    when (correction) {
        CometCorrectionKind.START -> drawCorrectionRing(currentStroke.points.first(), scalePercent)
        CometCorrectionKind.DIRECTION -> {
            val initial = currentStroke.pointsUpTo(.30f)
            val directionPath = CometStroke(initial, false).toRenderedPath(size.width, size.height, scalePercent)
            drawPath(directionPath, MaxColors.Gold.copy(alpha = .58f), style = Stroke(12f, cap = StrokeCap.Round))
            drawDirectionArrow(
                padRender(currentStroke.pointAt(.10f), size.width, size.height, scalePercent),
                padRender(currentStroke.pointAt(.18f), size.width, size.height, scalePercent),
                false,
            )
        }
        CometCorrectionKind.TRACK -> drawPath(
            currentStroke.toRenderedPath(size.width, size.height, scalePercent),
            MaxColors.Gold.copy(alpha = .52f),
            style = Stroke(7f, cap = StrokeCap.Round),
        )
        CometCorrectionKind.FINISH -> drawCorrectionRing(currentStroke.points.last(), scalePercent)
        else -> Unit
    }
}

private fun DrawScope.drawCorrectionRing(point: NormalizedPoint, scalePercent: Int) {
    drawCircle(MaxColors.Gold.copy(alpha = .95f), 19f, padRender(point, size.width, size.height, scalePercent), style = Stroke(4f))
}

private fun DrawScope.drawCheckpoint(center: Offset, start: Boolean, number: Int, alpha: Float = 1f) {
    val colour = if (start) MaxColors.Primary else MaxColors.Purple
    drawCircle(colour.copy(alpha = 0.22f * alpha), 23f, center)
    drawCircle(colour.copy(alpha = alpha), if (start) 13f else 9f, center)
    drawCircle(Color.White.copy(alpha = alpha), if (start) 4f else 3f, center)
    if (start) {
        drawContext.canvas.nativeCanvas.drawText(
            number.toString(), center.x + 14f, center.y - 14f,
            android.graphics.Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = 28f
                isFakeBoldText = true
                isAntiAlias = true
            },
        )
    }
}

private fun DrawScope.drawDirectionArrow(from: Offset, to: Offset, wrong: Boolean) {
    val angle = atan2(to.y - from.y, to.x - from.x)
    val colour = if (wrong) MaxColors.Error else MaxColors.Gold
    drawLine(colour, from, to, 7f, StrokeCap.Round)
    val wing = 15f
    drawLine(colour, to, Offset(to.x - cos(angle - 0.65f) * wing, to.y - sin(angle - 0.65f) * wing), 7f, StrokeCap.Round)
    drawLine(colour, to, Offset(to.x - cos(angle + 0.65f) * wing, to.y - sin(angle + 0.65f) * wing), 7f, StrokeCap.Round)
}

private fun DrawScope.drawCometTrace(trace: List<NormalizedPoint>, scalePercent: Int, complete: Boolean) {
    if (trace.isEmpty()) return
    if (trace.size == 1) {
        drawCircle(Color.White, 8f, padRender(trace.first(), size.width, size.height, scalePercent))
        return
    }
    val path = Path()
    trace.forEachIndexed { index, point ->
        val rendered = padRender(point, size.width, size.height, scalePercent)
        if (index == 0) path.moveTo(rendered.x, rendered.y) else path.lineTo(rendered.x, rendered.y)
    }
    drawPath(path, MaxColors.Purple.copy(alpha = 0.30f), style = Stroke(22f, cap = StrokeCap.Round))
    drawPath(path, Brush.linearGradient(listOf(MaxColors.Purple, MaxColors.Cyan, Color.White)), style = Stroke(11f, cap = StrokeCap.Round))
    drawPath(path, Color.White.copy(alpha = 0.8f), style = Stroke(3f, cap = StrokeCap.Round))
    if (!complete) {
        val head = padRender(trace.last(), size.width, size.height, scalePercent)
        drawCircle(MaxColors.Gold, 12f, head)
        drawCircle(Color.White, 5f, head)
    }
}

private fun DrawScope.drawDemonstration(
    glyph: CometGlyph,
    frame: CometDemonstrationFrame,
    scalePercent: Int,
    recallTransform: CometRecallTransform?,
) {
    repeat(minOf(frame.completedStrokeCount, glyph.strokes.size)) { index ->
        drawDemonstrationTrail(
            glyph.strokes[index].recallTransformed(recallTransform).points,
            scalePercent,
            false,
        )
    }
    frame.activeStrokeIndex?.let { index ->
        glyph.strokes.getOrNull(index)?.let { stroke ->
            drawDemonstrationTrail(
                stroke.recallTransformed(recallTransform).pointsUpTo(frame.activeProgress),
                scalePercent,
                true,
            )
        }
    }
}

private fun DrawScope.drawDemonstrationTrail(points: List<NormalizedPoint>, scalePercent: Int, showsHead: Boolean) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        drawCircle(MaxColors.Gold, 5f, padRender(points.first(), size.width, size.height, scalePercent))
        return
    }
    val path = CometStroke(points, false).toRenderedPath(size.width, size.height, scalePercent)
    drawPath(path, MaxColors.Purple.copy(alpha = .30f), style = Stroke(22f, cap = StrokeCap.Round))
    drawPath(path, Brush.linearGradient(listOf(MaxColors.Gold, MaxColors.Cyan, Color.White)), style = Stroke(10f, cap = StrokeCap.Round))
    if (showsHead) {
        val head = padRender(points.last(), size.width, size.height, scalePercent)
        drawCircle(MaxColors.Gold.copy(alpha = .30f), 14f, head)
        drawCircle(Color.White, 6f, head)
    }
}

private fun CometStroke.toRenderedPath(width: Float, height: Float, scalePercent: Int): Path = Path().also { path ->
    points.forEachIndexed { index, point ->
        val rendered = padRender(point, width, height, scalePercent)
        if (index == 0) path.moveTo(rendered.x, rendered.y) else path.lineTo(rendered.x, rendered.y)
    }
}

internal fun padRender(point: NormalizedPoint, width: Float, height: Float, scalePercent: Int): Offset {
    val scale = (scalePercent / 100f).coerceIn(0.70f, 1.05f)
    val transformedX = 0.5f + (point.x - 0.5f) * scale
    val transformedY = 0.82f + (point.y - 0.82f) * scale
    val units = min(width, (height - PAD_VERTICAL_INSET * 2f) / CometGlyphCatalog.CANVAS_HEIGHT)
    return Offset(width / 2f + (transformedX - 0.5f) * units, PAD_VERTICAL_INSET + transformedY * units)
}

internal fun padToModel(position: Offset, width: Float, height: Float, scalePercent: Int): NormalizedPoint {
    val scale = (scalePercent / 100f).coerceIn(0.70f, 1.05f)
    val units = min(width, (height - PAD_VERTICAL_INSET * 2f) / CometGlyphCatalog.CANVAS_HEIGHT)
    val displayX = 0.5f + (position.x - width / 2f) / units
    val displayY = (position.y - PAD_VERTICAL_INSET) / units
    return NormalizedPoint(
        0.5f + (displayX - 0.5f) / scale,
        0.82f + (displayY - 0.82f) / scale,
    )
}
