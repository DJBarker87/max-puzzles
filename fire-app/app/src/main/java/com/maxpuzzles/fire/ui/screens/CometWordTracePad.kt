package com.maxpuzzles.fire.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.data.TraceAssistance
import com.maxpuzzles.fire.game.CometCorrectionKind
import com.maxpuzzles.fire.game.CometDemonstrationFrame
import com.maxpuzzles.fire.game.CometGlyph
import com.maxpuzzles.fire.ui.theme.MaxColors

internal data class CometWordWindow(val start: Int, val count: Int)

internal fun cometWordWindow(characterCount: Int, activeIndex: Int): CometWordWindow {
    val count = minOf(4, characterCount).coerceAtLeast(1)
    val maximumStart = (characterCount - count).coerceAtLeast(0)
    return CometWordWindow((activeIndex - 1).coerceIn(0, maximumStart), count)
}

/** The iOS word mission's single ruled surface with a four-letter sliding window. */
@Composable
internal fun CometWordTracePad(
    glyphs: List<CometGlyph>,
    activeIndex: Int,
    currentStrokeIndex: Int,
    completedLetters: Map<Int, List<List<NormalizedPoint>>>,
    letterScores: Map<Int, Int>,
    completedTraces: List<List<NormalizedPoint>>,
    activeTrace: List<NormalizedPoint>,
    writingLines: Boolean,
    scalePercent: Int,
    stylusOnly: Boolean,
    correction: CometCorrectionKind?,
    modifier: Modifier = Modifier,
    hintVisible: Boolean = false,
    demonstrationFrame: CometDemonstrationFrame? = null,
    onBegin: (NormalizedPoint) -> Unit,
    onMove: (NormalizedPoint) -> Unit,
    onEnd: (NormalizedPoint) -> Unit,
) {
    val window = cometWordWindow(glyphs.size, activeIndex)
    val visibleCount = window.count
    val visibleStart = window.start
    val visible = glyphs.subList(visibleStart, visibleStart + visibleCount)
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(visibleCount / 1.18f)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF17193B), Color(0xFF090B20))),
                shape,
            )
            .border(1.dp, Color.White.copy(alpha = .14f), shape),
    ) {
        if (writingLines) SharedWordLines(visibleCount, Modifier.fillMaxSize())
        Row(Modifier.fillMaxSize()) {
            visible.forEachIndexed { visibleIndex, glyph ->
                val absoluteIndex = visibleStart + visibleIndex
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .then(
                            if (visibleIndex > 0) Modifier.border(
                                width = .5.dp,
                                color = Color.White.copy(alpha = .08f),
                            ) else Modifier,
                        ),
                ) {
                    when {
                        absoluteIndex == activeIndex -> CometTracePad(
                            glyph = glyph,
                            assistance = TraceAssistance.FLY_SOLO,
                            currentStrokeIndex = currentStrokeIndex,
                            completedTraces = completedTraces,
                            activeTrace = activeTrace,
                            writingLines = false,
                            scalePercent = scalePercent,
                            stylusOnly = stylusOnly,
                            correction = correction,
                            hintVisible = hintVisible,
                            demonstrationFrame = demonstrationFrame,
                            modifier = Modifier.fillMaxSize(),
                            onBegin = onBegin,
                            onMove = onMove,
                            onEnd = onEnd,
                            showsSurface = false,
                        )

                        completedLetters.containsKey(absoluteIndex) -> CompletedWordLetter(
                            traces = completedLetters.getValue(absoluteIndex),
                            score = letterScores[absoluteIndex],
                            scalePercent = scalePercent,
                            modifier = Modifier.fillMaxSize(),
                        )

                        else -> Text(
                            text = (absoluteIndex + 1).toString(),
                            color = MaxColors.TextSecondary.copy(alpha = .7f),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedWordLines(visibleCount: Int, modifier: Modifier) {
    Canvas(modifier) {
        repeat(visibleCount) { slot ->
            val slotWidth = size.width / visibleCount
            listOf(.08f, .35f, .82f, 1.04f).forEachIndexed { index, modelY ->
                val y = padRender(NormalizedPoint(.5f, modelY), slotWidth, size.height, 100).y
                drawLine(
                    color = if (index == 2) MaxColors.Cyan.copy(alpha = .48f) else Color.White.copy(alpha = .17f),
                    start = androidx.compose.ui.geometry.Offset(slot * slotWidth, y),
                    end = androidx.compose.ui.geometry.Offset((slot + 1) * slotWidth, y),
                    strokeWidth = if (index == 2) 3.5f else 2f,
                    pathEffect = if (index == 1 || index == 3) PathEffect.dashPathEffect(floatArrayOf(10f, 10f)) else null,
                )
            }
        }
    }
}

@Composable
private fun CompletedWordLetter(
    traces: List<List<NormalizedPoint>>,
    score: Int?,
    scalePercent: Int,
    modifier: Modifier,
) {
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            traces.filter { it.isNotEmpty() }.forEach { trace ->
                val path = Path()
                trace.forEachIndexed { index, point ->
                    val rendered = padRender(point, size.width, size.height, scalePercent)
                    if (index == 0) path.moveTo(rendered.x, rendered.y) else path.lineTo(rendered.x, rendered.y)
                }
                drawPath(path, MaxColors.Primary.copy(alpha = .28f), style = Stroke(22f, cap = StrokeCap.Round))
                drawPath(path, MaxColors.Primary, style = Stroke(11f, cap = StrokeCap.Round))
                drawPath(path, Color.White.copy(alpha = .72f), style = Stroke(3f, cap = StrokeCap.Round))
            }
        }
        score?.let {
            Text(
                "$it",
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .background(MaxColors.Primary, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}
