package com.maxpuzzles.fire.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.R
import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.data.ScoreBreakdown
import com.maxpuzzles.fire.data.TraceAssistance
import com.maxpuzzles.fire.data.WritingAttempt
import com.maxpuzzles.fire.data.WritingMissionMode
import com.maxpuzzles.fire.game.CometGlyph
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.MaxIconButton
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.theme.MaxColors
import java.util.Calendar

private enum class DailyStage(val title: String, val detail: String, val symbol: String) {
    WARMUP("Warm up your hand", "Flight School route", "✈"),
    GUIDED("Build one formation", "Three levels of help", "✎"),
    SOUND("Listen and recall", "Three letter clues", "♫"),
    WORD("Write a whole word", "Two words on one line", "abc"),
    PAPER("Take it onto paper", "Real-pencil transfer", "▤"),
}

@Composable
internal fun CometDailyMissionScreen(
    glyphs: List<CometGlyph>,
    store: PlayerStore,
    onPuzzleComplete: () -> Unit,
    onBack: () -> Unit,
) {
    var stageName by rememberSaveable { mutableStateOf<String?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    val stage = stageName?.let { saved -> DailyStage.entries.firstOrNull { it.name == saved } }
    val dayStart = remember { Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis }
    val todayAttempts = remember(revision) { store.writingAttempts().filter { it.timestamp >= dayStart } }
    val completed = remember(todayAttempts) {
        buildSet {
            if (todayAttempts.count { it.mode == WritingMissionMode.FLIGHT_SCHOOL } >= 6) add(DailyStage.WARMUP)
            if (todayAttempts.any { it.mode == WritingMissionMode.GUIDED }) add(DailyStage.GUIDED)
            if (todayAttempts.count { it.mode == WritingMissionMode.PHONICS } >= 3) add(DailyStage.SOUND)
            if (todayAttempts.count { it.mode in setOf(WritingMissionMode.WORD, WritingMissionMode.ALIEN_MAIL) && it.pointsEarned >= 30 } >= 2) add(DailyStage.WORD)
            if (todayAttempts.count { it.mode == WritingMissionMode.PAPER_TRANSFER } >= 3) add(DailyStage.PAPER)
        }
    }
    val nextStage = DailyStage.entries.firstOrNull { it !in completed }
    val isComplete = completed.size == DailyStage.entries.size

    LaunchedEffect(isComplete, revision) {
        if (isComplete && todayAttempts.none { it.mode == WritingMissionMode.DAILY_MISSION }) {
            store.recordWritingAttempt(
                WritingAttempt(
                    profileId = store.activeProfileId.orEmpty(),
                    character = "★",
                    assistance = TraceAssistance.CONNECT_STARS,
                    score = 100,
                    pointsEarned = 25,
                    breakdown = ScoreBreakdown(40, 25, 15, 10, 10),
                    trace = emptyList<NormalizedPoint>(),
                    mode = WritingMissionMode.DAILY_MISSION,
                ),
            )
            onPuzzleComplete()
            revision++
        }
    }

    fun returnFromStage() { stageName = null; revision++ }

    if (stage != null) {
        when (stage) {
            DailyStage.WARMUP -> CometFlightSchool(store, onPuzzleComplete, ::returnFromStage)
            DailyStage.GUIDED -> GuidedCometGame(
                glyph = glyphs.filter { it.character.firstOrNull()?.isLowerCase() == true }
                    .sortedBy { store.masteryForCharacter(it.character).ordinal }.first(),
                store = store,
                voiceEnabled = store.voiceEnabled,
                voiceVolume = store.voiceVolume,
                onComplete = { onPuzzleComplete(); revision++ },
                onNext = { returnFromStage() },
                onExit = ::returnFromStage,
            )
            DailyStage.SOUND -> CometRecallMissionScreen(
                phonics = true,
                targets = "msa".mapNotNull { character -> glyphs.firstOrNull { it.character == character.toString() } },
                store = store,
                onPuzzleComplete = { onPuzzleComplete(); revision++ },
                onBack = ::returnFromStage,
            )
            DailyStage.WORD -> CometWordSessionScreen(
                alienMail = false,
                glyphs = glyphs,
                store = store,
                sessionLength = 2,
                onPuzzleComplete = { onPuzzleComplete(); revision++ },
                onExit = ::returnFromStage,
            )
            DailyStage.PAPER -> CometPaperMissionScreen(
                targets = glyphs.filter { it.character.firstOrNull()?.isLowerCase() == true }
                    .sortedBy { store.masteryForCharacter(it.character).ordinal }.take(3),
                store = store,
                onPuzzleComplete = { onPuzzleComplete(); revision++ },
                onBack = ::returnFromStage,
            )
        }
        return
    }

    BackHandler(onBack = onBack)
    SpaceBackground {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth().widthIn(max = 700.dp), verticalAlignment = Alignment.CenterVertically) {
                MaxIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back to Comet Writer", onBack)
                Column(Modifier.weight(1f)) {
                    Text("Today’s Comet Mission", style = MaterialTheme.typography.titleLarge)
                    Text("A balanced 10-minute writing journey", color = MaxColors.TextSecondary)
                }
            }
            GameCard(Modifier.fillMaxWidth().widthIn(max = 700.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.foundation.Image(painterResource(R.drawable.alien_nova), "Nova", Modifier.padding(end = 14.dp).widthIn(max = 84.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(if (isComplete) "Mission accomplished!" else "${completed.size} of ${DailyStage.entries.size} stages complete", style = MaterialTheme.typography.titleLarge)
                        LinearProgressIndicator(
                            progress = { completed.size.toFloat() / DailyStage.entries.size },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaxColors.Primary,
                        )
                        Text(if (isComplete) "Your 25-point mission bonus is secured." else "Next up: ${nextStage?.title ?: "Finish strong"}", color = if (isComplete) MaxColors.Gold else MaxColors.Cyan)
                    }
                }
            }
            DailyStage.entries.forEachIndexed { index, item ->
                val isDone = item in completed
                val available = item == nextStage || isDone || isComplete
                Button(
                    onClick = { if (available) stageName = item.name },
                    enabled = available,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 700.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaxColors.SpaceRaised.copy(alpha = .94f)),
                ) {
                    Text(if (isDone) "✓" else if (available) item.symbol else "🔒", style = MaterialTheme.typography.titleLarge, color = if (isDone) MaxColors.Primary else MaxColors.Cyan)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp), horizontalAlignment = Alignment.Start) {
                        Text(item.title, fontWeight = FontWeight.Bold, color = if (available) Color.White else MaxColors.TextSecondary)
                        Text(if (isDone) "Complete today" else item.detail, color = if (isDone) MaxColors.Primary else MaxColors.TextSecondary)
                    }
                    if (available && !isDone) Text("›", style = MaterialTheme.typography.headlineMedium, color = MaxColors.Cyan)
                }
            }
            GameCard(Modifier.fillMaxWidth().widthIn(max = 700.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("🎁", style = MaterialTheme.typography.headlineMedium)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text("Daily mission bonus · 25 points", fontWeight = FontWeight.Bold)
                        Text("Awarded once per child per day after all five stages.", color = MaxColors.TextSecondary)
                    }
                    Text(if (isComplete) "✓" else "○", color = if (isComplete) MaxColors.Primary else MaxColors.TextSecondary, style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
    }
}
