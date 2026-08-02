package com.maxpuzzles.fire.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxpuzzles.fire.data.DotColourStroke
import com.maxpuzzles.fire.data.DotColourStrokeSampler
import com.maxpuzzles.fire.data.DotColouringInteractionPolicy
import com.maxpuzzles.fire.data.DotColouringProgress
import com.maxpuzzles.fire.data.DotColourRegion
import com.maxpuzzles.fire.data.DotCoverageEvaluator
import com.maxpuzzles.fire.data.DotCoverageMask
import com.maxpuzzles.fire.data.DotPuzzle
import com.maxpuzzles.fire.data.DotResources
import com.maxpuzzles.fire.data.DotSubitizingChallenge
import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlin.math.hypot

private enum class ParityColourMode(val title: String, val shortTitle: String) {
    TAP("Tap to colour", "Tap"),
    SHADE("Shade it yourself", "Shade"),
}

private data class DotMaskBitmap(
    val region: DotColourRegion,
    val bitmap: Bitmap,
) {
    fun contains(point: NormalizedPoint): Boolean {
        if (point.x !in 0f..1f || point.y !in 0f..1f) return false
        val x = (point.x * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val y = (point.y * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
        return AndroidColor.alpha(bitmap.getPixel(x, y)) > 24
    }

    fun coverageMask(gridSize: Int = 30): DotCoverageMask {
        val occupied = BooleanArray(gridSize * gridSize)
        repeat(gridSize) { row ->
            repeat(gridSize) { column ->
                val point = NormalizedPoint((column + 0.5f) / gridSize, (row + 0.5f) / gridSize)
                occupied[row * gridSize + column] = contains(point)
            }
        }
        return DotCoverageMask(gridSize, occupied)
    }
}

@Composable
internal fun DotSemanticColouringScreen(
    puzzle: DotPuzzle,
    store: PlayerStore,
    onDone: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val masks = remember(puzzle.id) {
        puzzle.colours.map { region ->
            DotMaskBitmap(
                region,
                BitmapFactory.decodeResource(context.resources, DotResources.id(region.maskResource)),
            )
        }
    }
    val coverageMasks = remember(masks) { masks.associate { it.region.id to it.coverageMask() } }
    val restoredCompleted = remember(puzzle.id) {
        store.colouredDotRegions(puzzle.id).mapNotNull(String::toIntOrNull).toSet()
    }
    var strokes by remember(puzzle.id) { mutableStateOf(store.dotColourStrokes(puzzle.id)) }
    val restoredShaded = remember(strokes, coverageMasks) {
        puzzle.colours.mapNotNull { region ->
            val mask = coverageMasks[region.id] ?: return@mapNotNull null
            val coverage = DotCoverageEvaluator.coverage(strokes.filter { it.regionID == region.id }, mask)
            region.id.takeIf { coverage >= DotCoverageEvaluator.COMPLETION_THRESHOLD }
        }.toSet()
    }
    var progress by remember(puzzle.id) {
        mutableStateOf(
            DotColouringProgress(
                requiredRegionIDs = puzzle.colours.mapTo(mutableSetOf(), DotColourRegion::id),
                tapFilledRegionIDs = restoredCompleted - restoredShaded,
                shadedRegionIDs = restoredShaded,
            ),
        )
    }
    var modeName by rememberSaveable(puzzle.id) { mutableStateOf(ParityColourMode.TAP.name) }
    val mode = ParityColourMode.entries.firstOrNull { it.name == modeName } ?: ParityColourMode.TAP
    var selectedSwatchID by rememberSaveable(puzzle.id) { mutableIntStateOf(puzzle.colours.firstOrNull()?.id ?: 1) }
    var message by rememberSaveable(puzzle.id) { mutableStateOf<String?>(null) }
    var wrongRegionID by rememberSaveable(puzzle.id) { mutableStateOf<Int?>(null) }
    var activeStroke by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    var nextStrokeID by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showLeaveConfirmation by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(wrongRegionID) {
        if (wrongRegionID != null) {
            kotlinx.coroutines.delay(650)
            wrongRegionID = null
        }
    }

    fun persist() {
        store.saveColouredDotRegions(puzzle.id, progress.completedRegionIDs)
        store.saveDotColourStrokes(puzzle.id, strokes)
    }

    fun regionAt(point: NormalizedPoint, labelRadius: Float = 0.06f): Int? {
        masks.firstOrNull { it.contains(point) }?.let { return it.region.id }
        return puzzle.colours.firstOrNull { region ->
            region.labelPoints.any { hypot(point.x - it.x, point.y - it.y) <= labelRadius }
        }?.id
    }

    fun applyTap(regionID: Int?) {
        if (regionID == null) {
            message = "Try a numbered space inside the picture."
            return
        }
        if (!DotColouringInteractionPolicy.accepts(selectedSwatchID, regionID)) {
            wrongRegionID = regionID
            message = "That space says $regionID. Choose the pot with $regionID dots."
            return
        }
        progress = progress.recordTap(regionID)
        wrongRegionID = null
        message = if (progress.isComplete) {
            "Brilliant colouring—your picture is finished!"
        } else {
            "Great match! Choose another numbered pot."
        }
        persist()
    }

    fun beginShade(point: NormalizedPoint): Boolean {
        val regionID = regionAt(point, 0f)
        if (!DotColouringInteractionPolicy.accepts(selectedSwatchID, regionID)) {
            wrongRegionID = regionID
            message = regionID?.let { "That space is number $it. Choose its matching pot first." }
                ?: "Start inside a numbered part of the picture."
            return false
        }
        wrongRegionID = null
        message = "Keep shading—your pencil stays inside colour $selectedSwatchID."
        return true
    }

    fun commitShade() {
        val regionMask = masks.firstOrNull { it.region.id == selectedSwatchID }
        val completedStroke = DotColourStroke(
            id = nextStrokeID++,
            regionID = selectedSwatchID,
            swatchID = selectedSwatchID,
            points = activeStroke,
        )
        activeStroke = emptyList()
        if (regionMask == null || !DotColouringInteractionPolicy.isMeaningfulStroke(completedStroke, regionMask::contains)) {
            message = "Make a longer shading stroke inside the numbered space."
            return
        }
        strokes = DotColourStrokeSampler.bounded(strokes + completedStroke)
        val coverage = coverageMasks[selectedSwatchID]?.let { mask ->
            DotCoverageEvaluator.coverage(strokes.filter { it.regionID == selectedSwatchID }, mask)
        } ?: 0f
        val before = progress.completedRegionIDs
        progress = progress.recordStroke(selectedSwatchID, coverage)
        message = when {
            progress.isComplete -> "Beautiful shading—your picture is ready!"
            selectedSwatchID in progress.completedRegionIDs && selectedSwatchID !in before ->
                "Colour $selectedSwatchID is shaded. Choose another pot."
            else -> "Keep shading colour $selectedSwatchID—about ${(coverage * 100).toInt().coerceAtMost(99)}% covered."
        }
        persist()
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFF122445), Color(0xFF071020)),
                ),
            ),
    ) {
        val landscape = maxWidth > maxHeight
        val portraitCanvasSide = minOf(maxWidth - 24.dp, maxHeight * 0.50f)
        Column(
            Modifier.fillMaxSize().padding(horizontal = if (landscape) 16.dp else 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (landscape) 10.dp else 12.dp),
        ) {
            DotColouringHeader(
                puzzle = puzzle,
                progress = progress,
                onClose = { showLeaveConfirmation = true },
                onFinish = { if (progress.isComplete) onDone(store.markDotPuzzleComplete(puzzle.id)) },
            )
            if (landscape) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                        val canvasSide = minOf(maxWidth, maxHeight)
                        DotColourCanvas(
                            puzzle = puzzle,
                            mode = mode,
                            progress = progress,
                            strokes = strokes,
                            activeStroke = activeStroke,
                            activeSwatchID = selectedSwatchID,
                            wrongRegionID = wrongRegionID,
                            onTap = ::applyTap,
                            onTapPoint = { applyTap(regionAt(it)) },
                            onShadeStart = { point ->
                                if (beginShade(point)) activeStroke = listOf(point)
                            },
                            onShadePoint = { point ->
                                val mask = masks.firstOrNull { it.region.id == selectedSwatchID }
                                if (mask?.contains(point) == true) {
                                    activeStroke = DotColourStrokeSampler.append(activeStroke, point)
                                }
                            },
                            onShadeEnd = ::commitShade,
                            modifier = Modifier.align(Alignment.Center).size(canvasSide),
                        )
                    }
                    DotColourControlPanel(
                        puzzle = puzzle,
                        mode = mode,
                        selectedSwatchID = selectedSwatchID,
                        progress = progress,
                        message = message,
                        compact = false,
                        onMode = { modeName = it.name; message = null; wrongRegionID = null },
                        onSwatch = { selectedSwatchID = it; message = "Find every space marked $it." },
                        onReset = {
                            progress = DotColouringProgress(puzzle.colours.mapTo(mutableSetOf(), DotColourRegion::id))
                            strokes = emptyList()
                            activeStroke = emptyList()
                            selectedSwatchID = puzzle.colours.firstOrNull()?.id ?: 1
                            message = "Fresh canvas—start with pot 1."
                            store.resetDotColouring(puzzle.id)
                        },
                        modifier = Modifier.widthIn(min = 250.dp, max = 350.dp),
                    )
                }
            } else {
                DotColourCanvas(
                    puzzle = puzzle,
                    mode = mode,
                    progress = progress,
                    strokes = strokes,
                    activeStroke = activeStroke,
                    activeSwatchID = selectedSwatchID,
                    wrongRegionID = wrongRegionID,
                    onTap = ::applyTap,
                    onTapPoint = { applyTap(regionAt(it)) },
                    onShadeStart = { point -> if (beginShade(point)) activeStroke = listOf(point) },
                    onShadePoint = { point ->
                        val mask = masks.firstOrNull { it.region.id == selectedSwatchID }
                        if (mask?.contains(point) == true) activeStroke = DotColourStrokeSampler.append(activeStroke, point)
                    },
                    onShadeEnd = ::commitShade,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(portraitCanvasSide),
                )
                DotColourControlPanel(
                    puzzle = puzzle,
                    mode = mode,
                    selectedSwatchID = selectedSwatchID,
                    progress = progress,
                    message = message,
                    compact = true,
                    onMode = { modeName = it.name; message = null; wrongRegionID = null },
                    onSwatch = { selectedSwatchID = it; message = "Find every space marked $it." },
                    onReset = {
                        progress = DotColouringProgress(puzzle.colours.mapTo(mutableSetOf(), DotColourRegion::id))
                        strokes = emptyList()
                        activeStroke = emptyList()
                        selectedSwatchID = puzzle.colours.firstOrNull()?.id ?: 1
                        message = "Fresh canvas—start with pot 1."
                        store.resetDotColouring(puzzle.id)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showLeaveConfirmation) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirmation = false },
            title = { Text("Leave colouring?") },
            text = { Text("Your colouring is saved. You can finish it next time.") },
            confirmButton = {
                TextButton(onClick = { persist(); showLeaveConfirmation = false; onClose() }) {
                    Text("Leave for now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirmation = false }) { Text("Keep colouring") }
            },
        )
    }
}

