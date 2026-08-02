package com.maxpuzzles.fire.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.data.MasteryLevel
import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.data.TraceAssistance
import com.maxpuzzles.fire.data.WritingAttempt
import com.maxpuzzles.fire.data.WritingHand
import com.maxpuzzles.fire.game.CometEvaluation
import com.maxpuzzles.fire.game.CometEvaluator
import com.maxpuzzles.fire.game.CometGlyph
import com.maxpuzzles.fire.game.CometGlyphCatalog
import com.maxpuzzles.fire.game.CometStroke
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.ScreenHeader
import com.maxpuzzles.fire.ui.SecondaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.rememberGameFeedback
import com.maxpuzzles.fire.ui.theme.MaxColors
import java.util.Locale
import kotlin.math.roundToInt

private enum class CometPage { HOME, ACADEMY, PRACTICE, WORD, FLIGHT, PAPER, CONSTELLATION, DAILY, SETTINGS, RESULT }

@Composable
fun CometWriterModuleScreen(
    store: PlayerStore,
    soundEnabled: Boolean,
    startingCharacter: String? = null,
    onPuzzleComplete: () -> Unit,
    onStartingCharacterFinished: (() -> Unit)? = null,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val glyphs = remember { CometGlyphCatalog.load(context) }
    var pageName by rememberSaveable(startingCharacter) {
        mutableStateOf(if (startingCharacter == null) CometPage.HOME.name else CometPage.PRACTICE.name)
    }
    var selectedCharacter by rememberSaveable(startingCharacter) { mutableStateOf(startingCharacter ?: "c") }
    var assistanceName by rememberSaveable { mutableStateOf(TraceAssistance.FOLLOW_GLOW.name) }
    var missionCsv by rememberSaveable(startingCharacter) { mutableStateOf(startingCharacter.orEmpty()) }
    var missionIndex by rememberSaveable { mutableIntStateOf(0) }
    var wordInput by rememberSaveable { mutableStateOf("") }
    var lastScore by rememberSaveable { mutableIntStateOf(0) }
    var lastCorrections by rememberSaveable { mutableStateOf("") }
    val page = CometPage.entries.firstOrNull { it.name == pageName } ?: CometPage.HOME
    val assistance = TraceAssistance.entries.firstOrNull { it.name == assistanceName }
        ?: TraceAssistance.FOLLOW_GLOW
    val mission = missionCsv.split("|").filter(String::isNotBlank)
    val selectedGlyph = glyphs.firstOrNull { it.character == selectedCharacter } ?: glyphs.first()
    val activeGlyph = mission.getOrNull(missionIndex)
        ?.let { character -> glyphs.firstOrNull { it.character == character } }
        ?: selectedGlyph

    fun startGlyph(character: String, mode: TraceAssistance = assistance) {
        selectedCharacter = character
        assistanceName = mode.name
        missionCsv = character
        missionIndex = 0
        pageName = CometPage.PRACTICE.name
    }

    fun startMission(characters: List<String>, mode: TraceAssistance) {
        missionCsv = characters.joinToString("|")
        missionIndex = 0
        assistanceName = mode.name
        pageName = CometPage.PRACTICE.name
    }

    when (page) {
        CometPage.HOME -> CometHome(
            store = store,
            recommended = recommendedGlyph(glyphs, store),
            onQuick = {
                val recommended = recommendedGlyph(glyphs, store)
                startGlyph(recommended.character, assistanceFor(store.masteryForCharacter(recommended.character)))
            },
            onAcademy = { pageName = CometPage.ACADEMY.name },
            onWord = { pageName = CometPage.WORD.name },
            onFlight = { pageName = CometPage.FLIGHT.name },
            onPaper = { pageName = CometPage.PAPER.name },
            onConstellation = { pageName = CometPage.CONSTELLATION.name },
            onDaily = { pageName = CometPage.DAILY.name },
            onSettings = { pageName = CometPage.SETTINGS.name },
            onBack = onBack,
        )
        CometPage.ACADEMY -> CometAcademy(
            glyphs = glyphs,
            store = store,
            assistance = assistance,
            onAssistance = { assistanceName = it.name },
            onSelect = { startGlyph(it.character) },
            onBack = { pageName = CometPage.HOME.name },
        )
        CometPage.PRACTICE -> CometPractice(
            glyph = activeGlyph,
            assistance = assistance,
            store = store,
            soundEnabled = soundEnabled,
            missionPosition = missionIndex + 1,
            missionSize = mission.size.coerceAtLeast(1),
            onComplete = { evaluation, trace ->
                lastScore = evaluation.score
                lastCorrections = evaluation.corrections.joinToString("|")
                store.recordWritingAttempt(
                    WritingAttempt(
                        profileId = store.activeProfileId.orEmpty(),
                        character = activeGlyph.character,
                        assistance = assistance,
                        score = evaluation.score,
                        breakdown = evaluation.breakdown,
                        trace = trace.flatten().take(400),
                        corrections = evaluation.corrections,
                    ),
                )
                if (missionIndex < mission.lastIndex) {
                    missionIndex++
                } else {
                    onPuzzleComplete()
                    pageName = CometPage.RESULT.name
                }
            },
            onBack = {
                if (startingCharacter != null) onStartingCharacterFinished?.invoke()
                else pageName = CometPage.HOME.name
            },
        )
        CometPage.WORD -> WordMissionSetup(
            value = wordInput,
            onValue = { wordInput = it.filter(Char::isLetter).take(10) },
            onStart = {
                val letters = wordInput.map { it.toString() }.filter { character ->
                    glyphs.any { it.character == character }
                }
                if (letters.isNotEmpty()) startMission(letters, TraceAssistance.CONNECT_STARS)
            },
            onBack = { pageName = CometPage.HOME.name },
        )
        CometPage.FLIGHT -> FlightSchool(
            glyphs = glyphs,
            onStart = {
                // Straight, curve, slant, loop, bump: the same pre-writing families used by iOS.
                startMission(listOf("l", "c", "v", "o", "n"), TraceAssistance.FOLLOW_GLOW)
            },
            onBack = { pageName = CometPage.HOME.name },
        )
        CometPage.PAPER -> PaperMission(
            onStart = {
                val selection = glyphs.sortedBy { store.bestWritingScore(it.character) ?: -1 }.take(3)
                startMission(selection.map(CometGlyph::character), TraceAssistance.FLY_SOLO)
            },
            onBack = { pageName = CometPage.HOME.name },
        )
        CometPage.CONSTELLATION -> CometConstellation(
            glyphs = glyphs,
            store = store,
            onSelect = { startGlyph(it.character, assistanceFor(store.masteryForCharacter(it.character))) },
            onBack = { pageName = CometPage.HOME.name },
        )
        CometPage.DAILY -> DailyMission(
            glyphs = glyphs,
            store = store,
            onStart = {
                val selection = glyphs.sortedBy { store.bestWritingScore(it.character) ?: -1 }.take(3)
                startMission(selection.map(CometGlyph::character), TraceAssistance.CONNECT_STARS)
            },
            onBack = { pageName = CometPage.HOME.name },
        )
        CometPage.SETTINGS -> CometSettings(
            store = store,
            onChanged = {},
            onBack = { pageName = CometPage.HOME.name },
        )
        CometPage.RESULT -> CometResult(
            character = activeGlyph.character,
            score = lastScore,
            corrections = lastCorrections.split("|").filter(String::isNotBlank),
            onAgain = {
                missionIndex = 0
                pageName = CometPage.PRACTICE.name
            },
            onNext = { if (startingCharacter != null) onStartingCharacterFinished?.invoke() else pageName = CometPage.HOME.name },
        )
    }
}

