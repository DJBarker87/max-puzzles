package com.maxpuzzles.fire.ui.screens

import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.game.AdvancedCircuitPuzzle
import com.maxpuzzles.fire.game.CircuitConnector
import com.maxpuzzles.fire.game.CircuitCoordinate
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

private val CellNormalTop = listOf(Color(0xFF3A3A4A), Color(0xFF252530))
private val CellNormalBase = Color(0xFF1A1A25)
private val CellCurrentTop = listOf(Color(0xFF0D9488), Color(0xFF086560))
private val CellStartTop = listOf(Color(0xFF15803D), Color(0xFF0D5025))
private val CellVisitedTop = listOf(Color(0xFF1A5C38), Color(0xFF103822))
private val CellFinishTop = listOf(Color(0xFFCA8A04), Color(0xFF854D0E))
private val CellWrongTop = listOf(Color(0xFFB91C1C), Color(0xFF7F1D1D))
private val ConnectorDefault = Color(0xFF3D3428)
private val ConnectorBadge = Color(0xFF15151F)
private val ConnectorBadgeBorder = Color(0xFF2A2A3A)
private val ConnectorValue = Color(0xFFFFB35C)
private val ElectricGreen = Color(0xFF00FF88)
private val ElectricMain = Color(0xFF00DD77)
private val ElectricSoft = Color(0xFF88FFCC)
private val ElectricCore = Color(0xFFAAFFCC)
private val FinishGold = Color(0xFFFFDD44)
private val WrongRed = Color(0xFFEF4444)

private enum class CircuitCellState { NORMAL, START, CURRENT, VISITED, FINISH, WRONG }

private data class CircuitBoardGeometry(
    val radius: Float,
    val horizontalSpacing: Float,
    val verticalSpacing: Float,
    val paddingX: Float,
    val paddingY: Float,
    val origin: Offset,
) {
    val scale: Float = radius / 42f

    fun center(coordinate: CircuitCoordinate): Offset = Offset(
        x = origin.x + paddingX + coordinate.column * horizontalSpacing,
        y = origin.y + paddingY + coordinate.row * verticalSpacing,
    )

    companion object {
        fun fit(width: Float, height: Float, rows: Int, columns: Int): CircuitBoardGeometry {
            val baseRadius = 42f
            val baseHorizontalSpacing = 150f
            val baseVerticalSpacing = 140f
            val basePaddingX = 58f
            val basePaddingY = when {
                rows <= 4 -> 68f
                rows == 5 -> 60f
                else -> 56f
            }
            val baseWidth = basePaddingX * 2 + (columns - 1) * baseHorizontalSpacing
            val baseHeight = basePaddingY * 2 + (rows - 1) * baseVerticalSpacing
            val scale = min(width / baseWidth, height / baseHeight).coerceAtLeast(0.1f) * 0.98f
            val gridWidth = baseWidth * scale
            val gridHeight = baseHeight * scale
            return CircuitBoardGeometry(
                radius = baseRadius * scale,
                horizontalSpacing = baseHorizontalSpacing * scale,
                verticalSpacing = baseVerticalSpacing * scale,
                paddingX = basePaddingX * scale,
                paddingY = basePaddingY * scale,
                origin = Offset((width - gridWidth) / 2f, (height - gridHeight) / 2f),
            )
        }
    }
}

/**
 * The native Fire renderer for Circuit Challenge.
 *
 * Connectors are drawn first, then interactive pointy-top hex cells are laid over them.
 * This preserves the iOS rule: solve the glowing hex, find its answer on a connector,
 * and tap the adjacent hex at the other end.
 */
