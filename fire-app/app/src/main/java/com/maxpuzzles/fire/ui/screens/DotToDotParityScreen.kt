package com.maxpuzzles.fire.ui.screens

import android.speech.tts.TextToSpeech
import android.os.Bundle
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maxpuzzles.fire.R
import com.maxpuzzles.fire.data.DotCatalog
import com.maxpuzzles.fire.data.DotInteractionMode
import com.maxpuzzles.fire.data.DotPuzzle
import com.maxpuzzles.fire.data.DotResources
import com.maxpuzzles.fire.data.DotSubitizingChallenge
import com.maxpuzzles.fire.data.DotTier
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.SecondaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.rememberGameFeedback
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlinx.coroutines.delay
import java.util.Locale

private enum class DotParityPage { GALLERY, PLAY, COLOUR, COMPLETE }

@Composable
fun DotToDotParityModuleScreen(
    store: PlayerStore,
    voiceEnabled: Boolean,
    voiceVolume: Float,
    soundEffectsEnabled: Boolean,
    soundEffectsVolume: Float,
    onPuzzleComplete: () -> Unit,
    onPractiseNumber: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val puzzles = remember { DotCatalog.load(context) }
    var pageName by rememberSaveable { mutableStateOf(DotParityPage.GALLERY.name) }
    var selectedID by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTierName by rememberSaveable { mutableStateOf(DotTier.FIRST_DOTS.name) }
    var interactionName by rememberSaveable {
        mutableStateOf(store.dotInteractionMode())
    }
    var writingBreakNumeral by rememberSaveable { mutableStateOf<Int?>(null) }
    val page = DotParityPage.entries.firstOrNull { it.name == pageName } ?: DotParityPage.GALLERY
    val selected = selectedID?.let { id -> puzzles.firstOrNull { it.id == id } }
    val tier = DotTier.entries.firstOrNull { it.name == selectedTierName } ?: DotTier.FIRST_DOTS
    val interaction = DotInteractionMode.entries.firstOrNull { it.name == interactionName } ?: DotInteractionMode.TAP

    when (page) {
        DotParityPage.GALLERY -> DotParityGallery(
            puzzles = puzzles,
            completed = store.completedDotPuzzleIds(),
            tier = tier,
            interaction = interaction,
            onTier = { selectedTierName = it.name },
            onInteraction = {
                interactionName = it.name
                store.setDotInteractionMode(it)
            },
            onPuzzle = {
                selectedID = it.id
                pageName = DotParityPage.PLAY.name
            },
            onBack = onBack,
        )
        DotParityPage.PLAY -> selected?.let { puzzle ->
            DotParityPlay(
                puzzle = puzzle,
                interaction = interaction,
                store = store,
                voiceEnabled = voiceEnabled,
                voiceVolume = voiceVolume,
                soundEffectsEnabled = soundEffectsEnabled,
                soundEffectsVolume = soundEffectsVolume,
                onColour = { pageName = DotParityPage.COLOUR.name },
                onBack = { pageName = DotParityPage.GALLERY.name },
            )
        } ?: run { pageName = DotParityPage.GALLERY.name }
        DotParityPage.COLOUR -> selected?.let { puzzle ->
            DotSemanticColouringScreen(
                puzzle = puzzle,
                store = store,
                onDone = { wasNew ->
                    if (wasNew) {
                        onPuzzleComplete()
                        val completedCount = store.completedDotPuzzleIds().size
                        if (completedCount % 4 == 0) {
                            val numerals = (1..9).toList()
                            writingBreakNumeral = numerals[(completedCount / 4 - 1) % numerals.size]
                        }
                    }
                    pageName = DotParityPage.COMPLETE.name
                },
                onClose = { pageName = DotParityPage.GALLERY.name },
            )
        } ?: run { pageName = DotParityPage.GALLERY.name }
        DotParityPage.COMPLETE -> selected?.let { puzzle ->
            DotCompletionScreen(
                puzzle = puzzle,
                writingBreakNumeral = writingBreakNumeral,
                voiceEnabled = voiceEnabled,
                voiceVolume = voiceVolume,
                soundEffectsEnabled = soundEffectsEnabled,
                soundEffectsVolume = soundEffectsVolume,
                onMore = { pageName = DotParityPage.GALLERY.name },
                onAgain = {
                    store.resetDotColouring(puzzle.id)
                    store.clearDotProgress(puzzle.id, interaction.name.lowercase())
                    writingBreakNumeral = null
                    pageName = DotParityPage.PLAY.name
                },
                onPractiseNumber = onPractiseNumber,
            )
        } ?: run { pageName = DotParityPage.GALLERY.name }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DotParityGallery(
    puzzles: List<DotPuzzle>,
    completed: Set<String>,
    tier: DotTier,
    interaction: DotInteractionMode,
    onTier: (DotTier) -> Unit,
    onInteraction: (DotInteractionMode) -> Unit,
    onPuzzle: (DotPuzzle) -> Unit,
    onBack: () -> Unit,
) {
    SpaceBackground {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val contentWidth = maxWidth.coerceAtMost(960.dp)
            Column(
                Modifier
                    .width(contentWidth)
                    .fillMaxHeight()
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                DotGalleryHeader(completed.size, puzzles.size, onBack)
                DotGalleryHero()
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("How would you like to join the dots?", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DotModeButton(
                            mode = DotInteractionMode.TAP,
                            selected = interaction == DotInteractionMode.TAP,
                            onClick = { onInteraction(DotInteractionMode.TAP) },
                            modifier = Modifier.weight(1f),
                        )
                        DotModeButton(
                            mode = DotInteractionMode.TRACE,
                            selected = interaction == DotInteractionMode.TRACE,
                            onClick = { onInteraction(DotInteractionMode.TRACE) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose a number range", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DotTier.entries.forEach { option ->
                            DotTierButton(option, option == tier) { onTier(option) }
                        }
                    }
                }
                val tierPuzzles = puzzles.filter { it.tier == tier }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Picture gallery", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("${tierPuzzles.size} pictures in this number range", color = MaxColors.TextSecondary, fontSize = 13.sp)
                    }
                    Text(
                        "1–${tier.maxNumber}",
                        color = tier.accent(),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.background(tier.accent().copy(alpha = 0.13f), CircleShape).padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val columns = when {
                        maxWidth >= 900.dp -> 6
                        maxWidth >= 700.dp -> 5
                        maxWidth >= 520.dp -> 4
                        else -> 2
                    }
                    val spacing = 12.dp
                    val cardWidth = (maxWidth - spacing * (columns - 1)) / columns
                    FlowRow(
                        maxItemsInEachRow = columns,
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        tierPuzzles.forEach { puzzle ->
                            DotGalleryCard(
                                puzzle = puzzle,
                                completed = puzzle.id in completed,
                                onClick = { onPuzzle(puzzle) },
                                modifier = Modifier.width(cardWidth),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun DotGalleryHeader(completed: Int, total: Int, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp).background(MaxColors.SpaceRaised, CircleShape),
        ) { Icon(Icons.Rounded.Close, contentDescription = "Close Dot-to-Dot") }
        Column(Modifier.weight(1f)) {
            Text("Dot-to-Dot Discovery", fontSize = 23.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
            Text("Find the next number, reveal it, then colour it", color = MaxColors.TextSecondary, fontSize = 14.sp)
        }
        Row(
            Modifier.background(MaxColors.SpaceMid.copy(alpha = 0.90f), CircleShape).padding(horizontal = 12.dp).heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaxColors.Teal)
            Text("$completed/$total", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DotGalleryHero() {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaxColors.SpaceMid.copy(alpha = 0.88f))
            .border(1.dp, MaxColors.Teal.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.dot_to_dot_icon),
            contentDescription = null,
            modifier = Modifier.size(78.dp).clip(RoundedCornerShape(18.dp)),
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Can you reveal the hidden picture?", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(
                "Every dot belongs to the picture. The next number is shown and spoken, and hints keep the challenge friendly.",
                color = MaxColors.TextSecondary,
                fontSize = 14.sp,
            )
        }
    }
}

@Composable
private fun DotModeButton(
    mode: DotInteractionMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) MaxColors.Teal else MaxColors.SpaceMid.copy(alpha = 0.88f),
            contentColor = if (selected) MaxColors.SpaceDark else Color.White,
        ),
        contentPadding = PaddingValues(10.dp),
        modifier = modifier.heightIn(min = 72.dp).border(1.dp, MaxColors.Teal.copy(alpha = 0.52f), RoundedCornerShape(18.dp)),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(if (mode == DotInteractionMode.TAP) Icons.Rounded.TouchApp else Icons.Rounded.PanTool, contentDescription = null)
                Text(mode.label, fontWeight = FontWeight.Bold)
            }
            Text(
                if (mode == DotInteractionMode.TAP) "Press the next number" else "Draw from the last dot to the next",
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun DotTierButton(tier: DotTier, selected: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) tier.accent() else MaxColors.SpaceMid.copy(alpha = 0.88f),
            contentColor = if (selected) MaxColors.SpaceDark else Color.White,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        modifier = Modifier.heightIn(min = 58.dp).border(1.dp, tier.accent().copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Text(tier.title, fontWeight = FontWeight.Bold)
            Text("1–${tier.maxNumber} • ${tier.subtitle.substringBefore(" ·")}", fontSize = 12.sp)
        }
    }
}

@Composable
private fun DotGalleryCard(
    puzzle: DotPuzzle,
    completed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Column(
        modifier
            .clip(RoundedCornerShape(24.dp))
            .background(MaxColors.SpaceMid.copy(alpha = 0.86f))
            .border(
                if (focused) 3.dp else if (completed) 1.5.dp else 1.dp,
                if (focused) MaxColors.Cyan else if (completed) MaxColors.Teal.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.13f),
                RoundedCornerShape(24.dp),
            )
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "${puzzle.title}, ${puzzle.points.size} numbers${if (completed) ", completed" else ""}" }
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(20.dp)).background(
                Brush.linearGradient(
                    listOf(puzzle.primaryColour().copy(alpha = 0.30f), puzzle.secondaryColour().copy(alpha = 0.26f)),
                ),
            ),
        ) {
            DotPuzzleThumbnail(puzzle, Modifier.fillMaxSize().padding(12.dp))
            if (completed) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = "Completed",
                    tint = MaxColors.SpaceDark,
                    modifier = Modifier.align(Alignment.TopEnd).background(MaxColors.Teal, CircleShape).padding(4.dp),
                )
            }
        }
        Text(puzzle.title, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${puzzle.points.size} numbers", color = MaxColors.TextSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun DotPuzzleThumbnail(puzzle: DotPuzzle, modifier: Modifier = Modifier) {
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = 4f
            val side = minOf(size.width - inset * 2, size.height - inset * 2)
            val origin = Offset((size.width - side) / 2f, (size.height - side) / 2f)
            val points = puzzle.points.map { Offset(origin.x + it.x * side, origin.y + it.y * side) }
            if (points.size >= 3) {
                val path = Path().apply {
                    fun midpoint(a: Offset, b: Offset) = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
                    val start = midpoint(points.last(), points.first())
                    moveTo(start.x, start.y)
                    points.indices.forEach { index ->
                        val current = points[index]
                        val middle = midpoint(current, points[(index + 1) % points.size])
                        quadraticTo(current.x, current.y, middle.x, middle.y)
                    }
                    close()
                }
                drawPath(path, Brush.linearGradient(listOf(puzzle.primaryColour(), puzzle.secondaryColour())))
                drawPath(path, Color.White.copy(alpha = 0.82f), style = Stroke(2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        Image(
            painter = painterResource(DotResources.id(puzzle.artResource)),
            contentDescription = null,
            colorFilter = ColorFilter.tint(Color.White),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun DotParityPlay(
    puzzle: DotPuzzle,
    interaction: DotInteractionMode,
    store: PlayerStore,
    voiceEnabled: Boolean,
    voiceVolume: Float,
    soundEffectsEnabled: Boolean,
    soundEffectsVolume: Float,
    onColour: () -> Unit,
    onBack: () -> Unit,
) {
    val modeKey = interaction.name.lowercase()
    var currentIndex by rememberSaveable(puzzle.id, interaction) {
        mutableIntStateOf(store.dotProgress(puzzle.id, modeKey).coerceIn(0, puzzle.points.lastIndex))
    }
    var showsHint by rememberSaveable(puzzle.id, interaction) { mutableStateOf(false) }
    var statusMessage by rememberSaveable(puzzle.id, interaction) {
        mutableStateOf(if (currentIndex > 0) "Welcome back! Carry on with number ${currentIndex + 1}." else null)
    }
    var wrongIndex by rememberSaveable(puzzle.id, interaction) { mutableStateOf<Int?>(null) }
    var showRestart by rememberSaveable(puzzle.id, interaction) { mutableStateOf(false) }
    var transitioning by rememberSaveable(puzzle.id) { mutableStateOf(false) }
    val complete = currentIndex >= puzzle.points.size
    val expected = (currentIndex + 1).coerceAtMost(puzzle.points.size)
    val speaker = rememberDotSpeaker(voiceEnabled, voiceVolume)
    val feedback = rememberGameFeedback(soundEffectsEnabled, soundEffectsVolume)

    fun mistake(index: Int? = null, traceMessage: String? = null) {
        wrongIndex = index
        statusMessage = traceMessage ?: index?.let {
            val tapped = it + 1
            if (it < currentIndex) "You already found $tapped. Find $expected." else "That says $tapped. Find $expected."
        }
        feedback.incorrect()
    }

    fun handleDot(index: Int) {
        if (complete || transitioning) return
        if (index == currentIndex) {
            currentIndex++
            showsHint = false
            statusMessage = null
            wrongIndex = null
            if (currentIndex >= puzzle.points.size) {
                store.clearDotProgress(puzzle.id, modeKey)
                feedback.complete()
                speaker.speak("${puzzle.points.size}. Well done! You found the ${puzzle.title}.")
            } else {
                store.saveDotProgress(puzzle.id, modeKey, currentIndex)
                feedback.correct()
            }
        } else {
            mistake(index)
        }
    }

    LaunchedEffect(currentIndex, complete) {
        if (!complete) {
            delay(
                when (puzzle.tier) {
                    DotTier.FIRST_DOTS -> 3_500
                    DotTier.NUMBER_TRAIL -> 5_000
                    DotTier.NUMBER_EXPLORER -> 7_000
                    DotTier.BIG_NUMBER_ADVENTURE -> 9_000
                },
            )
            showsHint = true
        }
    }
    LaunchedEffect(complete) {
        if (complete && !transitioning) {
            transitioning = true
            delay(if (voiceEnabled) 2_000 else 350)
            onColour()
        }
    }
    LaunchedEffect(wrongIndex) {
        if (wrongIndex != null) {
            delay(650)
            wrongIndex = null
        }
    }

    SpaceBackground {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val landscape = maxWidth > maxHeight
            val availableHeight = maxHeight
            val portraitBoardMaxWidth = minOf(maxWidth - 32.dp, 520.dp)
            val portraitBoardHeight = minOf(portraitBoardMaxWidth / 0.82f, availableHeight * 0.62f)
            val portraitBoardWidth = portraitBoardHeight * 0.82f
            Column(
                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (landscape) 10.dp else 14.dp),
            ) {
                DotPlayHeader(puzzle, interaction, currentIndex, complete) {
                    store.saveDotProgress(puzzle.id, modeKey, currentIndex)
                    onBack()
                }
                if (landscape) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.widthIn(max = 270.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            DotPromptCard(puzzle, interaction, expected, complete, statusMessage, compact = false)
                            DotPlayControls(
                                enabled = !complete,
                                onHear = { speaker.speak("Find number $expected.") },
                                onHint = { showsHint = true },
                                onRestart = { if (currentIndex > 0) showRestart = true },
                            )
                        }
                        DotPuzzleBoard(
                            puzzle,
                            interaction,
                            currentIndex,
                            showsHint,
                            wrongIndex,
                            complete,
                            ::handleDot,
                            {
                                mistake(
                                    traceMessage = if (currentIndex == 0) "Press number 1 to begin."
                                    else "Start at $currentIndex, then draw to $expected.",
                                )
                            },
                            Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                } else {
                    DotPromptCard(puzzle, interaction, expected, complete, statusMessage, compact = true)
                    DotPuzzleBoard(
                        puzzle,
                        interaction,
                        currentIndex,
                        showsHint,
                        wrongIndex,
                        complete,
                        ::handleDot,
                        {
                            mistake(
                                traceMessage = if (currentIndex == 0) "Press number 1 to begin."
                                else "Start at $currentIndex, then draw to $expected.",
                            )
                        },
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = portraitBoardWidth, height = portraitBoardHeight),
                    )
                    DotPlayControls(
                        enabled = !complete,
                        onHear = { speaker.speak("Find number $expected.") },
                        onHint = { showsHint = true },
                        onRestart = { if (currentIndex > 0) showRestart = true },
                    )
                }
            }
        }
    }
    if (showRestart) {
        AlertDialog(
            onDismissRequest = { showRestart = false },
            title = { Text("Start this picture again?") },
            text = { Text("Your joined dots will start again from number 1.") },
            confirmButton = {
                TextButton(onClick = {
                    currentIndex = 0
                    showsHint = false
                    wrongIndex = null
                    statusMessage = null
                    store.clearDotProgress(puzzle.id, modeKey)
                    showRestart = false
                }) { Text("Start again") }
            },
            dismissButton = { TextButton(onClick = { showRestart = false }) { Text("Keep going") } },
        )
    }
}

@Composable
private fun DotPlayHeader(
    puzzle: DotPuzzle,
    interaction: DotInteractionMode,
    currentIndex: Int,
    complete: Boolean,
    onClose: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconButton(onClick = onClose, modifier = Modifier.size(46.dp).background(MaxColors.SpaceRaised, CircleShape)) {
            Icon(Icons.Rounded.Close, contentDescription = "Back to picture gallery")
        }
        Column(Modifier.weight(1f)) {
            Text(puzzle.title, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("${interaction.label} • ${puzzle.points.size} numbers", color = MaxColors.TextSecondary, fontSize = 13.sp)
        }
        Row(
            Modifier.background(MaxColors.SpaceMid.copy(alpha = 0.90f), CircleShape).padding(horizontal = 12.dp).heightIn(min = 42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(if (complete) Icons.Rounded.Check else Icons.Rounded.GridView, contentDescription = null, tint = puzzle.tier.accent())
            Text(if (complete) "Done" else "$currentIndex/${puzzle.points.size}", color = puzzle.tier.accent(), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DotPromptCard(
    puzzle: DotPuzzle,
    interaction: DotInteractionMode,
    expected: Int,
    complete: Boolean,
    status: String?,
    compact: Boolean,
) {
    val target: @Composable () -> Unit = {
        Box(Modifier.size(68.dp).background(puzzle.tier.accent(), CircleShape), contentAlignment = Alignment.Center) {
            if (complete) Icon(Icons.Rounded.Check, contentDescription = null, tint = MaxColors.SpaceDark, modifier = Modifier.size(32.dp))
            else Text(expected.toString(), color = MaxColors.SpaceDark, fontSize = if (expected >= 10) 30.sp else 36.sp, fontWeight = FontWeight.Black)
        }
    }
    val copy: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier) {
            Text(
                if (complete) "Picture revealed!" else if (interaction == DotInteractionMode.TRACE && expected > 1) "Trace to number $expected" else "Find number $expected",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                status ?: if (complete) "You followed the whole trail." else if (interaction == DotInteractionMode.TRACE) {
                    if (expected == 1) "Press number 1 to start the trail." else "Draw from ${expected - 1} to $expected. Scan the whole picture if you need to."
                } else {
                    "Scan the whole picture and press the matching number."
                },
                color = if (status == null) MaxColors.TextSecondary else puzzle.tier.accent(),
                fontSize = 14.sp,
            )
        }
    }
    if (compact) {
        Row(
            Modifier.fillMaxWidth().background(MaxColors.SpaceMid.copy(alpha = 0.90f), RoundedCornerShape(22.dp))
                .border(1.dp, puzzle.tier.accent().copy(alpha = 0.38f), RoundedCornerShape(22.dp)).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            target()
            copy(Modifier.weight(1f))
        }
    } else {
        Column(
            Modifier.fillMaxWidth().background(MaxColors.SpaceMid.copy(alpha = 0.90f), RoundedCornerShape(22.dp))
                .border(1.dp, puzzle.tier.accent().copy(alpha = 0.38f), RoundedCornerShape(22.dp)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            target()
            copy(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun DotPlayControls(
    enabled: Boolean,
    onHear: () -> Unit,
    onHint: () -> Unit,
    onRestart: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        DotControlButton("Hear", Icons.AutoMirrored.Rounded.VolumeUp, enabled, onHear)
        DotControlButton("Hint", Icons.Rounded.Lightbulb, enabled, onHint)
        DotControlButton("Restart", Icons.Rounded.Refresh, enabled, onRestart)
    }
}

@Composable
private fun DotControlButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
        modifier = Modifier.heightIn(min = 44.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
private fun DotCompletionScreen(
    puzzle: DotPuzzle,
    writingBreakNumeral: Int?,
    voiceEnabled: Boolean,
    voiceVolume: Float,
    soundEffectsEnabled: Boolean,
    soundEffectsVolume: Float,
    onMore: () -> Unit,
    onAgain: () -> Unit,
    onPractiseNumber: (Int) -> Unit,
) {
    var solved by rememberSaveable(puzzle.id) { mutableStateOf(false) }
    var wrongChoice by rememberSaveable(puzzle.id) { mutableStateOf<Int?>(null) }
    val quantity = remember(puzzle.id) { DotSubitizingChallenge.quantity(puzzle.id) }
    val choices = remember(puzzle.id) { DotSubitizingChallenge.choices(quantity, puzzle.id) }
    val feedback = rememberGameFeedback(soundEffectsEnabled, soundEffectsVolume)
    val speaker = rememberDotSpeaker(voiceEnabled, voiceVolume)

    SpaceBackground {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.50f))) {
            Column(
                Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .background(MaxColors.SpaceDark.copy(alpha = 0.97f), RoundedCornerShape(30.dp))
                    .border(2.dp, puzzle.primaryColour().copy(alpha = 0.65f), RoundedCornerShape(30.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                DotPuzzleThumbnail(puzzle, Modifier.size(126.dp))
                Text(
                    "You revealed a ${puzzle.title.lowercase()}!",
                    style = MaterialTheme.typography.displaySmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    "All ${puzzle.points.size} numbers found—and you brought the picture to life with colour!",
                    color = MaxColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryAction("More pictures", onMore, Modifier.weight(1f), color = MaxColors.Teal)
                    SecondaryAction("Play again", onAgain, Modifier.weight(1f))
                }
                Column(
                    Modifier.fillMaxWidth().background(MaxColors.SpaceMid.copy(alpha = 0.90f), RoundedCornerShape(22.dp))
                        .border(1.dp, MaxColors.Gold.copy(alpha = 0.36f), RoundedCornerShape(22.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("✨ Star Spot bonus", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                        Text("No timer", color = MaxColors.TextSecondary, fontSize = 12.sp)
                    }
                    if (solved) {
                        Text("⭐ You spotted $quantity!", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("That quick quantity spotting is subitising.", color = MaxColors.TextSecondary)
                    } else {
                        Text("How many stars can you see?")
                        DotStarPattern(quantity, Modifier.size(width = 150.dp, height = 92.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            choices.forEach { choice ->
                                Button(
                                    onClick = {
                                        if (choice == quantity) {
                                            solved = true
                                            wrongChoice = null
                                            feedback.correct()
                                            speaker.speak("$quantity stars. Great spotting!")
                                        } else {
                                            wrongChoice = choice
                                            feedback.incorrect()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (wrongChoice == choice) MaxColors.Pink.copy(alpha = 0.72f) else MaxColors.SpaceDark,
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.size(58.dp, 50.dp),
                                ) { Text(choice.toString(), fontWeight = FontWeight.Bold) }
                            }
                        }
                        Text(
                            if (wrongChoice == null) "You can count them if you need to." else "Have another look—nothing is lost.",
                            color = MaxColors.TextSecondary,
                            fontSize = 12.sp,
                        )
                    }
                }
                writingBreakNumeral?.let { numeral ->
                    Column(
                        Modifier.fillMaxWidth().background(MaxColors.Purple.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                            .border(1.dp, MaxColors.Cyan.copy(alpha = 0.42f), RoundedCornerShape(20.dp)).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("✏️ Comet Writer pit stop", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("You can also practise drawing number $numeral.", color = MaxColors.TextSecondary)
                        SecondaryAction("Practise number $numeral", { onPractiseNumber(numeral) }, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun DotStarPattern(quantity: Int, modifier: Modifier = Modifier) {
    Box(modifier.background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(18.dp))) {
        DotSubitizingChallenge.pattern(quantity).forEach { point ->
            Text(
                "★",
                color = MaxColors.Gold,
                fontSize = 24.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(
                    start = 128.dp * point.x,
                    top = 68.dp * point.y,
                ),
            )
        }
    }
}

private class DotSpeaker(
    private val engine: TextToSpeech?,
    private val enabled: Boolean,
    private val volume: Float,
) {
    fun speak(text: String) {
        if (enabled) {
            val parameters = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f))
            }
            engine?.speak(text, TextToSpeech.QUEUE_FLUSH, parameters, "dot-to-dot")
        }
    }
}

@Composable
private fun rememberDotSpeaker(enabled: Boolean, volume: Float): DotSpeaker {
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
    return remember(engine, enabled, volume) { DotSpeaker(engine, enabled, volume) }
}