@Composable
private fun CometHome(
    store: PlayerStore,
    recommended: CometGlyph,
    onQuick: () -> Unit,
    onAcademy: () -> Unit,
    onWord: () -> Unit,
    onFlight: () -> Unit,
    onPaper: () -> Unit,
    onConstellation: () -> Unit,
    onDaily: () -> Unit,
    onSettings: () -> Unit,
    onBack: () -> Unit,
) {
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Comet Writer", onBack)
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Handwriting academy", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text(
                    "62 school-style formations · ${store.activeProfile()?.cometPoints ?: 0} comet points",
                    color = MaxColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                CometMenuCard("Quick Practice", "Recommended: ${recommended.character} as in ${recommended.exampleWord}", Icons.Rounded.AutoAwesome, onQuick)
                CometMenuCard("Letter Academy", "Lowercase, capitals and number nebula", Icons.Rounded.School, onAcademy)
                CometMenuCard("Write a Word", "Choose a one-off word mission", Icons.Rounded.Edit, onWord)
                CometMenuCard("Flight School", "Five pre-writing control shapes", Icons.Rounded.Flight, onFlight)
                CometMenuCard("Paper Mission", "Recall three symbols without the path", Icons.Rounded.Edit, onPaper)
                CometMenuCard("My Constellation", "See mastery across all 62 symbols", Icons.Rounded.GridView, onConstellation)
                CometMenuCard("Daily Mission", "Three adaptive symbols · bonus practice", Icons.Rounded.AutoAwesome, onDaily)
                SecondaryAction("Writing pad settings", onSettings, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CometMenuCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    GameCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            Modifier.padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = MaxColors.Cyan)
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, color = MaxColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun CometAcademy(
    glyphs: List<CometGlyph>,
    store: PlayerStore,
    assistance: TraceAssistance,
    onAssistance: (TraceAssistance) -> Unit,
    onSelect: (CometGlyph) -> Unit,
    onBack: () -> Unit,
) {
    var category by rememberSaveable { mutableStateOf("lowercase") }
    val visible = when (category) {
        "capitals" -> glyphs.filter { it.character.first().isUpperCase() }
        "numbers" -> glyphs.filter { it.character.first().isDigit() }
        else -> glyphs.filter { it.character.first().isLowerCase() }
    }
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Letter Academy", onBack)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                listOf("lowercase" to "a–z", "capitals" to "A–Z", "numbers" to "0–9").forEach { (key, label) ->
                    FilterChip(selected = category == key, onClick = { category = key }, label = { Text(label) })
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                TraceAssistance.entries.forEach { mode ->
                    FilterChip(selected = assistance == mode, onClick = { onAssistance(mode) }, label = { Text(mode.title) })
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(82.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visible, key = CometGlyph::character) { glyph ->
                    val mastery = store.masteryForCharacter(glyph.character)
                    Button(
                        onClick = { onSelect(glyph) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = masteryColor(mastery)),
                        modifier = Modifier.height(72.dp).semantics {
                            contentDescription = "${glyph.character}, ${mastery.title}, as in ${glyph.exampleWord}"
                        },
                    ) {
                        Text(glyph.character, style = MaterialTheme.typography.headlineMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun CometPractice(
    glyph: CometGlyph,
    assistance: TraceAssistance,
    store: PlayerStore,
    soundEnabled: Boolean,
    missionPosition: Int,
    missionSize: Int,
    onComplete: (CometEvaluation, List<List<NormalizedPoint>>) -> Unit,
    onBack: () -> Unit,
) {
    val feedback = rememberGameFeedback(soundEnabled)
    val speaker = rememberLetterSpeaker()
    val userStrokes = remember(glyph.character, assistance, missionPosition) { mutableStateListOf<List<NormalizedPoint>>() }
    var activeStroke by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    var attempt by rememberSaveable(glyph.character, assistance, missionPosition) { mutableIntStateOf(0) }
    var message by rememberSaveable(glyph.character, assistance, missionPosition) {
        mutableStateOf(glyph.formationCue ?: assistance.instruction)
    }
    var lastEvaluation by remember { mutableStateOf<CometEvaluation?>(null) }

    fun check() {
        val evaluation = CometEvaluator.evaluate(glyph, userStrokes + listOf(activeStroke), assistance)
        lastEvaluation = evaluation
        if (evaluation.score >= 55) {
            feedback.complete()
            onComplete(evaluation, userStrokes + listOf(activeStroke))
        } else {
            feedback.incorrect()
            message = evaluation.corrections.firstOrNull() ?: "Try the shape once more."
        }
    }

    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Write ${glyph.character}", onBack)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("${assistance.title} · $missionPosition of $missionSize", color = MaxColors.Cyan)
                    Text(message, color = MaxColors.TextSecondary)
                }
                Button(onClick = { speaker.speak(glyph.character, glyph.exampleWord) }, shape = CircleShape) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Hear ${glyph.character} as in ${glyph.exampleWord}")
                }
            }
            GameCard(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(14.dp),
            ) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .semantics { contentDescription = "Writing pad for ${glyph.character}" }
                        .pointerInput(glyph.character, assistance, attempt, store.stylusOnly) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (store.stylusOnly && down.type != PointerType.Stylus) {
                                    while (down.pressed) {
                                        val event = awaitPointerEvent()
                                        if (event.changes.none { it.pressed }) break
                                    }
                                    return@awaitEachGesture
                                }
                                activeStroke = listOf(
                                    toModel(
                                        down.position,
                                        size.width.toFloat(),
                                        size.height.toFloat(),
                                        store.writingScalePercent,
                                    ),
                                )
                                val pointerId = down.id
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    if (!change.pressed) break
                                    change.consume()
                                    activeStroke = activeStroke + toModel(
                                        change.position,
                                        size.width.toFloat(),
                                        size.height.toFloat(),
                                        store.writingScalePercent,
                                    )
                                }
                                if (activeStroke.isNotEmpty()) {
                                    userStrokes += activeStroke
                                    val partial = CometEvaluator.evaluate(glyph, userStrokes, assistance)
                                    message = if (partial.score >= 45) "Good control. Add any remaining stroke." else {
                                        partial.corrections.firstOrNull()
                                            ?: glyph.formationCue
                                            ?: assistance.instruction
                                    }
                                }
                                activeStroke = emptyList()
                            }
                        },
                ) {
                    drawWritingLines(store.writingLinesEnabled)
                    drawGlyphGuide(glyph, assistance, store.writingScalePercent)
                    (userStrokes + listOf(activeStroke)).filter { it.size > 1 }.forEach { stroke ->
                        val path = Path()
                        stroke.forEachIndexed { index, point ->
                            val rendered = render(point, size.width, size.height, store.writingScalePercent)
                            if (index == 0) path.moveTo(rendered.x, rendered.y) else path.lineTo(rendered.x, rendered.y)
                        }
                        drawPath(path, MaxColors.Gold, style = Stroke(19f, cap = StrokeCap.Round))
                        drawPath(path, Color.White, style = Stroke(5f, cap = StrokeCap.Round))
                    }
                }
            }
            lastEvaluation?.let { evaluation ->
                Text(
                    "Path ${evaluation.breakdown.pathAccuracy}/25 · Formation ${evaluation.breakdown.formation}/20 · Lines ${evaluation.breakdown.linePlacement}/20",
                    color = MaxColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                )
            }
            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryAction("Clear", {
                    userStrokes.clear()
                    activeStroke = emptyList()
                    attempt++
                    lastEvaluation = null
                    message = glyph.formationCue ?: assistance.instruction
                }, Modifier.weight(1f))
                PrimaryAction("Check flight", ::check, Modifier.weight(1f), color = MaxColors.Cyan)
            }
        }
    }
}