@Composable
internal fun CircuitPuzzleBoard(
    puzzle: AdvancedCircuitPuzzle,
    current: CircuitCoordinate,
    visited: Set<CircuitCoordinate>,
    traversedEdges: Set<String>,
    wrongCell: CircuitCoordinate?,
    wrongEdge: String?,
    showSolution: Boolean,
    disabled: Boolean,
    onCellTap: (CircuitCoordinate) -> Unit,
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
    val transition = rememberInfiniteTransition(label = "circuit electric flow")
    val fastPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = -48f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Restart),
        label = "fast electric phase",
    )
    val slowPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = -72f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Restart),
        label = "slow electric phase",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "electric glow pulse",
    )

    BoxWithConstraints(modifier) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        if (widthPx <= 0f || heightPx <= 0f) return@BoxWithConstraints
        val geometry = remember(widthPx, heightPx, puzzle.settings.rows, puzzle.settings.columns) {
            CircuitBoardGeometry.fit(
                width = widthPx,
                height = heightPx,
                rows = puzzle.settings.rows,
                columns = puzzle.settings.columns,
            )
        }
        val visibleFastPhase = if (animationsEnabled) fastPhase * geometry.scale else 0f
        val visibleSlowPhase = if (animationsEnabled) slowPhase * geometry.scale else 0f
        val visiblePulse = if (animationsEnabled) pulse else 0.7f

        Canvas(Modifier.fillMaxSize()) {
            puzzle.connectors.forEach { connector ->
                val edge = circuitEdgeKey(connector.first, connector.second)
                val powered = edge in traversedEdges || (showSolution && connector.solution)
                drawCircuitConnector(
                    connector = connector,
                    geometry = geometry,
                    powered = powered,
                    wrong = edge == wrongEdge,
                    fastPhase = visibleFastPhase,
                    slowPhase = visibleSlowPhase,
                    glowAlpha = visiblePulse,
                    density = density.density,
                )
            }
        }

        val clickableCoordinates = remember(puzzle, current, visited, disabled) {
            if (disabled) {
                emptySet()
            } else {
                puzzle.connectors.asSequence()
                    .filter { it.touches(current) }
                    .map { it.other(current) }
                    .filter { it !in visited }
                    .toSet()
            }
        }

        puzzle.nodes.forEach { node ->
            val coordinate = node.coordinate
            val cellState = when {
                coordinate == wrongCell -> CircuitCellState.WRONG
                coordinate == current && node.isStart -> CircuitCellState.START
                coordinate == current -> CircuitCellState.CURRENT
                node.isFinish -> CircuitCellState.FINISH
                coordinate in visited -> CircuitCellState.VISITED
                else -> CircuitCellState.NORMAL
            }
            val center = geometry.center(coordinate)
            val glowPadding = max(5f, 12f * geometry.scale)
            val depth = max(3f, 12f * geometry.scale)
            val cellWidth = geometry.radius * sqrt(3f)
            val cellHeight = geometry.radius * 2f
            val totalWidth = cellWidth + glowPadding * 2f
            val totalHeight = cellHeight + depth + glowPadding * 2f
            val left = with(density) { (center.x - totalWidth / 2f).toDp() }
            val top = with(density) { (center.y - geometry.radius - glowPadding).toDp() }
            val width = with(density) { totalWidth.toDp() }
            val height = with(density) { totalHeight.toDp() }
            val clickable = coordinate in clickableCoordinates

            CircuitHexCell(
                expression = if (node.isFinish) "FINISH" else node.expression,
                state = cellState,
                radiusPx = geometry.radius,
                glowPaddingPx = glowPadding,
                depthPx = depth,
                focusedEnabled = clickable,
                animationsEnabled = animationsEnabled,
                fastPhase = visibleFastPhase,
                slowPhase = visibleSlowPhase,
                glowAlpha = visiblePulse,
                contentDescription = when {
                    coordinate == current && node.isStart -> "Start cell, current, ${node.expression}"
                    coordinate == current -> "Current cell, ${node.expression}"
                    node.isFinish -> "Finish cell"
                    coordinate in visited -> "Visited cell, ${node.expression}"
                    clickable -> "Adjacent cell, ${node.expression}. Select to follow its connector."
                    else -> "Cell showing ${node.expression}"
                },
                onClick = { onCellTap(coordinate) },
                modifier = Modifier.offset(left, top).size(width, height),
            )
        }

        val startCenter = geometry.center(CircuitCoordinate(0, 0))
        val startX = with(density) { startCenter.x.toDp() }
        val startY = with(density) {
            (startCenter.y - geometry.radius - max(12f, 20f * geometry.scale)).toDp()
        }
        Text(
            text = "START",
            color = ElectricGreen,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .offset(startX - 30.dp, startY - 12.dp)
                .alpha(if (current.row == 0 && current.column == 0) 1f else 0.72f),
        )
    }
}