@Composable
private fun DotColouringHeader(
    puzzle: DotPuzzle,
    progress: DotColouringProgress,
    onClose: () -> Unit,
    onFinish: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(44.dp).background(Color.White.copy(alpha = 0.12f), CircleShape),
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Close colouring", tint = Color.White)
        }
        Column(Modifier.weight(1f)) {
            Text("Colour your ${puzzle.title.lowercase()}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text(
                "${progress.completedCount} of ${progress.requiredCount} colours used",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 13.sp,
            )
        }
        Button(
            onClick = onFinish,
            enabled = progress.isComplete,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaxColors.Teal,
                contentColor = Color(0xFF071020),
                disabledContainerColor = Color.White.copy(alpha = 0.10f),
                disabledContentColor = Color.White.copy(alpha = 0.55f),
            ),
            modifier = Modifier.heightIn(min = 44.dp),
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Finished", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DotColourCanvas(
    puzzle: DotPuzzle,
    mode: ParityColourMode,
    progress: DotColouringProgress,
    strokes: List<DotColourStroke>,
    activeStroke: List<NormalizedPoint>,
    activeSwatchID: Int,
    wrongRegionID: Int?,
    onTap: (Int?) -> Unit,
    onTapPoint: (NormalizedPoint) -> Unit,
    onShadeStart: (NormalizedPoint) -> Unit,
    onShadePoint: (NormalizedPoint) -> Unit,
    onShadeEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFFFFFDF7))
            .border(3.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(24.dp)),
    ) {
        progress.tapFilledRegionIDs.forEach { regionID ->
            val region = puzzle.colours.firstOrNull { it.id == regionID } ?: return@forEach
            Image(
                painter = painterResource(DotResources.id(region.maskResource)),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                colorFilter = ColorFilter.tint(Color(AndroidColor.parseColor(region.hex))),
                modifier = Modifier.fillMaxSize(),
            )
        }
        Canvas(Modifier.fillMaxSize()) {
            val allStrokes = strokes + activeStroke.takeIf { it.isNotEmpty() }?.let {
                listOf(DotColourStroke(Long.MAX_VALUE, -1, -1, it))
            }.orEmpty()
            allStrokes.forEach { stroke ->
                if (stroke.points.size < 2) return@forEach
                val swatchID = if (stroke.id == Long.MAX_VALUE) activeSwatchID else stroke.swatchID
                val colour = puzzle.colours.firstOrNull { it.id == swatchID }?.hex
                    ?.let { Color(AndroidColor.parseColor(it)) } ?: Color.Transparent
                val path = Path().apply {
                    moveTo(stroke.points.first().x * size.width, stroke.points.first().y * size.height)
                    stroke.points.drop(1).forEach { lineTo(it.x * size.width, it.y * size.height) }
                }
                drawPath(path, colour.copy(alpha = 0.92f), style = Stroke(size.minDimension * stroke.normalizedLineWidth, cap = StrokeCap.Round))
            }
        }
        Image(
            painter = painterResource(DotResources.id(puzzle.artResource)),
            contentDescription = "Colour by numbers picture of ${puzzle.title}",
            contentScale = ContentScale.FillBounds,
            colorFilter = ColorFilter.tint(Color(0xFF172033)),
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(puzzle.id, mode) {
                    if (mode == ParityColourMode.TAP) {
                        detectTapGestures { position ->
                            val point = NormalizedPoint(position.x / size.width, position.y / size.height)
                            onTapPoint(point)
                        }
                    } else {
                        detectDragGestures(
                            onDragStart = { position -> onShadeStart(NormalizedPoint(position.x / size.width, position.y / size.height)) },
                            onDrag = { change, _ ->
                                change.consume()
                                onShadePoint(NormalizedPoint(change.position.x / size.width, change.position.y / size.height))
                            },
                            onDragEnd = onShadeEnd,
                        )
                    }
                },
        )
        puzzle.colours.filterNot { it.id in progress.completedRegionIDs }.forEach { region ->
            region.labelPoints.take(3).forEachIndexed { index, point ->
                DotSemanticLabel(
                    numeral = region.id,
                    colour = Color(AndroidColor.parseColor(region.hex)),
                    wrong = wrongRegionID == region.id,
                    enabled = mode == ParityColourMode.TAP,
                    onClick = { onTap(region.id) },
                    modifier = Modifier.offset(
                        x = maxWidth * point.x - 22.dp,
                        y = maxHeight * point.y - 22.dp,
                    ).semantics {
                        contentDescription = "Space ${region.id}, ${region.name}"
                    },
                )
            }
        }
    }
}