private fun DrawScope.drawWritingLines(enabled: Boolean) {
    if (!enabled) return
    val ys = listOf(0.08f, 0.35f, 0.82f, 1.04f)
    ys.forEachIndexed { index, modelY ->
        val y = 20f + modelY * ((size.height - 40f) / CometGlyphCatalog.CANVAS_HEIGHT)
        drawLine(
            color = if (index == 2) MaxColors.Cyan.copy(alpha = 0.45f) else MaxColors.TextSecondary.copy(alpha = 0.22f),
            start = Offset(18f, y),
            end = Offset(size.width - 18f, y),
            strokeWidth = if (index == 2) 3f else 2f,
        )
    }
}

private fun DrawScope.drawGlyphGuide(glyph: CometGlyph, assistance: TraceAssistance, scalePercent: Int) {
    glyph.strokes.forEach { stroke ->
        if (assistance != TraceAssistance.FLY_SOLO && !stroke.isDot) {
            val path = Path()
            stroke.points.forEachIndexed { index, point ->
                val rendered = render(point, size.width, size.height, scalePercent)
                if (index == 0) path.moveTo(rendered.x, rendered.y) else path.lineTo(rendered.x, rendered.y)
            }
            drawPath(
                path,
                MaxColors.Cyan.copy(alpha = if (assistance == TraceAssistance.FOLLOW_GLOW) 0.48f else 0.18f),
                style = Stroke(if (assistance == TraceAssistance.FOLLOW_GLOW) 18f else 5f, cap = StrokeCap.Round),
            )
        }
        val samples = when (assistance) {
            TraceAssistance.FOLLOW_GLOW -> stroke.points.take(1)
            TraceAssistance.CONNECT_STARS -> stroke.points.filterIndexed { index, _ ->
                index == 0 || index == stroke.points.lastIndex || index % (stroke.points.size / 5).coerceAtLeast(1) == 0
            }
            TraceAssistance.FLY_SOLO -> stroke.points.take(1)
        }
        samples.forEachIndexed { index, point ->
            val rendered = render(point, size.width, size.height, scalePercent)
            drawCircle(if (index == 0) MaxColors.Gold else MaxColors.Purple, if (index == 0) 13f else 8f, rendered)
        }
    }
}