@Composable
private fun CircuitHexCell(
    expression: String,
    state: CircuitCellState,
    radiusPx: Float,
    glowPaddingPx: Float,
    depthPx: Float,
    focusedEnabled: Boolean,
    animationsEnabled: Boolean,
    fastPhase: Float,
    slowPhase: Float,
    glowAlpha: Float,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val density = LocalDensity.current
    val fontSize = with(density) {
        (radiusPx * if (expression.length >= 8) 0.31f else 0.39f).toSp()
    }

    Box(
        modifier = modifier
            .semantics {
                this.contentDescription = contentDescription
                if (focusedEnabled) role = Role.Button
            }
            .clickable(
                enabled = focusedEnabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, glowPaddingPx + radiusPx)
            val topPath = pointyHexPath(center, radiusPx)
            val topColors = when (state) {
                CircuitCellState.CURRENT -> CellCurrentTop
                CircuitCellState.START -> CellStartTop
                CircuitCellState.VISITED -> CellVisitedTop
                CircuitCellState.FINISH -> CellFinishTop
                CircuitCellState.WRONG -> CellWrongTop
                CircuitCellState.NORMAL -> CellNormalTop
            }
            val borderColor = when (state) {
                CircuitCellState.START, CircuitCellState.CURRENT, CircuitCellState.VISITED -> ElectricGreen
                CircuitCellState.FINISH -> Color(0xFFFFCC00)
                CircuitCellState.WRONG -> WrongRed
                CircuitCellState.NORMAL -> Color(0xFF4A4A5A)
            }
            val baseColor = when (state) {
                CircuitCellState.CURRENT -> Color(0xFF064E49)
                CircuitCellState.START -> Color(0xFF0A4020)
                CircuitCellState.VISITED -> Color(0xFF0B3320)
                CircuitCellState.FINISH -> Color(0xFF5F370A)
                CircuitCellState.WRONG -> Color(0xFF4C1111)
                CircuitCellState.NORMAL -> CellNormalBase
            }

            drawPath(
                path = pointyHexPath(center + Offset(4f * radiusPx / 42f, depthPx + 2f), radiusPx),
                color = Color.Black.copy(alpha = 0.62f),
            )
            drawPath(
                path = pointyHexPath(center + Offset(0f, depthPx), radiusPx),
                brush = Brush.verticalGradient(
                    colors = listOf(baseColor.copy(alpha = 0.95f), Color.Black.copy(alpha = 0.8f)),
                    startY = center.y - radiusPx,
                    endY = center.y + radiusPx + depthPx,
                ),
            )
            drawPath(
                path = pointyHexPath(center + Offset(0f, depthPx * 0.5f), radiusPx),
                color = baseColor,
            )
            drawPath(
                path = topPath,
                brush = Brush.linearGradient(
                    colors = topColors,
                    start = Offset(center.x - radiusPx, center.y - radiusPx),
                    end = Offset(center.x + radiusPx, center.y + radiusPx),
                ),
            )
            drawPath(
                path = topPath,
                color = borderColor,
                style = Stroke(
                    width = max(1.5f, if (state == CircuitCellState.CURRENT || state == CircuitCellState.START) 3f * radiusPx / 42f else 2f * radiusPx / 42f),
                    join = StrokeJoin.Round,
                ),
            )
            drawPath(
                path = pointyHexPath(center, radiusPx * 0.88f),
                color = Color.White.copy(alpha = 0.16f),
                style = Stroke(width = max(1f, radiusPx / 42f), join = StrokeJoin.Round),
            )

            if (state == CircuitCellState.CURRENT || state == CircuitCellState.START) {
                val flowScale = radiusPx / 42f
                drawPath(
                    path = topPath,
                    color = ElectricGreen.copy(alpha = glowAlpha * 0.52f),
                    style = Stroke(width = max(5f, 18f * flowScale), join = StrokeJoin.Round),
                )
                drawPath(
                    path = topPath,
                    color = ElectricMain,
                    style = Stroke(width = max(3f, 10f * flowScale), join = StrokeJoin.Round),
                )
                drawPath(
                    path = topPath,
                    color = ElectricSoft,
                    style = Stroke(
                        width = max(2f, 6f * flowScale),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(max(3f, 6f * flowScale), max(12f, 30f * flowScale)),
                            if (animationsEnabled) slowPhase else 0f,
                        ),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                drawPath(
                    path = topPath,
                    color = Color.White,
                    style = Stroke(
                        width = max(1.5f, 4f * flowScale),
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(max(2f, 4f * flowScale), max(8f, 20f * flowScale)),
                            if (animationsEnabled) fastPhase else 0f,
                        ),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                drawPath(
                    path = topPath,
                    color = ElectricCore,
                    style = Stroke(width = max(1.2f, 3f * flowScale), join = StrokeJoin.Round),
                )
            }

            if (focused) {
                drawPath(
                    path = pointyHexPath(center, radiusPx + max(3f, 4f * radiusPx / 42f)),
                    color = Color.White,
                    style = Stroke(width = max(2f, 3f * radiusPx / 42f), join = StrokeJoin.Round),
                )
            }
        }

        Text(
            text = expression,
            color = if (state == CircuitCellState.FINISH) FinishGold else Color.White,
            fontSize = fontSize,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = fontSize,
            modifier = Modifier.offset(y = with(density) { (-depthPx / 2f).toDp() }),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCircuitConnector(
    connector: CircuitConnector,
    geometry: CircuitBoardGeometry,
    powered: Boolean,
    wrong: Boolean,
    fastPhase: Float,
    slowPhase: Float,
    glowAlpha: Float,
    density: Float,
) {
    val rawStart = geometry.center(connector.first)
    val rawEnd = geometry.center(connector.second)
    val dx = rawEnd.x - rawStart.x
    val dy = rawEnd.y - rawStart.y
    val length = hypot(dx, dy).coerceAtLeast(1f)
    val shorten = geometry.radius * 0.45f
    val direction = Offset(dx / length, dy / length)
    val start = rawStart + direction * shorten
    val end = rawEnd - direction * shorten
    val scale = geometry.scale

    when {
        wrong -> drawLine(
            color = WrongRed,
            start = start,
            end = end,
            strokeWidth = max(4f, 8f * scale),
            cap = StrokeCap.Round,
        )
        powered -> {
            drawLine(
                color = ElectricGreen.copy(alpha = glowAlpha * 0.72f),
                start = start,
                end = end,
                strokeWidth = max(7f, 18f * scale),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = ElectricMain,
                start = start,
                end = end,
                strokeWidth = max(4f, 10f * scale),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = ElectricSoft,
                start = start,
                end = end,
                strokeWidth = max(2.5f, 6f * scale),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(max(3f, 6f * scale), max(12f, 30f * scale)),
                    slowPhase,
                ),
            )
            drawLine(
                color = Color.White,
                start = start,
                end = end,
                strokeWidth = max(1.8f, 4f * scale),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(max(2f, 4f * scale), max(8f, 20f * scale)),
                    fastPhase,
                ),
            )
            drawLine(
                color = ElectricCore,
                start = start,
                end = end,
                strokeWidth = max(1.3f, 3f * scale),
                cap = StrokeCap.Round,
            )
        }
        else -> drawLine(
            color = ConnectorDefault,
            start = start,
            end = end,
            strokeWidth = max(3f, 8f * scale),
            cap = StrokeCap.Round,
        )
    }

    val badgeCenter = (start + end) / 2f
    val badgeWidth = max(25f * density, 32f * scale)
    val badgeHeight = max(21f * density, 28f * scale)
    val badgeTopLeft = Offset(
        x = badgeCenter.x - badgeWidth / 2f,
        y = badgeCenter.y - badgeHeight / 2f,
    )
    val badgeBackground = when {
        wrong -> Color(0xFF7F1D1D)
        powered -> Color(0xFF0A3020)
        else -> ConnectorBadge
    }
    val badgeBorder = when {
        wrong -> WrongRed
        powered -> ElectricGreen
        else -> ConnectorBadgeBorder
    }
    val badgeText = when {
        wrong -> Color.White
        powered -> ElectricGreen
        else -> ConnectorValue
    }
    val corner = max(4f * density, 6f * scale)

    drawRoundRect(
        color = badgeBackground,
        topLeft = badgeTopLeft,
        size = Size(badgeWidth, badgeHeight),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner),
    )
    drawRoundRect(
        color = badgeBorder,
        topLeft = badgeTopLeft,
        size = Size(badgeWidth, badgeHeight),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner, corner),
        style = Stroke(width = max(1.5f * density, 2f * scale)),
    )

    val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(
            (badgeText.alpha * 255).toInt(),
            (badgeText.red * 255).toInt(),
            (badgeText.green * 255).toInt(),
            (badgeText.blue * 255).toInt(),
        )
        textAlign = android.graphics.Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(
            android.graphics.Typeface.DEFAULT,
            android.graphics.Typeface.BOLD,
        )
        textSize = max(12f * density, 14f * scale)
    }
    val textMetrics = textPaint.fontMetrics
    drawContext.canvas.nativeCanvas.drawText(
        connector.value.toString(),
        badgeCenter.x,
        badgeCenter.y - (textMetrics.ascent + textMetrics.descent) / 2f,
        textPaint,
    )
}

private fun pointyHexPath(center: Offset, radius: Float): Path {
    val halfWidth = radius * sqrt(3f) / 2f
    val quarterHeight = radius / 2f
    return Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + halfWidth, center.y - quarterHeight)
        lineTo(center.x + halfWidth, center.y + quarterHeight)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - halfWidth, center.y + quarterHeight)
        lineTo(center.x - halfWidth, center.y - quarterHeight)
        close()
    }
}

internal fun circuitEdgeKey(first: CircuitCoordinate, second: CircuitCoordinate): String =
    listOf(first, second)
        .sortedWith(compareBy({ it.row }, { it.column }))
        .joinToString("|") { "${it.row},${it.column}" }

internal fun isCircuitAdjacent(first: CircuitCoordinate, second: CircuitCoordinate): Boolean {
    val rowDistance = abs(first.row - second.row)
    val columnDistance = abs(first.column - second.column)
    return rowDistance <= 1 && columnDistance <= 1 && rowDistance + columnDistance > 0
}