@Composable
private fun DotSemanticLabel(
    numeral: Int,
    colour: Color,
    wrong: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .then(if (focused) Modifier.border(3.dp, MaxColors.Cyan, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(32.dp)
                .background(if (wrong) MaxColors.Pink else Color.White.copy(alpha = 0.90f), CircleShape)
                .border(2.dp, colour, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(numeral.toString(), color = if (wrong) Color.White else Color(0xFF172033), fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun DotColourControlPanel(
    puzzle: DotPuzzle,
    mode: ParityColourMode,
    selectedSwatchID: Int,
    progress: DotColouringProgress,
    message: String?,
    compact: Boolean,
    onMode: (ParityColourMode) -> Unit,
    onSwatch: (Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF101A35).copy(alpha = 0.96f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .padding(if (compact) 10.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 9.dp else 14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.24f), RoundedCornerShape(16.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ParityColourMode.entries.forEach { candidate ->
                Button(
                    onClick = { onMode(candidate) },
                    shape = RoundedCornerShape(13.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (mode == candidate) MaxColors.Teal else Color.White.copy(alpha = 0.07f),
                        contentColor = if (mode == candidate) Color(0xFF071020) else Color.White.copy(alpha = 0.78f),
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                ) {
                    Icon(if (candidate == ParityColourMode.TAP) Icons.Rounded.TouchApp else Icons.Rounded.Draw, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text(candidate.shortTitle, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
        ) {
            puzzle.colours.forEach { region ->
                val selected = region.id == selectedSwatchID
                Column(
                    Modifier
                        .width(if (compact) 62.dp else 76.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button) { onSwatch(region.id) }
                        .semantics { contentDescription = "Colour ${region.id}, ${region.name}" }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(if (compact) 48.dp else 58.dp)
                            .background(Color(AndroidColor.parseColor(region.hex)), CircleShape)
                            .border(if (selected) 4.dp else 1.5.dp, if (selected) Color.White else Color.White.copy(alpha = 0.30f), CircleShape),
                    ) {
                        DotQuantityPattern(region.id, Modifier.fillMaxSize().padding(10.dp))
                    }
                    Text(
                        if (region.isBackground) "Background" else "Colour ${region.id}",
                        color = Color.White.copy(alpha = if (selected) 1f else 0.72f),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(
                if (mode == ParityColourMode.TAP) Icons.Rounded.TouchApp else Icons.Rounded.Draw,
                contentDescription = null,
                tint = puzzle.colours.firstOrNull { it.id == selectedSwatchID }?.hex
                    ?.let { Color(AndroidColor.parseColor(it)) } ?: MaxColors.Teal,
            )
            Text(
                message ?: if (mode == ParityColourMode.TAP) {
                    "Choose a colour pot, then tap a space with the same number."
                } else {
                    "Choose a pot, then colour its space with your finger or stylus."
                },
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            if (progress.completedCount > 0 || progress.shadedRegionIDs.isNotEmpty()) {
                TextButton(onClick = onReset, modifier = Modifier.heightIn(min = 44.dp)) {
                    Text("Reset", color = MaxColors.Teal, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DotQuantityPattern(quantity: Int, modifier: Modifier = Modifier) {
    Box(modifier) {
        DotSubitizingChallenge.pattern(quantity).forEach { point ->
            Box(
                Modifier
                    .size(7.dp)
                    .offset(x = 22.dp * point.x - 3.5.dp, y = 22.dp * point.y - 3.5.dp)
                    .background(Color(0xFF071020), CircleShape),
            )
        }
    }
}