private fun render(point: NormalizedPoint, width: Float, height: Float, scalePercent: Int): Offset {
    val scale = (scalePercent / 100f).coerceIn(0.7f, 1.05f)
    val transformedX = 0.5f + (point.x - 0.5f) * scale
    val transformedY = 0.82f + (point.y - 0.82f) * scale
    val units = (height - 40f) / CometGlyphCatalog.CANVAS_HEIGHT
    return Offset(width / 2f + (transformedX - 0.5f) * units, 20f + transformedY * units)
}

private fun toModel(position: Offset, width: Float, height: Float, scalePercent: Int): NormalizedPoint {
    val scale = (scalePercent / 100f).coerceIn(0.7f, 1.05f)
    val units = (height - 40f) / CometGlyphCatalog.CANVAS_HEIGHT
    val displayX = 0.5f + (position.x - width / 2f) / units
    val displayY = (position.y - 20f) / units
    return NormalizedPoint(
        0.5f + (displayX - 0.5f) / scale,
        0.82f + (displayY - 0.82f) / scale,
    )
}

@Composable
private fun WordMissionSetup(value: String, onValue: (String) -> Unit, onStart: () -> Unit, onBack: () -> Unit) {
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Write a Word", onBack)
            Column(
                Modifier.fillMaxWidth().widthIn(max = 560.dp).align(Alignment.CenterHorizontally).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text("One-off word mission", style = MaterialTheme.typography.headlineMedium)
                Text("Choose up to 10 letters. Each one uses its proper school-style formation.", color = MaxColors.TextSecondary)
                OutlinedTextField(
                    value = value,
                    onValueChange = onValue,
                    label = { Text("Word") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                PrimaryAction("Start word mission", onStart, Modifier.fillMaxWidth(), enabled = value.isNotBlank(), color = MaxColors.Purple)
            }
        }
    }
}

