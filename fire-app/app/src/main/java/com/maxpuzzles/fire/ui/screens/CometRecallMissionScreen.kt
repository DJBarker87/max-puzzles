package com.maxpuzzles.fire.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.audio.CometSpeechService
import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.data.TraceAssistance
import com.maxpuzzles.fire.data.WritingAttempt
import com.maxpuzzles.fire.data.WritingMissionMode
import com.maxpuzzles.fire.game.CometCorrectionKind
import com.maxpuzzles.fire.game.CometGlyph
import com.maxpuzzles.fire.game.CometPathValidator
import com.maxpuzzles.fire.game.CometPerformanceMetrics
import com.maxpuzzles.fire.game.CometReward
import com.maxpuzzles.fire.game.CometRewardCalculator
import com.maxpuzzles.fire.game.CometStrokeQuality
import com.maxpuzzles.fire.game.CometStrokeValidation
import com.maxpuzzles.fire.game.cometStrokeQuality
import com.maxpuzzles.fire.game.appendCometPoint
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.MaxIconButton
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.SecondaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.rememberGameFeedback
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlinx.coroutines.delay

@Composable
internal fun CometRecallMissionScreen(
    phonics: Boolean,
    targets: List<CometGlyph>,
    store: PlayerStore,
    onPuzzleComplete: () -> Unit,
    onBack: () -> Unit,
) {
    if (targets.isEmpty()) { LaunchedEffect(Unit) { onBack() }; return }
    val context = LocalContext.current
    var didSpeechFail by remember { mutableStateOf(false) }
    val speech = remember(context, store.voiceVolume) {
        CometSpeechService(context, store.voiceVolume) { didSpeechFail = true }
    }
    DisposableEffect(speech) { onDispose { speech.close() } }
    var targetIndex by rememberSaveable(targets.map(CometGlyph::character)) { mutableIntStateOf(0) }
    var strokeIndex by rememberSaveable(targetIndex) { mutableIntStateOf(0) }
    var validatorGeneration by remember { mutableIntStateOf(0) }
    var active by remember(targetIndex) { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    val completed = remember(targetIndex) { mutableStateListOf<List<NormalizedPoint>>() }
    val qualities = remember(targetIndex) { mutableStateListOf<CometStrokeQuality>() }
    val corrections = remember(targetIndex) { mutableStateMapOf<CometCorrectionKind, Int>() }
    val rewards = remember { mutableStateListOf<CometReward>() }
    var correction by remember(targetIndex) { mutableStateOf<CometCorrectionKind?>(null) }
    var feedback by remember(targetIndex) { mutableStateOf("Use the start star and remember the shape.") }
    var showLetter by rememberSaveable(targetIndex, store.voiceEnabled) { mutableStateOf(!phonics || !store.voiceEnabled) }
    var letterComplete by remember(targetIndex) { mutableStateOf(false) }
    var sessionComplete by remember { mutableStateOf(false) }
    var showTools by remember { mutableStateOf(false) }
    var locked by remember(targetIndex) { mutableStateOf(false) }
    var warnedDuringGesture by remember(targetIndex) { mutableStateOf(false) }
    val glyph = targets[targetIndex]
    val stroke = glyph.strokes[strokeIndex]
    val validator = remember(targetIndex, strokeIndex, validatorGeneration) { CometPathValidator(stroke) }
    val gameFeedback = rememberGameFeedback(store.soundEnabled, store.soundEffectsVolume)
    val title = if (phonics) "Letter Sound Mission" else "Letter Recall"

    fun reject(kind: CometCorrectionKind) {
        if (warnedDuringGesture) return
        warnedDuringGesture = true
        gameFeedback.incorrect()
        correction = kind
        corrections[kind] = (corrections[kind] ?: 0) + 1
        feedback = when (kind) {
            CometCorrectionKind.START -> "Begin on the green star."
            CometCorrectionKind.DIRECTION -> "Turn around — follow the arrow."
            CometCorrectionKind.TRACK -> "Stay close to the glowing trail."
            CometCorrectionKind.BASELINE -> "Keep this one above the writing line."
            CometCorrectionKind.FINISH -> "Reach the glowing end of the trail."
        }
        active = emptyList(); locked = false; validatorGeneration++
    }

    fun finishStroke(trace: List<NormalizedPoint>) {
        if (locked || trace.isEmpty()) return
        locked = true
        completed += trace
        qualities += cometStrokeQuality(trace, stroke)
        correction = null
        if (strokeIndex < glyph.strokes.lastIndex) {
            gameFeedback.correct()
            strokeIndex++; validatorGeneration++; active = emptyList(); locked = false
            feedback = "Lovely! Find star ${strokeIndex + 1}."
        } else {
            val reward = CometRewardCalculator.reward(
                CometPerformanceMetrics(qualities.toList(), corrections.toMap(), TraceAssistance.FLY_SOLO, false),
            )
            rewards += reward
            store.recordWritingAttempt(
                WritingAttempt(
                    profileId = store.activeProfileId.orEmpty(),
                    character = glyph.character,
                    assistance = TraceAssistance.FLY_SOLO,
                    score = reward.score,
                    pointsEarned = reward.points,
                    breakdown = reward.breakdown,
                    trace = completed.flatten().take(400),
                    corrections = corrections.keys.map(CometCorrectionKind::key).toSet(),
                    mode = if (phonics) WritingMissionMode.PHONICS else WritingMissionMode.RECALL,
                ),
            )
            if (targetIndex == targets.lastIndex) gameFeedback.complete() else gameFeedback.correct()
            active = emptyList(); feedback = "You formed ${glyph.character}!"; letterComplete = true
            onPuzzleComplete()
        }
    }

    fun handle(result: CometStrokeValidation, point: NormalizedPoint, ending: Boolean = false) {
        when (result) {
            CometStrokeValidation.Ready -> {
                correction = null; active = listOf(point)
                feedback = if (stroke.isDot) "Tap the dot." else "Now follow the arrow."
            }
            is CometStrokeValidation.Advanced -> {
                if (!ending && !locked) active = appendCometPoint(active, point)
                if (result.progress > .55f) feedback = "Keep going to the end."
            }
            CometStrokeValidation.Complete -> finishStroke((active + point).distinct())
            CometStrokeValidation.WrongStart -> reject(CometCorrectionKind.START)
            CometStrokeValidation.WrongDirection -> reject(CometCorrectionKind.DIRECTION)
            CometStrokeValidation.OffTrack -> reject(CometCorrectionKind.TRACK)
            CometStrokeValidation.BelowBaseline -> reject(CometCorrectionKind.BASELINE)
            CometStrokeValidation.Incomplete -> reject(CometCorrectionKind.FINISH)
        }
    }

    fun nextTarget() {
        if (targetIndex == targets.lastIndex) sessionComplete = true else targetIndex++
    }

    LaunchedEffect(targetIndex, phonics) {
        didSpeechFail = false
        if (phonics && store.voiceEnabled) {
            delay(250)
            speech.speakLetterSound(glyph)
        }
    }
    BackHandler(onBack = onBack)
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    val leftHanded = store.activeProfile()?.writingHand == com.maxpuzzles.fire.data.WritingHand.LEFT
    val header: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            MaxIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back to writing missions", onBack)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text("Mission ${targetIndex + 1} of ${targets.size} · start star only", color = MaxColors.Cyan, style = MaterialTheme.typography.labelMedium)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("☄ ${store.activeProfile()?.cometPoints ?: 0}", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                val streak = rewards.takeLastWhile { it.score == 100 }.size
                if (streak > 1) Text("$streak streak", color = MaxColors.Primary, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    val prompt: @Composable (Modifier) -> Unit = { promptModifier ->
        val visibleLetter = showLetter || didSpeechFail
        GameCard(promptModifier) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (visibleLetter) glyph.character else "?", style = MaterialTheme.typography.displaySmall, color = if (visibleLetter) MaxColors.Cyan else MaxColors.Purple, modifier = Modifier.widthIn(min = 62.dp), textAlign = TextAlign.Center)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(if (visibleLetter) "Write this letter" else "Listen, then write", fontWeight = FontWeight.Bold)
                    Text("Only the correct start star is shown.", color = MaxColors.TextSecondary)
                    if (didSpeechFail) {
                        Text(
                            if (phonics) "The sound could not play, so the letter is shown. Tap Hear to try again."
                            else "The voice could not play, so the letter is shown. Tap Hear to try again.",
                            color = MaxColors.Gold,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!phonics) CueButton("See it", showLetter) { showLetter = true }
                        CueButton("Hear it", !showLetter && !didSpeechFail, enabled = store.voiceEnabled) {
                            showLetter = false; didSpeechFail = false; speech.speakLetterSound(glyph)
                        }
                    }
                }
                IconButton(
                    onClick = { didSpeechFail = false; speech.speakLetterSound(glyph) },
                    enabled = store.voiceEnabled,
                ) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Hear the letter sound") }
            }
        }
    }
    val traceArea: @Composable (Modifier) -> Unit = { traceModifier ->
        Box(traceModifier, contentAlignment = Alignment.Center) {
            CometTracePad(
                glyph, TraceAssistance.FLY_SOLO, strokeIndex, completed, active,
                store.writingLinesEnabled, store.writingScalePercent, store.stylusOnly,
                correction, false, null,
                Modifier.fillMaxWidth().aspectRatio(1.18f).widthIn(max = 660.dp),
                { point -> warnedDuringGesture = false; locked = false; handle(validator.begin(point), point) },
                { point -> if (!locked) handle(validator.add(point), point) },
                { point -> if (!locked) handle(validator.end(point), point, true) },
            )
        }
    }
    val actions: @Composable () -> Unit = {
        Text(feedback, color = if (correction == null) MaxColors.Cyan else MaxColors.Gold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryAction("Restart", { validatorGeneration++; active = emptyList(); correction = null }, Modifier.weight(1f))
            SecondaryAction(
                "Hear",
                { didSpeechFail = false; speech.speakLetterSound(glyph) },
                Modifier.weight(1f),
                enabled = store.voiceEnabled,
            )
            SecondaryAction("Tools", { active = emptyList(); validatorGeneration++; showTools = true }, Modifier.weight(1f))
        }
    }
    val sidebar: @Composable (Modifier) -> Unit = { sidebarModifier ->
        Column(sidebarModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            header()
            prompt(Modifier.fillMaxWidth())
            actions()
        }
    }
    SpaceBackground {
        Box(Modifier.fillMaxSize()) {
            if (landscape) {
                Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (leftHanded) {
                        traceArea(Modifier.weight(1f).fillMaxHeight())
                        sidebar(Modifier.weight(.46f).fillMaxHeight().verticalScroll(rememberScrollState()))
                    } else {
                        sidebar(Modifier.weight(.46f).fillMaxHeight().verticalScroll(rememberScrollState()))
                        traceArea(Modifier.weight(1f).fillMaxHeight())
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    header()
                    prompt(Modifier.fillMaxWidth().padding(horizontal = 12.dp))
                    traceArea(Modifier.weight(1f).padding(horizontal = 12.dp))
                    Box(Modifier.padding(horizontal = 12.dp)) { Column { actions() } }
                }
            }
            if (letterComplete) RecallCompletionOverlay(glyph, rewards.last(), targetIndex == targets.lastIndex, ::nextTarget)
            if (sessionComplete) RecallSessionSummary(title, rewards, onBack)
        }
    }
    if (showTools) CometInGameToolsDialog(store) { showTools = false }
}

