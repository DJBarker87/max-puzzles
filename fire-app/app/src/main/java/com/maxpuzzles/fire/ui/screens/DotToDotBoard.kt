package com.maxpuzzles.fire.ui.screens

import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxpuzzles.fire.data.DotInteractionMode
import com.maxpuzzles.fire.data.DotNumberLabelLayout
import com.maxpuzzles.fire.data.DotPuzzle
import com.maxpuzzles.fire.data.DotResources
import com.maxpuzzles.fire.data.DotTier
import com.maxpuzzles.fire.data.DotTracePolicy
import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlin.math.hypot
import kotlin.math.min

internal fun DotTier.accent(): Color = when (this) {
    DotTier.FIRST_DOTS -> Color(0xFF5EEAD4)
    DotTier.NUMBER_TRAIL -> Color(0xFFFBBF24)
    DotTier.NUMBER_EXPLORER -> Color(0xFFC084FC)
    DotTier.BIG_NUMBER_ADVENTURE -> Color(0xFFFB7185)
}

internal fun DotPuzzle.primaryColour(): Color = when (palette) {
    "aqua" -> Color(0xFF2DD4BF)
    "gold" -> Color(0xFFFBBF24)
    "coral" -> Color(0xFFFB7185)
    "violet" -> Color(0xFFC084FC)
    "lime" -> Color(0xFFA3E635)
    else -> Color(0xFF38BDF8)
}

internal fun DotPuzzle.secondaryColour(): Color = when (palette) {
    "aqua" -> Color(0xFF0F766E)
    "gold" -> Color(0xFFD97706)
    "coral" -> Color(0xFFBE123C)
    "violet" -> Color(0xFF7E22CE)
    "lime" -> Color(0xFF4D7C0F)
    else -> Color(0xFF0369A1)
}

private data class FittedDotGeometry(
    val width: Float,
    val height: Float,
    val inset: Float,
) {
    val side: Float = min(width - inset * 2f, height - inset * 2f).coerceAtLeast(1f)
    val originX: Float = (width - side) / 2f
    val originY: Float = (height - side) / 2f

    fun point(normalized: NormalizedPoint): Offset = Offset(
        originX + normalized.x * side,
        originY + normalized.y * side,
    )

    fun normalized(position: Offset): NormalizedPoint = NormalizedPoint(
        ((position.x - originX) / side).coerceIn(0f, 1f),
        ((position.y - originY) / side).coerceIn(0f, 1f),
    )
}

