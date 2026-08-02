package com.maxpuzzles.fire.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.audio.CometSpeechService
import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.data.ScoreBreakdown
import com.maxpuzzles.fire.data.TraceAssistance
import com.maxpuzzles.fire.data.WritingAttempt
import com.maxpuzzles.fire.data.WritingHand
import com.maxpuzzles.fire.data.WritingMissionMode
import com.maxpuzzles.fire.game.CometGlyph
import com.maxpuzzles.fire.game.CometReward
import com.maxpuzzles.fire.game.promptTitle
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.MaxIconButton
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.rememberGameFeedback
import com.maxpuzzles.fire.ui.theme.MaxColors

@Composable
internal fun CometPaperMissionScreen(
    targets: List<CometGlyph>,
    store: PlayerStore,
    onPuzzleComplete: () -> Unit,
    onBack: () -> Unit,
) {
    if (targets.isEmpty()) return
    val context = LocalContext.current
    val speech = remember(context, store.voiceVolume) { CometSpeechService(context, store.voiceVolume) }
    DisposableEffect(speech) { onDispose { speech.close() } }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var showsExample by rememberSaveable(index) { mutableStateOf(true) }
    val rewards = remember { mutableStateListOf<CometReward>() }
    var complete by rememberSaveable { mutableStateOf(false) }
    var exitConfirmation by remember { mutableStateOf(false) }
    val glyph = targets[index]
    val gameFeedback = rememberGameFeedback(store.soundEnabled, store.soundEffectsVolume)

    LaunchedEffect(index) {
        if (store.voiceEnabled) speech.speakLesson(glyph)
    }

    fun assess(score: Int) {
        val reward = CometReward(score, score / 10, 0, paperBreakdown(score))
        rewards += reward
        store.recordWritingAttempt(
            WritingAttempt(
                profileId = store.activeProfileId.orEmpty(),
                character = glyph.character,
                assistance = TraceAssistance.CONNECT_STARS,
                score = score,
                pointsEarned = reward.points,
                breakdown = reward.breakdown,
                trace = emptyList(),
                corrections = if (showsExample) setOf("example-visible") else emptySet(),
                mode = WritingMissionMode.PAPER_TRANSFER,
            ),
        )
        if (index == targets.lastIndex) gameFeedback.complete() else gameFeedback.correct()
        onPuzzleComplete()
        if (index == targets.lastIndex) complete = true else index++
    }

    fun requestExit() {
        if (complete) onBack() else exitConfirmation = true
    }

    BackHandler(onBack = ::requestExit)
    SpaceBackground {
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(Modifier.fillMaxWidth().widthIn(max = 720.dp), verticalAlignment = Alignment.CenterVertically) {
                    MaxIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back to Comet Writer", ::requestExit)
                    Column(Modifier.weight(1f)) {
                        Text("Paper Mission", style = MaterialTheme.typography.titleLarge)
                        Text("Symbol ${index + 1} of ${targets.size} · screen to real paper", color = MaxColors.Cyan)
                    }
                    Text("☄ ${store.activeProfile()?.cometPoints ?: 0}", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                }
                GameCard(Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("▤", style = MaterialTheme.typography.headlineMedium, color = MaxColors.Gold)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text("Write ${glyph.promptTitle} three times on paper", fontWeight = FontWeight.Bold)
                            Text(glyph.formationCue, color = MaxColors.TextSecondary)
                        }
                        IconButton({ speech.speakLesson(glyph) }) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Hear the formation") }
                    }
                }
                if (showsExample) {
                    CometTracePad(
                        glyph = glyph,
                        assistance = TraceAssistance.FOLLOW_GLOW,
                        currentStrokeIndex = 0,
                        completedTraces = emptyList(),
                        activeTrace = emptyList(),
                        writingLines = true,
                        scalePercent = store.writingScalePercent,
                        stylusOnly = false,
                        correction = null,
                        hintVisible = true,
                        demonstrationFrame = null,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp).height(250.dp),
                        onBegin = {}, onMove = {}, onEnd = {}, inputEnabled = false,
                    )
                } else {
                    GameCard(Modifier.fillMaxWidth().widthIn(max = 720.dp).height(250.dp)) {
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text("◉̸", style = MaterialTheme.typography.displaySmall, color = MaxColors.Purple)
                            Text("Example hidden — write from memory", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                TextButton(onClick = { showsExample = !showsExample }) {
                    Text(if (showsExample) "Hide example" else "Show example", color = MaxColors.Cyan)
                }
                GameCard(Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                        Text("✋", style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (store.activeProfile()?.writingHand == WritingHand.LEFT)
                                "Left-handed: tilt the top of the paper slightly right and keep your hand below the writing line."
                            else
                                "Right-handed: tilt the top of the paper slightly left and keep your helping hand steady on the page.",
                            color = MaxColors.TextSecondary,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
                GameCard(Modifier.fillMaxWidth().widthIn(max = 720.dp)) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("How did your best one look?", style = MaterialTheme.typography.titleLarge)
                        Text("Choose honestly — every answer earns points for practising.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssessmentButton("Try again", "↻", 60, MaxColors.Purple, Modifier.weight(1f), ::assess)
                            AssessmentButton("Nearly", "👍", 78, MaxColors.Cyan, Modifier.weight(1f), ::assess)
                            AssessmentButton("Nailed it", "★", 92, MaxColors.Primary, Modifier.weight(1f), ::assess)
                        }
                    }
                }
            }
            if (complete) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .72f)), contentAlignment = Alignment.Center) {
                GameCard(Modifier.padding(24.dp).widthIn(max = 430.dp)) {
                    Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("▣✓", style = MaterialTheme.typography.displaySmall, color = MaxColors.Primary)
                        Text("Paper Mission complete", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        Text("You transferred ${targets.size} formations off screen and earned ${rewards.sumOf(CometReward::points)} Comet Points.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
                        PrimaryAction("Back to missions", onBack, Modifier.fillMaxWidth(), color = MaxColors.Primary)
                    }
                }
            }
        }
    }
    if (exitConfirmation) AlertDialog(
        onDismissRequest = { exitConfirmation = false },
        title = { Text("Leave Paper Mission?") },
        text = { Text("Completed self-checks are saved, but this unfinished paper step will reset.") },
        confirmButton = { TextButton(onClick = onBack) { Text("Leave session") } },
        dismissButton = { TextButton(onClick = { exitConfirmation = false }) { Text("Keep practising") } },
    )
}

@Composable
private fun AssessmentButton(
    title: String,
    icon: String,
    score: Int,
    color: Color,
    modifier: Modifier,
    onAssess: (Int) -> Unit,
) {
    Button(
        onClick = { onAssess(score) },
        modifier = modifier.height(76.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color.copy(alpha = if (score >= 90) 1f else .34f)),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(icon, style = MaterialTheme.typography.titleLarge)
            Text(title, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

private fun paperBreakdown(score: Int): ScoreBreakdown {
    val path = (score * .40f).toInt()
    val formation = (score * .25f).toInt()
    val line = (score * .15f).toInt()
    val smooth = (score * .10f).toInt()
    return ScoreBreakdown(path, formation, line, smooth, score - path - formation - line - smooth)
}