@Composable
private fun FlightSchool(glyphs: List<CometGlyph>, onStart: () -> Unit, onBack: () -> Unit) {
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Flight School", onBack)
            Column(
                Modifier.fillMaxWidth().widthIn(max = 620.dp).align(Alignment.CenterHorizontally).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Icon(Icons.Rounded.Flight, null, tint = MaxColors.Cyan)
                Text("Learn the five flight controls", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                listOf("l" to "Straight down", "c" to "Curve around", "v" to "Slant and return", "o" to "Close a loop", "n" to "Make a bump").forEach { (character, label) ->
                    GameCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(character, style = MaterialTheme.typography.headlineMedium, color = MaxColors.Gold, modifier = Modifier.padding(end = 18.dp))
                            Text(label)
                        }
                    }
                }
                PrimaryAction("Begin Flight School", onStart, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun PaperMission(onStart: () -> Unit, onBack: () -> Unit) {
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Paper Mission", onBack)
            Column(
                Modifier.fillMaxWidth().widthIn(max = 600.dp).align(Alignment.CenterHorizontally).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text("Ready for paper?", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Practise three recommended symbols in Fly Solo mode. Only the start star and writing lines remain.",
                    color = MaxColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )
                GameCard(Modifier.fillMaxWidth()) {
                    Text(
                        "Look · remember · write · check",
                        color = MaxColors.Cyan,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                    )
                }
                PrimaryAction("Begin Paper Mission", onStart, Modifier.fillMaxWidth(), color = MaxColors.Purple)
            }
        }
    }
}