@Composable
internal fun DotPuzzleBoard(
    puzzle: DotPuzzle,
    interactionMode: DotInteractionMode,
    currentIndex: Int,
    showsHint: Boolean,
    wrongIndex: Int?,
    disabled: Boolean,
    onDotTap: (Int) -> Unit,
    onTraceMiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val animationsEnabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) > 0f
        }.getOrDefault(true)
    }
    val complete = currentIndex >= puzzle.points.size
    val reveal by animateFloatAsState(
        targetValue = if (complete) 1f else 0f,
        animationSpec = tween(if (animationsEnabled) 850 else 0),
        label = "dot picture reveal",
    )
    val pulseTransition = rememberInfiniteTransition(label = "dot hint pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "hint pulse",
    )
    var traceStart by remember(puzzle.id, currentIndex) { mutableStateOf<Offset?>(null) }
    var traceCurrent by remember(puzzle.id, currentIndex) { mutableStateOf<Offset?>(null) }
    var traceStartedCorrectly by remember(puzzle.id, currentIndex) { mutableStateOf(false) }

    BoxWithConstraints(
        modifier
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF101A35), Color(0xFF071020)),
                ),
            )
            .border(2.dp, puzzle.primaryColour().copy(alpha = 0.70f), RoundedCornerShape(28.dp)),
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val insetPx = with(density) { 24.dp.toPx() }
        val geometry = remember(widthPx, heightPx) { FittedDotGeometry(widthPx, heightPx, insetPx) }
        val dense = puzzle.points.size >= 20
        val badgeDiameter = with(density) { (if (dense) 31.dp else 36.dp).toPx() }
        val anchors = remember(puzzle.id, geometry) { puzzle.points.map(geometry::point) }
        val anchorNormals = remember(anchors, widthPx, heightPx) {
            anchors.map { NormalizedPoint(it.x / widthPx, it.y / heightPx) }
        }
        val labelNormals = remember(anchorNormals, widthPx, heightPx, badgeDiameter) {
            DotNumberLabelLayout.positions(anchorNormals, widthPx, heightPx, badgeDiameter)
        }
        val labels = remember(labelNormals, widthPx, heightPx) {
            labelNormals.map { Offset(it.x * widthPx, it.y * heightPx) }
        }

        Canvas(Modifier.fillMaxSize()) {
            repeat(18) { index ->
                val x = ((index * 67 + 29) % 101) / 101f * size.width
                val y = ((index * 43 + 17) % 97) / 97f * size.height
                drawCircle(Color.White.copy(alpha = 0.13f), 2f, Offset(x, y))
            }

            if (complete) {
                val revealPath = smoothClosedPath(anchors)
                drawPath(
                    revealPath,
                    Brush.linearGradient(
                        listOf(
                            puzzle.primaryColour().copy(alpha = 0.82f * reveal),
                            puzzle.secondaryColour().copy(alpha = 0.72f * reveal),
                        ),
                    ),
                )
                drawPath(
                    revealPath,
                    Color.White.copy(alpha = 0.88f * reveal),
                    style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            } else if (currentIndex > 1) {
                val connected = Path().apply {
                    moveTo(anchors.first().x, anchors.first().y)
                    anchors.take(currentIndex).drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    connected,
                    puzzle.primaryColour().copy(alpha = 0.28f),
                    style = Stroke(12f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(
                    connected,
                    Brush.linearGradient(listOf(Color.White, puzzle.primaryColour())),
                    style = Stroke(4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            if (!complete) {
                anchors.forEachIndexed { index, anchor ->
                    val label = labels[index]
                    if (hypot(anchor.x - label.x, anchor.y - label.y) > 5f) {
                        drawLine(
                            Color.White.copy(alpha = 0.62f),
                            anchor,
                            label,
                            strokeWidth = 1.5f,
                            cap = StrokeCap.Round,
                        )
                    }
                    drawCircle(puzzle.primaryColour(), 3f, anchor)
                }
            }

            val start = traceStart
            val current = traceCurrent
            if (start != null && current != null && traceStartedCorrectly) {
                drawLine(
                    puzzle.primaryColour(),
                    start,
                    current,
                    strokeWidth = 6f,
                    cap = StrokeCap.Round,
                )
            }
        }

        if (complete) {
            Image(
                painter = painterResource(DotResources.id(puzzle.artResource)),
                contentDescription = null,
                colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.96f * reveal)),
                modifier = Modifier
                    .fillMaxSize()
                    .scale(0.94f + reveal * 0.06f),
            )
        }

        if (!complete) {
            puzzle.points.indices.forEach { index ->
                DotNumberButton(
                    numeral = index + 1,
                    selected = index < currentIndex,
                    hint = index == currentIndex && showsHint,
                    wrong = wrongIndex == index,
                    dense = dense,
                    tint = puzzle.primaryColour(),
                    hintScale = if (animationsEnabled) pulse else 1f,
                    enabled = !disabled,
                    onClick = {
                        if (interactionMode == DotInteractionMode.TAP || currentIndex == 0) {
                            onDotTap(index)
                        } else {
                            onTraceMiss()
                        }
                    },
                    modifier = Modifier.offset(
                        x = with(density) { labels[index].x.toDp() } - 24.dp,
                        y = with(density) { labels[index].y.toDp() } - 24.dp,
                    ),
                )
            }
        }

        if (interactionMode == DotInteractionMode.TRACE && currentIndex > 0 && !complete && !disabled) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(puzzle.id, currentIndex) {
                        detectDragGestures(
                            onDragStart = { position ->
                                traceStart = position
                                traceCurrent = position
                                val previous = geometry.point(puzzle.points[currentIndex - 1])
                                traceStartedCorrectly = hypot(
                                    position.x - previous.x,
                                    position.y - previous.y,
                                ) <= 34.dp.toPx()
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                traceCurrent = change.position
                            },
                            onDragEnd = {
                                val start = traceStart
                                val end = traceCurrent
                                val valid = start != null && end != null && DotTracePolicy.completesSegment(
                                    start = geometry.normalized(start),
                                    end = geometry.normalized(end),
                                    previous = puzzle.points[currentIndex - 1],
                                    target = puzzle.points[currentIndex],
                                    startTolerance = 34.dp.toPx() / geometry.side,
                                    endTolerance = 40.dp.toPx() / geometry.side,
                                )
                                traceStart = null
                                traceCurrent = null
                                traceStartedCorrectly = false
                                if (valid) onDotTap(currentIndex) else onTraceMiss()
                            },
                            onDragCancel = {
                                traceStart = null
                                traceCurrent = null
                                traceStartedCorrectly = false
                            },
                        )
                    },
            )
        }
    }
}

@Composable
private fun DotNumberButton(
    numeral: Int,
    selected: Boolean,
    hint: Boolean,
    wrong: Boolean,
    dense: Boolean,
    tint: Color,
    hintScale: Float,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = MaxColors.SpaceDark,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = MaxColors.SpaceDark,
        ),
        modifier = modifier
            .size(48.dp)
            .semantics {
                role = Role.Button
                contentDescription = "Number $numeral${if (hint) ", this is the number to find" else ""}"
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (hint || focused) {
                Box(
                    Modifier
                        .size(44.dp)
                        .scale(if (hint) hintScale else 1f)
                        .border(4.dp, if (focused) MaxColors.Cyan else MaxColors.Gold, CircleShape),
                )
            }
            Box(
                Modifier
                    .size(if (dense) 31.dp else 36.dp)
                    .background(
                        when {
                            wrong -> MaxColors.Pink
                            selected -> tint
                            else -> Color.White
                        },
                        CircleShape,
                    )
                    .border(if (selected) 2.dp else 1.5.dp, if (selected) Color.White else tint, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    numeral.toString(),
                    color = MaxColors.SpaceDark,
                    fontSize = if (dense) (if (numeral >= 10) 11.sp else 13.sp) else (if (numeral >= 10) 12.sp else 15.sp),
                    fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

private fun smoothClosedPath(points: List<Offset>): Path = Path().apply {
    if (points.size < 3) return@apply
    fun midpoint(left: Offset, right: Offset) = Offset((left.x + right.x) / 2f, (left.y + right.y) / 2f)
    moveTo(midpoint(points.last(), points.first()).x, midpoint(points.last(), points.first()).y)
    points.indices.forEach { index ->
        val current = points[index]
        val next = points[(index + 1) % points.size]
        val middle = midpoint(current, next)
        quadraticTo(current.x, current.y, middle.x, middle.y)
    }
    close()
}
