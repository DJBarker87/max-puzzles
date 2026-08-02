package com.maxpuzzles.fire.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.data.DotCatalog
import com.maxpuzzles.fire.data.DotColourMode
import com.maxpuzzles.fire.data.DotInteractionMode
import com.maxpuzzles.fire.data.DotPuzzle
import com.maxpuzzles.fire.data.DotNumberLabelLayout
import com.maxpuzzles.fire.data.DotTier
import com.maxpuzzles.fire.data.DotResources
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.ScreenHeader
import com.maxpuzzles.fire.ui.SecondaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.rememberGameFeedback
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.hypot

private enum class DotPage { GALLERY, CONNECT, COLOUR, SUBITIZE, NUMBER_WRITE }

@Composable
fun DotToDotModuleScreen(
    store: PlayerStore,
    soundEnabled: Boolean,
    onPuzzleComplete: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val puzzles = remember { DotCatalog.load(context) }
    var pageName by rememberSaveable { mutableStateOf(DotPage.GALLERY.name) }
    var tierName by rememberSaveable { mutableStateOf(DotTier.FIRST_DOTS.name) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var interactionName by rememberSaveable { mutableStateOf(DotInteractionMode.TAP.name) }
    var colourModeName by rememberSaveable { mutableStateOf(DotColourMode.TAP.name) }
    val selected = selectedId?.let { id -> puzzles.firstOrNull { it.id == id } }
    val page = DotPage.entries.firstOrNull { it.name == pageName } ?: DotPage.GALLERY
    val tier = DotTier.entries.firstOrNull { it.name == tierName } ?: DotTier.FIRST_DOTS
    val interaction = DotInteractionMode.entries.firstOrNull { it.name == interactionName }
        ?: DotInteractionMode.TAP
    val colourMode = DotColourMode.entries.firstOrNull { it.name == colourModeName }
        ?: DotColourMode.TAP

    when (page) {
        DotPage.GALLERY -> DotGallery(
            puzzles = puzzles,
            completed = store.completedDotPuzzleIds(),
            tier = tier,
            interaction = interaction,
            onTier = { tierName = it.name },
            onInteraction = { interactionName = it.name },
            onSelect = {
                selectedId = it.id
                pageName = if (store.completedDotPuzzleIds().size > 0 &&
                    store.completedDotPuzzleIds().size % 3 == 0
                ) {
                    DotPage.SUBITIZE.name
                } else {
                    DotPage.CONNECT.name
                }
            },
            onBack = onBack,
        )
        DotPage.CONNECT -> selected?.let { puzzle ->
            DotConnectionGame(
                puzzle = puzzle,
                interaction = interaction,
                store = store,
                soundEnabled = soundEnabled,
                onComplete = {
                    if (puzzle.id !in store.completedDotPuzzleIds()) onPuzzleComplete()
                    store.markDotPuzzleComplete(puzzle.id)
                },
                onColour = { pageName = DotPage.COLOUR.name },
                onNumberWrite = { pageName = DotPage.NUMBER_WRITE.name },
                onBack = { pageName = DotPage.GALLERY.name },
            )
        } ?: run { pageName = DotPage.GALLERY.name }
        DotPage.COLOUR -> selected?.let { puzzle ->
            DotColouringScreen(
                puzzle = puzzle,
                mode = colourMode,
                initialRegions = store.colouredDotRegions(puzzle.id).mapNotNull(String::toIntOrNull).toSet(),
                onMode = { colourModeName = it.name },
                onSave = { store.saveColouredDotRegions(puzzle.id, it) },
                onBack = { pageName = DotPage.GALLERY.name },
            )
        } ?: run { pageName = DotPage.GALLERY.name }
        DotPage.SUBITIZE -> SubitizingBridge(
            count = ((store.completedDotPuzzleIds().size * 7) % 9) + 2,
            soundEnabled = soundEnabled,
            onContinue = { pageName = DotPage.CONNECT.name },
            onBack = { pageName = DotPage.GALLERY.name },
        )
        DotPage.NUMBER_WRITE -> selected?.let { puzzle ->
            DotNumberWritingBridge(
                number = puzzle.tier.maxNumber % 10,
                soundEnabled = soundEnabled,
                onContinue = { pageName = DotPage.GALLERY.name },
                onBack = { pageName = DotPage.CONNECT.name },
            )
        } ?: run { pageName = DotPage.GALLERY.name }
    }
}

@Composable
private fun DotGallery(
    puzzles: List<DotPuzzle>,
    completed: Set<String>,
    tier: DotTier,
    interaction: DotInteractionMode,
    onTier: (DotTier) -> Unit,
    onInteraction: (DotInteractionMode) -> Unit,
    onSelect: (DotPuzzle) -> Unit,
    onBack: () -> Unit,
) {
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Dot-to-Dot Discovery", onBack)
            Text(
                "${completed.size} of 84 pictures complete",
                color = MaxColors.TextSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                DotInteractionMode.entries.forEach { mode ->
                    FilterChip(
                        selected = interaction == mode,
                        onClick = { onInteraction(mode) },
                        label = { Text(mode.label) },
                        leadingIcon = {
                            Icon(
                                if (mode == DotInteractionMode.TAP) Icons.Rounded.TouchApp else Icons.Rounded.Palette,
                                contentDescription = null,
                            )
                        },
                    )
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                DotTier.entries.forEach { option ->
                    item(key = "tier-${option.name}") {
                        GameCard(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onTier(option) }
                                .border(
                                    if (tier == option) 3.dp else 1.dp,
                                    if (tier == option) MaxColors.Cyan else Color.Transparent,
                                    RoundedCornerShape(24.dp),
                                ),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(option.title, fontWeight = FontWeight.ExtraBold)
                                Text(option.subtitle, color = MaxColors.TextSecondary)
                            }
                        }
                    }
                }
                items(puzzles.filter { it.tier == tier }, key = DotPuzzle::id) { puzzle ->
                    val artId = drawableId(puzzle.artResource)
                    GameCard(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(puzzle) }
                            .semantics {
                                contentDescription = "${puzzle.title}, numbers 1 to ${puzzle.tier.maxNumber}"
                            },
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box {
                                Image(
                                    painter = painterResource(artId),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                )
                                if (puzzle.id in completed) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Complete",
                                        tint = Color.White,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .background(MaxColors.Primary, CircleShape)
                                            .padding(6.dp),
                                    )
                                }
                            }
                            Text(
                                "${puzzle.emoji} ${puzzle.title}",
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DotConnectionGame(
    puzzle: DotPuzzle,
    interaction: DotInteractionMode,
    store: PlayerStore,
    soundEnabled: Boolean,
    onComplete: () -> Unit,
    onColour: () -> Unit,
    onNumberWrite: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val modeKey = interaction.name.lowercase()
    var nextIndex by rememberSaveable(puzzle.id, interaction) {
        mutableIntStateOf(store.dotProgress(puzzle.id, modeKey).coerceIn(0, puzzle.points.lastIndex))
    }
    var message by rememberSaveable(puzzle.id, interaction) {
        mutableStateOf(if (nextIndex == 0) "Start at dot 1" else "Welcome back—keep going")
    }
    var recorded by rememberSaveable(puzzle.id) { mutableStateOf(false) }
    var showRestartDialog by rememberSaveable(puzzle.id, interaction) { mutableStateOf(false) }
    val complete = nextIndex >= puzzle.points.size
    val feedback = rememberGameFeedback(soundEnabled)
    val speaker = rememberNumberSpeaker()

    fun advance() {
        if (complete) return
        nextIndex++
        if (nextIndex >= puzzle.points.size) {
            message = "${puzzle.title} complete!"
            feedback.complete()
            store.clearDotProgress(puzzle.id, modeKey)
        } else {
            message = "Great—keep going"
            feedback.correct()
            store.saveDotProgress(puzzle.id, modeKey, nextIndex)
        }
    }

    LaunchedEffect(complete) {
        if (complete && !recorded) {
            recorded = true
            onComplete()
        }
    }
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(puzzle.title, onBack)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (complete) message else "$message · ${interaction.label}",
                    color = if (complete) MaxColors.Gold else MaxColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                if (!complete) {
                    IconButton(onClick = {
                        message = "Find number ${nextIndex + 1}"
                        speaker.speak("Find number ${nextIndex + 1}")
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Hear the next number")
                    }
                }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .padding(12.dp)
                    .aspectRatio(1f),
            ) {
                val dotSize = 44.dp
                val labelPositions = DotNumberLabelLayout.positions(
                    puzzle.points,
                    maxWidth.value,
                    maxHeight.value,
                    dotSize.value,
                )
                Image(
                    painter = painterResource(drawableId(puzzle.artResource)),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    alpha = if (complete) 1f else 0.13f,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)),
                )
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .then(
                            if (interaction == DotInteractionMode.TRACE && !complete) {
                                Modifier.pointerInputTrace(puzzle, nextIndex, ::advance)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    val finished = nextIndex.coerceAtMost(puzzle.points.size)
                    if (finished > 1) {
                        val path = Path()
                        puzzle.points.take(finished).forEachIndexed { index, point ->
                            val offset = Offset(point.x * size.width, point.y * size.height)
                            if (index == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
                        }
                        drawPath(path, MaxColors.Cyan, style = Stroke(8f, cap = StrokeCap.Round))
                    }
                    if (!complete) {
                        puzzle.points.forEachIndexed { index, point ->
                            val anchor = Offset(point.x * size.width, point.y * size.height)
                            val label = Offset(
                                labelPositions[index].x * size.width,
                                labelPositions[index].y * size.height,
                            )
                            if (hypot(anchor.x - label.x, anchor.y - label.y) > 5f) {
                                drawLine(
                                    Color.White.copy(alpha = 0.62f),
                                    anchor,
                                    label,
                                    strokeWidth = 2f,
                                    cap = StrokeCap.Round,
                                )
                            }
                            drawCircle(MaxColors.Cyan, radius = 4f, center = anchor)
                        }
                    }
                }
                if (!complete) {
                    puzzle.points.forEachIndexed { index, _ ->
                        val visited = index < nextIndex
                        val label = labelPositions[index]
                        Button(
                            onClick = {
                                if (interaction == DotInteractionMode.TAP && index == nextIndex) {
                                    advance()
                                } else if (!visited && interaction == DotInteractionMode.TAP) {
                                    feedback.incorrect()
                                    message = "Find dot ${nextIndex + 1} next"
                                }
                            },
                            enabled = interaction == DotInteractionMode.TAP && !visited,
                            shape = CircleShape,
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (index == nextIndex) MaxColors.Gold else MaxColors.SpaceRaised,
                                contentColor = if (index == nextIndex) MaxColors.SpaceDark else MaxColors.TextPrimary,
                                disabledContainerColor = if (visited) MaxColors.Cyan else MaxColors.SpaceRaised,
                                disabledContentColor = if (visited) MaxColors.SpaceDark else MaxColors.TextPrimary,
                            ),
                            modifier = Modifier
                                .size(dotSize)
                                .offset(
                                    x = maxWidth * label.x - dotSize / 2,
                                    y = maxHeight * label.y - dotSize / 2,
                                )
                                .zIndex(if (index == nextIndex) 3f else if (visited) 1f else 2f)
                                .semantics { contentDescription = "Dot ${index + 1}" },
                        ) {
                            Text("${index + 1}", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                if (complete) {
                    PrimaryAction("Colour it", onColour, Modifier.fillMaxWidth(), color = MaxColors.Purple)
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SecondaryAction("More pictures", onBack, Modifier.weight(1f))
                        SecondaryAction("Write a number", onNumberWrite, Modifier.weight(1f))
                    }
                } else {
                    SecondaryAction(
                        "Start again",
                        {
                            if (nextIndex > 0) showRestartDialog = true
                        },
                        Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
    if (showRestartDialog) {
        AlertDialog(
            onDismissRequest = { showRestartDialog = false },
            title = { Text("Start this picture again?") },
            text = { Text("Your connected dots for this mode will be cleared.") },
            confirmButton = {
                TextButton(onClick = {
                    nextIndex = 0
                    recorded = false
                    message = "Start at dot 1"
                    store.clearDotProgress(puzzle.id, modeKey)
                    showRestartDialog = false
                }) { Text("Start again") }
            },
            dismissButton = { TextButton(onClick = { showRestartDialog = false }) { Text("Keep going") } },
        )
    }
}

private fun Modifier.pointerInputTrace(
    puzzle: DotPuzzle,
    nextIndex: Int,
    advance: () -> Unit,
): Modifier = this.then(
    Modifier.pointerInput(puzzle.id, nextIndex) {
        detectDragGestures(
            onDragStart = { position ->
                val current = puzzle.points.getOrNull(nextIndex) ?: return@detectDragGestures
                val target = Offset(current.x * size.width, current.y * size.height)
                if (hypot(position.x - target.x, position.y - target.y) <= 64f) advance()
            },
            onDrag = { change, _ ->
                change.consume()
                val current = puzzle.points.getOrNull(nextIndex) ?: return@detectDragGestures
                val target = Offset(current.x * size.width, current.y * size.height)
                if (hypot(change.position.x - target.x, change.position.y - target.y) <= 64f) advance()
            },
        )
    },
)

@Composable
private fun DotColouringScreen(
    puzzle: DotPuzzle,
    mode: DotColourMode,
    initialRegions: Set<Int>,
    onMode: (DotColourMode) -> Unit,
    onSave: (Set<Int>) -> Unit,
    onBack: () -> Unit,
) {
    var filledCsv by rememberSaveable(puzzle.id) { mutableStateOf(initialRegions.sorted().joinToString(",")) }
    var zoom by rememberSaveable(puzzle.id) { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        zoom = (zoom * zoomChange).coerceIn(1f, 3f)
        pan += panChange
    }
    val filled = filledCsv.split(",").mapNotNull(String::toIntOrNull).toSet()

    fun fillRegion(regionID: Int) {
        val updated = filled + regionID
        filledCsv = updated.sorted().joinToString(",")
        onSave(updated)
    }

    fun fillNearest(position: Offset, width: Float, height: Float) {
        val nearest = puzzle.colours
            .filterNot { it.id in filled }
            .flatMap { region -> region.labelPoints.map { region to it } }
            .minByOrNull { (_, point) ->
                hypot(position.x - point.x * width, position.y - point.y * height)
            }
            ?.first ?: return
        fillRegion(nearest.id)
    }

    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Colour ${puzzle.title}", onBack)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                DotColourMode.entries.forEach { option ->
                    FilterChip(
                        selected = mode == option,
                        onClick = { onMode(option) },
                        label = { Text(option.label) },
                    )
                }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .padding(12.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .graphicsLayer(
                        scaleX = zoom,
                        scaleY = zoom,
                        translationX = pan.x,
                        translationY = pan.y,
                    )
                    .transformable(transformState)
                    .then(
                        Modifier.pointerInput(puzzle.id, mode, filledCsv) {
                            if (mode == DotColourMode.TAP) {
                                detectTapGestures { fillNearest(it, size.width.toFloat(), size.height.toFloat()) }
                            } else {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    fillNearest(change.position, size.width.toFloat(), size.height.toFloat())
                                }
                            }
                        },
                    ),
            ) {
                puzzle.colours.filter { it.id in filled }.forEach { region ->
                    Image(
                        painter = painterResource(drawableId(region.maskResource)),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        colorFilter = ColorFilter.tint(Color(android.graphics.Color.parseColor(region.hex))),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Image(
                    painter = painterResource(drawableId(puzzle.artResource)),
                    contentDescription = "Colouring picture of ${puzzle.title}",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize(),
                )
                puzzle.colours.filterNot { it.id in filled }.forEach { region ->
                    region.labelPoints.take(3).forEachIndexed { index, point ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .offset(
                                    x = maxWidth * point.x - 24.dp,
                                    y = maxHeight * point.y - 24.dp,
                                )
                                .clip(CircleShape)
                                .clickable { fillRegion(region.id) }
                                .semantics {
                                    contentDescription = "Space ${region.id}, ${region.name}"
                                },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color.White.copy(alpha = 0.92f), CircleShape)
                                    .border(
                                        2.dp,
                                        Color(android.graphics.Color.parseColor(region.hex)),
                                        CircleShape,
                                    ),
                            ) {
                                Text(
                                    region.id.toString(),
                                    color = MaxColors.SpaceDark,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }
            Text(
                if (filled.size == puzzle.colours.size) "Beautiful work—every area is coloured."
                else "${filled.size} of ${puzzle.colours.size} colour areas · pinch to zoom",
                color = if (filled.size == puzzle.colours.size) MaxColors.Gold else MaxColors.TextSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(4.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                puzzle.colours.forEach { region ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(android.graphics.Color.parseColor(region.hex)))
                            .border(
                                if (region.id in filled) 3.dp else 1.dp,
                                if (region.id in filled) Color.White else Color.Transparent,
                                RoundedCornerShape(14.dp),
                            )
                            .clickable {
                                fillRegion(region.id)
                            }
                            .semantics {
                                contentDescription = "Colour ${region.id}, ${region.name}"
                            },
                    ) {
                        Text(
                            region.id.toString(),
                            color = MaxColors.SpaceDark,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DotNumberWritingBridge(
    number: Int,
    soundEnabled: Boolean,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var active by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var message by rememberSaveable { mutableStateOf("Trace the number $number, then fly on.") }
    val feedback = rememberGameFeedback(soundEnabled)
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Number Bridge", onBack)
            Text(message, textAlign = TextAlign.Center, color = MaxColors.TextSecondary, modifier = Modifier.fillMaxWidth().padding(10.dp))
            GameCard(Modifier.weight(1f).fillMaxWidth().widthIn(max = 620.dp).align(Alignment.CenterHorizontally).padding(18.dp)) {
                Canvas(
                    Modifier.fillMaxSize().pointerInput(number) {
                        detectDragGestures(
                            onDragStart = { active = listOf(it) },
                            onDrag = { change, _ ->
                                change.consume()
                                active = active + change.position
                            },
                            onDragEnd = {
                                if (active.isNotEmpty()) strokes += active
                                active = emptyList()
                            },
                        )
                    },
                ) {
                    drawContext.canvas.nativeCanvas.drawText(
                        number.toString(),
                        size.width / 2,
                        size.height * 0.78f,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.argb(95, 103, 232, 249)
                            textSize = size.minDimension * 0.78f
                            textAlign = android.graphics.Paint.Align.CENTER
                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                            style = android.graphics.Paint.Style.STROKE
                            strokeWidth = 10f
                        },
                    )
                    (strokes + listOf(active)).filter { it.size > 1 }.forEach { stroke ->
                        val path = Path().apply {
                            moveTo(stroke.first().x, stroke.first().y)
                            stroke.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(path, MaxColors.Gold, style = Stroke(18f, cap = StrokeCap.Round))
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryAction("Clear", { strokes.clear(); active = emptyList() }, Modifier.weight(1f))
                PrimaryAction("Done", {
                    if (strokes.sumOf { it.size } >= 16) {
                        feedback.complete()
                        onContinue()
                    } else {
                        feedback.incorrect()
                        message = "Trace a little more of the number first."
                    }
                }, Modifier.weight(1f), color = MaxColors.Cyan)
            }
        }
    }
}

@Composable
private fun SubitizingBridge(
    count: Int,
    soundEnabled: Boolean,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    var revealed by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf("How many stars did you see?") }
    val feedback = rememberGameFeedback(soundEnabled)
    LaunchedEffect(Unit) {
        delay(1_250)
        revealed = true
    }
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Number Flash", onBack)
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            ) {
                Text(message, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                GameCard(Modifier.fillMaxWidth().widthIn(max = 540.dp).height(260.dp)) {
                    if (!revealed) {
                        Box(Modifier.fillMaxSize()) {
                            repeat(count) { index ->
                                Text(
                                    "★",
                                    color = if (index % 2 == 0) MaxColors.Gold else MaxColors.Cyan,
                                    style = MaterialTheme.typography.displaySmall,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .offset(
                                            x = (28 + (index * 83) % 430).dp,
                                            y = (18 + (index * 57) % 180).dp,
                                        ),
                                )
                            }
                        }
                    }
                }
                if (revealed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ((count - 1)..(count + 1)).filter { it > 0 }.forEach { answer ->
                            Button(
                                onClick = {
                                    if (answer == count) {
                                        feedback.correct()
                                        message = "Yes—$count stars!"
                                        onContinue()
                                    } else {
                                        feedback.incorrect()
                                        message = "Look once more and group the stars."
                                        revealed = false
                                    }
                                },
                                modifier = Modifier.size(64.dp),
                            ) {
                                Text("$answer", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(64.dp))
                }
            }
        }
    }
}

private class NumberSpeaker(private val engine: TextToSpeech?) {
    fun speak(text: String) {
        engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "dot-hint")
    }
}

@Composable
private fun rememberNumberSpeaker(): NumberSpeaker {
    val context = LocalContext.current
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        lateinit var created: TextToSpeech
        created = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                created.language = Locale.UK
                engine = created
            }
        }
        onDispose {
            created.stop()
            created.shutdown()
            engine = null
        }
    }
    return remember(engine) { NumberSpeaker(engine) }
}

@Composable
private fun drawableId(name: String): Int {
    return remember(name) { DotResources.id(name) }
}