@Composable
private fun CometConstellation(
    glyphs: List<CometGlyph>,
    store: PlayerStore,
    onSelect: (CometGlyph) -> Unit,
    onBack: () -> Unit,
) {
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("My Constellation", onBack)
            val mastered = glyphs.count { store.masteryForCharacter(it.character) == MasteryLevel.MASTERED }
            Text("$mastered of 62 symbols mastered", color = MaxColors.TextSecondary, modifier = Modifier.align(Alignment.CenterHorizontally))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(72.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(glyphs, key = CometGlyph::character) { glyph ->
                    val mastery = store.masteryForCharacter(glyph.character)
                    Button(
                        onClick = { onSelect(glyph) },
                        colors = ButtonDefaults.buttonColors(containerColor = masteryColor(mastery)),
                        shape = CircleShape,
                        modifier = Modifier.height(62.dp),
                    ) {
                        Text(glyph.character, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyMission(glyphs: List<CometGlyph>, store: PlayerStore, onStart: () -> Unit, onBack: () -> Unit) {
    val todayStart = System.currentTimeMillis() - System.currentTimeMillis() % 86_400_000L
    val today = store.writingAttempts().filter { it.timestamp >= todayStart }
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Daily Mission", onBack)
            Column(
                Modifier.fillMaxWidth().widthIn(max = 600.dp).align(Alignment.CenterHorizontally).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("Today’s flight plan", style = MaterialTheme.typography.headlineMedium)
                listOf(
                    "Complete three symbol flights" to (today.size >= 3),
                    "Try a Connect the Stars flight" to today.any { it.assistance == TraceAssistance.CONNECT_STARS },
                    "Score 80 or more" to today.any { it.score >= 80 },
                ).forEach { (title, complete) ->
                    GameCard(Modifier.fillMaxWidth()) {
                        Text(
                            "${if (complete) "✓" else "○"} $title",
                            color = if (complete) MaxColors.Primary else Color.White,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
                Text("Daily mission bonus · focused practice", color = MaxColors.Gold)
                PrimaryAction("Practice three recommended symbols", onStart, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CometSettings(store: PlayerStore, onChanged: () -> Unit, onBack: () -> Unit) {
    var scale by rememberSaveable { mutableIntStateOf(store.writingScalePercent.coerceIn(70, 105)) }
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Writing Pad Settings", onBack)
            Column(
                Modifier.fillMaxWidth().widthIn(max = 600.dp).align(Alignment.CenterHorizontally).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                GameCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Writing hand", style = MaterialTheme.typography.titleLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            WritingHand.entries.forEach { hand ->
                                FilterChip(
                                    selected = store.activeProfile()?.writingHand == hand,
                                    onClick = { store.setWritingHand(hand); onChanged() },
                                    label = { Text(hand.title) },
                                )
                            }
                        }
                    }
                }
                GameCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Writing lines", style = MaterialTheme.typography.titleLarge)
                            Text("Top, x-height, baseline and descender", color = MaxColors.TextSecondary)
                        }
                        Switch(checked = store.writingLinesEnabled, onCheckedChange = { store.writingLinesEnabled = it; onChanged() })
                    }
                }
                GameCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Letter size · $scale%", style = MaterialTheme.typography.titleLarge)
                        Slider(
                            value = scale.toFloat(),
                            onValueChange = {
                                scale = it.roundToInt()
                                store.writingScalePercent = scale
                                onChanged()
                            },
                            valueRange = 70f..105f,
                            steps = 34,
                        )
                    }
                }
                GameCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Stylus only", style = MaterialTheme.typography.titleLarge)
                            Text("Ignore finger drawing when a pen is used", color = MaxColors.TextSecondary)
                        }
                        Switch(checked = store.stylusOnly, onCheckedChange = { store.stylusOnly = it; onChanged() })
                    }
                }
            }
        }
    }
}