@Composable
private fun CueButton(title: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(containerColor = if (selected) MaxColors.Cyan else MaxColors.SpaceRaised),
    ) { Text(title, color = if (selected) MaxColors.SpaceDark else Color.White) }
}

@Composable
private fun RecallCompletionOverlay(glyph: CometGlyph, reward: CometReward, final: Boolean, onContinue: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .78f)), contentAlignment = Alignment.Center) {
        GameCard(Modifier.padding(24.dp).widthIn(max = 480.dp)) {
            Column(Modifier.padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("${glyph.character} complete!", style = MaterialTheme.typography.headlineMedium)
                Text("${reward.score} / 100", style = MaterialTheme.typography.displaySmall, color = MaxColors.Cyan)
                Text("+${reward.points} comet points", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                PrimaryAction(if (final) "See mission summary" else "Next mission", onContinue, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
            }
        }
    }
}

@Composable
private fun RecallSessionSummary(title: String, rewards: List<CometReward>, onBack: () -> Unit) {
    val average = rewards.map(CometReward::score).average().toInt()
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .84f)), contentAlignment = Alignment.Center) {
        GameCard(Modifier.padding(24.dp).widthIn(max = 520.dp)) {
            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("$title complete!", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    SummaryMetric("Average", average.toString())
                    SummaryMetric("Points", rewards.sumOf(CometReward::points).toString())
                    SummaryMetric("Mastered", rewards.count { it.score >= 90 }.toString())
                }
                PrimaryAction("Back to missions", onBack, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
            }
        }
    }
}

@Composable
private fun SummaryMetric(title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = MaxColors.Cyan)
        Text(title, color = MaxColors.TextSecondary)
    }
}