@Composable
private fun CometResult(
    character: String,
    score: Int,
    corrections: List<String>,
    onAgain: () -> Unit,
    onNext: () -> Unit,
) {
    SpaceBackground {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        ) {
            Text(character, style = MaterialTheme.typography.displayLarge, color = MaxColors.Cyan)
            Text("$score / 100", style = MaterialTheme.typography.headlineLarge, color = if (score >= 80) MaxColors.Primary else MaxColors.Gold)
            Text(
                when {
                    score >= 90 -> "Superb comet control."
                    score >= 75 -> "Strong formation."
                    else -> "A brave flight—practice makes it smoother."
                },
                textAlign = TextAlign.Center,
            )
            corrections.forEach { Text("• $it", color = MaxColors.TextSecondary) }
            PrimaryAction("Continue", onNext, Modifier.fillMaxWidth().widthIn(max = 500.dp))
            SecondaryAction("Try again", onAgain, Modifier.fillMaxWidth().widthIn(max = 500.dp))
        }
    }
}

private fun recommendedGlyph(glyphs: List<CometGlyph>, store: PlayerStore): CometGlyph =
    glyphs.minWithOrNull(
        compareBy<CometGlyph> { store.masteryForCharacter(it.character).ordinal }
            .thenBy { store.bestWritingScore(it.character) ?: -1 },
    ) ?: glyphs.first()

private fun assistanceFor(mastery: MasteryLevel): TraceAssistance = when (mastery) {
    MasteryLevel.NEW -> TraceAssistance.FOLLOW_GLOW
    MasteryLevel.PRACTISING -> TraceAssistance.CONNECT_STARS
    MasteryLevel.SECURE, MasteryLevel.MASTERED -> TraceAssistance.FLY_SOLO
}

private fun masteryColor(mastery: MasteryLevel): Color = when (mastery) {
    MasteryLevel.NEW -> MaxColors.SpaceRaised
    MasteryLevel.PRACTISING -> MaxColors.Purple
    MasteryLevel.SECURE -> MaxColors.Cyan
    MasteryLevel.MASTERED -> MaxColors.Primary
}

private class LetterSpeaker(private val tts: TextToSpeech?) {
    fun speak(character: String, example: String) {
        tts?.speak(
            "Listen for the first sound in $example. $example.",
            TextToSpeech.QUEUE_FLUSH,
            null,
            "letter-sound-$character",
        )
    }
}

@Composable
private fun rememberLetterSpeaker(): LetterSpeaker {
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine.language = Locale.UK
                tts = engine
            }
        }
        onDispose {
            engine.stop()
            engine.shutdown()
            tts = null
        }
    }
    return remember(tts) { LetterSpeaker(tts) }
}
