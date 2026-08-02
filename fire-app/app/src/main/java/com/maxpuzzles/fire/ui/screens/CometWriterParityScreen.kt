package com.maxpuzzles.fire.ui.screens

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.R
import com.maxpuzzles.fire.audio.CometSpeechService
import com.maxpuzzles.fire.data.MasteryLevel
import com.maxpuzzles.fire.data.CustomWord
import com.maxpuzzles.fire.data.NormalizedPoint
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.data.TraceAssistance
import com.maxpuzzles.fire.data.WritingAttempt
import com.maxpuzzles.fire.data.WritingHand
import com.maxpuzzles.fire.data.WritingMissionMode
import com.maxpuzzles.fire.game.CometCorrectionKind
import com.maxpuzzles.fire.game.CometDemonstrationFrame
import com.maxpuzzles.fire.game.CometDemonstrationTimeline
import com.maxpuzzles.fire.game.CometGlyph
import com.maxpuzzles.fire.game.CometGlyphCatalog
import com.maxpuzzles.fire.game.CometPathValidator
import com.maxpuzzles.fire.game.CometPerformanceMetrics
import com.maxpuzzles.fire.game.CometReward
import com.maxpuzzles.fire.game.CometRewardCalculator
import com.maxpuzzles.fire.game.CometRecallTransform
import com.maxpuzzles.fire.game.CometScaleAdaptiveMatcher
import com.maxpuzzles.fire.game.CometStroke
import com.maxpuzzles.fire.game.CometStrokeQuality
import com.maxpuzzles.fire.game.CometStrokeValidation
import com.maxpuzzles.fire.game.cometStrokeQuality
import com.maxpuzzles.fire.game.appendCometPoint
import com.maxpuzzles.fire.game.promptTitle
import com.maxpuzzles.fire.game.recallTransformed
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.MaxIconButton
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.SecondaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.rememberGameFeedback
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private enum class WriterPage {
    MENU, CHOOSE, GAME, RECALL_PICKER, RECALL, PHONICS, WORD_ENTRY, WORD_GAME,
    WORD_SESSION, ALIEN_MAIL, FLIGHT, CONSTELLATION, DAILY, PAPER, SETTINGS,
}
private enum class WriterPracticeCategory(val title: String, val detail: String, val symbol: String) {
    DAILY("Today’s Mission", "A short, balanced practice journey", "🏁"),
    LETTERS("Letters & Numbers", "Choose one movement family", "abc"),
    SOUNDS("Sounds & Words", "Recall letters and build words", "♫"),
    PENCIL("Pencil Control", "Lines, paper practice and progress", "✎"),
}
private val guidedRounds = TraceAssistance.entries
private val teachingOrder = "c o a d g q e s f l i t j u y r n m h b p k v w x z"
    .split(" ") + ('A'..'Z').map(Char::toString) + (0..9).map(Int::toString)

@Composable
fun CometWriterParityModuleScreen(
    store: PlayerStore,
    voiceEnabled: Boolean,
    voiceVolume: Float,
    startingCharacter: String? = null,
    onPuzzleComplete: () -> Unit,
    onStartingCharacterFinished: (() -> Unit)? = null,
    onMissionControl: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val glyphs = remember { CometGlyphCatalog.load(context) }
    var pageName by rememberSaveable(startingCharacter) {
        mutableStateOf(if (startingCharacter == null) WriterPage.MENU.name else WriterPage.GAME.name)
    }
    var selectedCharacter by rememberSaveable(startingCharacter) { mutableStateOf(startingCharacter ?: "c") }
    var selectedWord by rememberSaveable { mutableStateOf("") }
    var selectedRecallCsv by rememberSaveable { mutableStateOf("m,s,a,t,p") }
    var selectedFamily by rememberSaveable { mutableStateOf<String?>(null) }
    var adultGateTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val page = WriterPage.entries.firstOrNull { it.name == pageName } ?: WriterPage.MENU
    val selectedGlyph = glyphs.firstOrNull { it.character == selectedCharacter } ?: glyphs.first()

    fun leaveGame() {
        if (startingCharacter != null) onStartingCharacterFinished?.invoke() else pageName = WriterPage.MENU.name
    }

    when (page) {
        WriterPage.MENU -> CometParityMenu(
            store = store,
            glyphs = glyphs,
            onContinue = {
                selectedCharacter = recommendedGlyphParity(glyphs, store).character
                pageName = WriterPage.GAME.name
            },
            onChoose = { pageName = WriterPage.CHOOSE.name },
            onFamily = { family -> selectedFamily = family; pageName = WriterPage.CHOOSE.name },
            onWord = { pageName = WriterPage.WORD_ENTRY.name },
            onRecall = { pageName = WriterPage.RECALL_PICKER.name },
            onWordMission = { pageName = WriterPage.WORD_SESSION.name },
            onPhonics = { pageName = WriterPage.PHONICS.name },
            onAlienMail = { pageName = WriterPage.ALIEN_MAIL.name },
            onFlight = { pageName = WriterPage.FLIGHT.name },
            onConstellation = { pageName = WriterPage.CONSTELLATION.name },
            onDaily = { pageName = WriterPage.DAILY.name },
            onPaper = { pageName = WriterPage.PAPER.name },
            onSettings = { pageName = WriterPage.SETTINGS.name },
            onMyWords = { adultGateTarget = "WORDS" },
            onMissionControl = { adultGateTarget = "OVERVIEW" },
            onBack = onBack,
        )
        WriterPage.CHOOSE -> CometQuickPractice(
            glyphs = glyphs,
            store = store,
            familyFilter = selectedFamily,
            onSelect = { selectedCharacter = it.character; pageName = WriterPage.GAME.name },
            onBack = { selectedFamily = null; pageName = WriterPage.MENU.name },
        )
        WriterPage.GAME -> GuidedCometGame(
            glyph = selectedGlyph,
            store = store,
            voiceEnabled = voiceEnabled,
            voiceVolume = voiceVolume,
            onComplete = {
                onPuzzleComplete()
                if (startingCharacter != null) onStartingCharacterFinished?.invoke()
            },
            onNext = { character ->
                selectedCharacter = character
                if (startingCharacter != null) onStartingCharacterFinished?.invoke()
            },
            onExit = ::leaveGame,
        )
        WriterPage.RECALL_PICKER -> CometRecallPicker(
            glyphs = glyphs,
            selectedCsv = selectedRecallCsv,
            onSelection = { selectedRecallCsv = it },
            onStart = { pageName = WriterPage.RECALL.name },
            onBack = { pageName = WriterPage.MENU.name },
        )
        WriterPage.RECALL -> CometRecallMissionScreen(
            phonics = false,
            targets = adaptiveRecallTargets(glyphs, store, selectedRecallCsv.split(',').filter(String::isNotBlank), 5),
            store = store,
            onPuzzleComplete = onPuzzleComplete,
            onBack = { pageName = WriterPage.MENU.name },
        )
        WriterPage.PHONICS -> CometRecallMissionScreen(
            phonics = true,
            targets = adaptiveRecallTargets(glyphs, store, "msatpincoegdrhflubkvywjqxz".map(Char::toString), 5),
            store = store,
            onPuzzleComplete = onPuzzleComplete,
            onBack = { pageName = WriterPage.MENU.name },
        )
        WriterPage.WORD_ENTRY -> CometWordEntry(
            value = selectedWord,
            onValue = { selectedWord = it },
            onStart = { pageName = WriterPage.WORD_GAME.name },
            onBack = { pageName = WriterPage.MENU.name },
        )
        WriterPage.WORD_GAME -> CometWordMission(
            word = selectedWord,
            glyphs = glyphs,
            store = store,
            onComplete = onPuzzleComplete,
            onExit = { pageName = WriterPage.MENU.name },
        )
        WriterPage.WORD_SESSION -> CometWordSessionScreen(
            alienMail = false,
            glyphs = glyphs,
            store = store,
            onPuzzleComplete = onPuzzleComplete,
            onExit = { pageName = WriterPage.MENU.name },
        )
        WriterPage.ALIEN_MAIL -> CometWordSessionScreen(
            alienMail = true,
            glyphs = glyphs,
            store = store,
            onPuzzleComplete = onPuzzleComplete,
            onExit = { pageName = WriterPage.MENU.name },
        )
        WriterPage.FLIGHT -> CometFlightSchool(
            store = store,
            onComplete = onPuzzleComplete,
            onBack = { pageName = WriterPage.MENU.name },
        )
        WriterPage.CONSTELLATION -> CometParityConstellation(glyphs, store, {
            selectedCharacter = it.character; pageName = WriterPage.GAME.name
        }) { pageName = WriterPage.MENU.name }
        WriterPage.DAILY -> CometDailyMissionScreen(
            glyphs = glyphs,
            store = store,
            onPuzzleComplete = onPuzzleComplete,
            onBack = { pageName = WriterPage.MENU.name },
        )
        WriterPage.PAPER -> CometPaperMissionScreen(
            targets = glyphs.filter { it.character.firstOrNull()?.isLowerCase() == true }
                .sortedWith(compareBy<CometGlyph> { store.masteryForCharacter(it.character).ordinal }.thenBy { teachingOrder.indexOf(it.character) })
                .take(3),
            store = store,
            onPuzzleComplete = onPuzzleComplete,
            onBack = { pageName = WriterPage.MENU.name },
        )
        WriterPage.SETTINGS -> CometParitySettings(store) { pageName = WriterPage.MENU.name }
    }
    adultGateTarget?.let { target ->
        CometAdultGateScreen(
            title = if (target == "WORDS") "My Words" else "Mission Control",
            detail = if (target == "WORDS") "Add names and classroom words, with an optional local voice prompt."
            else "Profiles, mastery, correction insights, trace replay and PDF reports.",
            onCancel = { adultGateTarget = null },
            onUnlock = { adultGateTarget = null; onMissionControl(target) },
        )
    }
}

@Composable
private fun CometParityMenu(
    store: PlayerStore,
    glyphs: List<CometGlyph>,
    onContinue: () -> Unit,
    onChoose: () -> Unit,
    onFamily: (String) -> Unit,
    onWord: () -> Unit,
    onRecall: () -> Unit,
    onWordMission: () -> Unit,
    onPhonics: () -> Unit,
    onAlienMail: () -> Unit,
    onFlight: () -> Unit,
    onConstellation: () -> Unit,
    onDaily: () -> Unit,
    onPaper: () -> Unit,
    onSettings: () -> Unit,
    onMyWords: () -> Unit,
    onMissionControl: () -> Unit,
    onBack: () -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var categoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val category = categoryName?.let { saved -> WriterPracticeCategory.entries.firstOrNull { it.name == saved } }
    val recommended = recommendedGlyphParity(glyphs, store)
    val practised = glyphs.count { store.bestWritingScore(it.character) != null }
    val wideMenu = LocalConfiguration.current.screenWidthDp >= 600
    CometImageBackground {
        LazyColumn(
            modifier = Modifier.fillMaxHeight().widthIn(max = 920.dp),
            contentPadding = PaddingValues(16.dp, 10.dp, 16.dp, 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MaxIconButton(Icons.Rounded.Close, "Close Comet Writer", onBack)
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                        Text("Comet Writer", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                        Text("Learn how every letter and number moves", color = MaxColors.TextSecondary)
                    }
                    Box(
                        Modifier.background(MaxColors.SpaceRaised.copy(alpha = .94f), RoundedCornerShape(16.dp)).padding(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("$practised/62  ·  ☄ ${store.activeProfile()?.cometPoints ?: 0}", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Text(
                    "Write with your finger, or use a stylus if you have one.",
                    color = MaxColors.Cyan,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().background(Color.Black.copy(alpha = .32f), RoundedCornerShape(14.dp)).padding(10.dp),
                )
            }
            item {
                GameCard(Modifier.fillMaxWidth().border(1.dp, MaxColors.Cyan.copy(alpha = .65f), RoundedCornerShape(24.dp))) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Image(painterResource(R.drawable.alien_nova), "Nova", Modifier.size(if (wideMenu) 92.dp else 68.dp), contentScale = ContentScale.Fit)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(if (practised == 0) "Ready for launch?" else "Continue your mission", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "Trace each symbol three ways: follow the glow, connect the stars, then fly solo.",
                                color = MaxColors.TextSecondary,
                            )
                            if (wideMenu) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    PrimaryAction(
                                        if (practised == 0) "Start with ${recommended.character}" else "Continue",
                                        onContinue, Modifier.weight(1f), color = MaxColors.Cyan,
                                    )
                                    SecondaryAction("Choose practice", onChoose, Modifier.weight(1f))
                                }
                            } else {
                                PrimaryAction(if (practised == 0) "Start with ${recommended.character}" else "Continue", onContinue, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
                                SecondaryAction("Choose practice", onChoose, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
            item {
                GameCard(Modifier.fillMaxWidth().clickable {
                    expanded = !expanded
                    if (!expanded) categoryName = null
                }) {
                    Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("More Practice", style = MaterialTheme.typography.titleLarge)
                            Text("Sounds, words, pencil control and every letter family", color = MaxColors.TextSecondary)
                        }
                        Icon(if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, if (expanded) "Collapse" else "Expand")
                    }
                }
            }
            if (expanded) {
                if (category == null) {
                    items(WriterPracticeCategory.entries, key = WriterPracticeCategory::name) { item ->
                        CometLaunchCard(item.title, item.detail, item.symbol) { categoryName = item.name }
                    }
                } else {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MaxIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back to practice categories", { categoryName = null })
                            Column {
                                Text(category.title, style = MaterialTheme.typography.titleLarge)
                                Text(category.detail, color = MaxColors.TextSecondary)
                            }
                        }
                    }
                    when (category) {
                        WriterPracticeCategory.DAILY -> item { CometLaunchCard("Today’s Comet Mission", "A balanced warm-up, formation, sound, word and paper journey.", "🏁", onDaily) }
                        WriterPracticeCategory.LETTERS -> {
                            item { CometLaunchCard("Magic C Comets", "Back and around", "↶") { onFamily("magicC") } }
                            item { CometLaunchCard("Downstroke Rockets", "Start high and go down", "↓") { onFamily("downstrokes") } }
                            item { CometLaunchCard("Scoop & Slant Stars", "Scoop or slant", "↘") { onFamily("scoops") } }
                            item { CometLaunchCard("Bump Robots", "Down, back up, and over", "〰") { onFamily("bumps") } }
                            item { CometLaunchCard("Special Shapes", "Watch each movement", "✎") { onFamily("specials") } }
                            item { CometLaunchCard("Number Nebula", "Write 0 to 9", "123") { onFamily("numbers") } }
                            item { CometLaunchCard("A–Z Constellation", "Tall, clear letters A to Z", "ABC") { onFamily("capitals") } }
                        }
                        WriterPracticeCategory.SOUNDS -> {
                            item { CometLaunchCard("Letter Recall", "See it or hear it, then write it from memory.", "👂", onRecall) }
                            item { CometLaunchCard("Word Mission", "Write a whole common word on one writing line.", "word", onWordMission) }
                            item { CometLaunchCard("Choose a Word", "Type a word using 1–10 English letters, then write it straight away.", "⌨", onWord) }
                            item { CometLaunchCard("Letter Sound Mission", "Hear a letter sound, remember it, then write it.", "🔊", onPhonics) }
                            item { CometLaunchCard("Alien Mail", "Write complete words to send messages to Nova.", "✉", onAlienMail) }
                        }
                        WriterPracticeCategory.PENCIL -> {
                            item { CometLaunchCard("Flight School", "Build pencil control with lines, slants, curves and loops.", "✈", onFlight) }
                            item { CometLaunchCard("My Constellation", "See secure formations light up and choose what to revisit.", "✦", onConstellation) }
                            item { CometLaunchCard("Paper Mission", "Move from the screen to real pencil-and-paper writing.", "▤", onPaper) }
                            item { CometLaunchCard("Writing Pad Tools", "Hand, writing lines, size and stylus", "⚙", onSettings) }
                        }
                    }
                }
            }
            item { CometSectionTitle("For grown-ups") }
            item { Text("Protected by a grown-up check. Progress and recordings stay on this device.", color = MaxColors.TextSecondary) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CometSmallCard("My Words", "Add names and classroom words", Modifier.weight(1f), onMyWords)
                    CometSmallCard("Mission Control", "See writing progress", Modifier.weight(1f), onMissionControl)
                }
            }
        }
    }
}

@Composable
private fun CometImageBackground(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(MaxColors.SpaceDark)) {
        Image(painterResource(R.drawable.splash_background), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = .52f)
        Box(Modifier.fillMaxSize().background(Color(0xA800071B)))
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { content() }
        }
    }
}

@Composable
private fun CometAdultGateScreen(
    title: String,
    detail: String,
    onCancel: () -> Unit,
    onUnlock: () -> Unit,
) {
    var left by remember { mutableIntStateOf(Random.nextInt(12, 20)) }
    var right by remember { mutableIntStateOf(Random.nextInt(6, 10)) }
    var answer by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (answer.toIntOrNull() == left * right) {
            onUnlock()
        } else {
            error = "That answer is not right. Here is a new grown-up check."
            left = Random.nextInt(12, 20)
            right = Random.nextInt(6, 10)
            answer = ""
        }
    }

    BackHandler(onBack = onCancel)
    Box(Modifier.fillMaxSize().background(MaxColors.SpaceDark), contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(Modifier.fillMaxWidth()) { MaxIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Go back", onCancel) }
            Text("✓", style = MaterialTheme.typography.displaySmall, color = MaxColors.Cyan)
            Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Text(detail, color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
            Text("GROWN-UP CHECK", color = MaxColors.Gold, style = MaterialTheme.typography.labelMedium)
            Text("What is $left × $right?", style = MaterialTheme.typography.displaySmall, textAlign = TextAlign.Center)
            OutlinedTextField(
                value = answer,
                onValueChange = { answer = it.filter(Char::isDigit).take(3); error = null },
                label = { Text("Answer") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                isError = error != null,
                supportingText = error?.let { message -> ({ Text(message) }) },
                modifier = Modifier.widthIn(max = 210.dp),
            )
            PrimaryAction("Unlock", ::submit, Modifier.fillMaxWidth(), enabled = answer.isNotBlank(), color = MaxColors.Cyan)
            SecondaryAction("Cancel", onCancel, Modifier.fillMaxWidth())
        }
    }
}

@Composable private fun CometSectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaxColors.Cyan, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun CometLaunchCard(title: String, detail: String, symbol: String, onClick: () -> Unit) {
    GameCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(symbol, style = MaterialTheme.typography.headlineMedium, color = MaxColors.Gold, textAlign = TextAlign.Center, modifier = Modifier.size(46.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(detail, color = MaxColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun CometSmallCard(title: String, detail: String, modifier: Modifier, onClick: () -> Unit) {
    GameCard(modifier.clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaxColors.TextSecondary)
        }
    }
}

@Composable
private fun CometQuickPractice(
    glyphs: List<CometGlyph>,
    store: PlayerStore,
    familyFilter: String?,
    onSelect: (CometGlyph) -> Unit,
    onBack: () -> Unit,
) {
    var tab by rememberSaveable(familyFilter) {
        mutableStateOf(if (familyFilter == "capitals") "ABC" else if (familyFilter == "numbers") "123" else "abc")
    }
    val categoryGlyphs = when (tab) {
        "ABC" -> glyphs.filter { it.character.first().isUpperCase() }.sortedBy { teachingOrder.indexOf(it.character) }
        "123" -> glyphs.filter { it.character.first().isDigit() }.sortedBy { teachingOrder.indexOf(it.character) }
        else -> glyphs.filter { it.character.first().isLowerCase() }.sortedBy { teachingOrder.indexOf(it.character) }
    }
    val visible = familyFilter?.let { family -> categoryGlyphs.filter { it.family == family } } ?: categoryGlyphs
    val recommendations = visible.sortedWith(
        compareBy<CometGlyph> { store.masteryForCharacter(it.character).ordinal }
            .thenBy { store.bestWritingScore(it.character) ?: -1 }
            .thenBy { teachingOrder.indexOf(it.character) },
    ).take(3)
    CometImageBackground {
        Column(Modifier.fillMaxSize()) {
            CometHeader(familyFilter?.let(::familyTitle) ?: "Quick Practice", onBack)
            Text(
                if (familyFilter == null) "Pick one symbol and start straight away" else familyHint(familyFilter),
                color = MaxColors.TextSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp),
            )
            GameCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("✦  Good ones to practise next", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        recommendations.forEach { glyph ->
                            Button(
                                onClick = { onSelect(glyph) },
                                modifier = Modifier.weight(1f).height(66.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaxColors.Purple.copy(alpha = .38f)),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(glyph.character, style = MaterialTheme.typography.headlineSmall)
                                    Text(store.masteryForCharacter(glyph.character).title, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
            if (familyFilter == null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                listOf("abc", "ABC", "123").forEach { value -> FilterChip(tab == value, { tab = value }, { Text(value) }) }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(68.dp),
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 30.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visible, key = CometGlyph::character) {
                    CometGlyphButton(it, store.masteryForCharacter(it.character), store.bestWritingScore(it.character), onSelect)
                }
            }
        }
    }
}

@Composable
private fun CometRecallPicker(
    glyphs: List<CometGlyph>,
    selectedCsv: String,
    onSelection: (String) -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit,
) {
    val order = "msatpincoegdrhflubkvywjqxz".map(Char::toString)
    val selected = selectedCsv.split(',').filter(String::isNotBlank).toSet()
    val available = order.mapNotNull { character -> glyphs.firstOrNull { it.character == character } }
    CometImageBackground {
        Column(Modifier.fillMaxSize()) {
            CometHeader("Choose recall letters", onBack)
            Text(
                "Choose 1–8 letters. The mission keeps your teaching order and adapts the set to what needs practice.",
                color = MaxColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            )
            LazyVerticalGrid(
                columns = GridCells.Adaptive(68.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(available, key = CometGlyph::character) { glyph ->
                    val isSelected = glyph.character in selected
                    Button(
                        onClick = {
                            val next = when {
                                isSelected && selected.size > 1 -> selected - glyph.character
                                !isSelected && selected.size < 8 -> selected + glyph.character
                                else -> selected
                            }
                            onSelection(order.filter(next::contains).joinToString(","))
                        },
                        modifier = Modifier.size(64.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) MaxColors.Cyan else MaxColors.SpaceRaised),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text(glyph.character, color = if (isSelected) MaxColors.SpaceDark else Color.White, style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }
            PrimaryAction(
                "Start Letter Recall",
                onStart,
                Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                enabled = selected.isNotEmpty(),
                color = MaxColors.Cyan,
            )
        }
    }
}

@Composable
private fun CometGlyphButton(glyph: CometGlyph, mastery: MasteryLevel, bestScore: Int?, onSelect: (CometGlyph) -> Unit) {
    Button(
        onClick = { onSelect(glyph) },
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = masteryColour(mastery)),
        modifier = Modifier.size(64.dp).semantics { contentDescription = "${glyph.character}, ${mastery.title}, ${bestScore?.let { "best score $it" } ?: "not scored"}" },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(glyph.character, style = MaterialTheme.typography.headlineSmall, color = if (mastery == MasteryLevel.MASTERED) MaxColors.SpaceDark else Color.White)
            bestScore?.let { Text(it.toString(), style = MaterialTheme.typography.labelSmall, color = if (mastery == MasteryLevel.MASTERED) MaxColors.SpaceDark else Color.White) }
        }
    }
}

@Composable
private fun CometHeader(title: String, onBack: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        MaxIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).semantics { heading() })
        if (trailing != null) trailing() else Spacer(Modifier.size(48.dp))
    }
}

@Composable
internal fun GuidedCometGame(
    glyph: CometGlyph,
    store: PlayerStore,
    voiceEnabled: Boolean,
    voiceVolume: Float = store.voiceVolume,
    onComplete: () -> Unit,
    onNext: (String) -> Unit,
    onExit: () -> Unit,
) {
    var round by rememberSaveable(glyph.character) { mutableIntStateOf(0) }
    var strokeIndex by rememberSaveable(glyph.character, round) { mutableIntStateOf(0) }
    var validatorGeneration by remember { mutableIntStateOf(0) }
    var activeTrace by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    val completed = remember(glyph.character, round) { mutableStateListOf<List<NormalizedPoint>>() }
    val qualities = remember(glyph.character, round) { mutableStateListOf<CometStrokeQuality>() }
    val corrections = remember(glyph.character, round) { mutableStateMapOf<CometCorrectionKind, Int>() }
    var correction by remember { mutableStateOf<CometCorrectionKind?>(null) }
    var feedback by remember { mutableStateOf(guidedRounds[round].instruction) }
    var usedHint by remember { mutableStateOf(false) }
    var showPath by remember { mutableStateOf(false) }
    var roundComplete by remember { mutableStateOf(false) }
    var finalReward by remember { mutableStateOf<CometReward?>(null) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showTools by remember { mutableStateOf(false) }
    var autoCompleted by remember { mutableStateOf(false) }
    var warnedDuringGesture by remember { mutableStateOf(false) }
    var recallTransform by remember(glyph.character, round) {
        mutableStateOf<CometRecallTransform?>(null)
    }
    val assistance = guidedRounds[round]
    val animationsEnabled = rememberCometAnimationsEnabled()
    val demonstration = remember(glyph.character) { CometDemonstrationTimeline(glyph.strokes) }
    val demonstrationClock = remember(glyph.character) { Animatable(0f) }
    val demonstrationFrame: CometDemonstrationFrame? = when {
        !showPath -> null
        animationsEnabled -> demonstration.frame(demonstrationClock.value)
        else -> CometDemonstrationFrame(glyph.strokes.size, null, 1f)
    }
    val speaker = rememberParitySpeaker(voiceVolume)
    val gameFeedback = rememberGameFeedback(store.soundEnabled, store.soundEffectsVolume)
    val currentStroke = glyph.strokes[strokeIndex.coerceIn(0, glyph.strokes.lastIndex)]
    val validator = remember(
        glyph.character,
        round,
        strokeIndex,
        validatorGeneration,
        store.writingLinesEnabled,
    ) {
        CometPathValidator(
            currentStroke,
            enforcesBaseline = store.writingLinesEnabled,
        )
    }
    val configuration = LocalConfiguration.current
    val landscape = configuration.screenWidthDp > configuration.screenHeightDp
    val leftHanded = store.activeProfile()?.writingHand == WritingHand.LEFT

    LaunchedEffect(glyph.character, voiceEnabled) {
        if (voiceEnabled) speaker.speak(glyph)
    }

    fun correctionMessage(kind: CometCorrectionKind): String =
        if (assistance == TraceAssistance.FLY_SOLO) {
            when (kind) {
                CometCorrectionKind.START -> "Begin at the next green star."
                CometCorrectionKind.DIRECTION -> "Try the taught movement direction."
                CometCorrectionKind.TRACK -> "Let’s look at the shape once more."
                CometCorrectionKind.BASELINE -> "Keep this one above the writing line."
                CometCorrectionKind.FINISH -> "Finish the whole movement before lifting."
            }
        } else {
            when (kind) {
                CometCorrectionKind.START -> "Begin on the green star."
                CometCorrectionKind.DIRECTION -> "Turn around — follow the arrow."
                CometCorrectionKind.TRACK -> "Stay close to the glowing trail."
                CometCorrectionKind.BASELINE -> "Keep this one above the writing line."
                CometCorrectionKind.FINISH -> "Reach the glowing end of the trail."
            }
        }

    fun reject(kind: CometCorrectionKind) {
        if (warnedDuringGesture) return
        warnedDuringGesture = true
        gameFeedback.incorrect()
        correction = kind
        feedback = correctionMessage(kind)
        corrections[kind] = (corrections[kind] ?: 0) + 1
        validatorGeneration++
        activeTrace = emptyList()
        autoCompleted = false
    }

    fun finishStroke(trace: List<NormalizedPoint>) {
        if (autoCompleted || trace.isEmpty()) return
        autoCompleted = true
        completed += trace
        qualities += cometStrokeQuality(
            trace,
            currentStroke.recallTransformed(
                if (assistance == TraceAssistance.FLY_SOLO) recallTransform else null,
            ),
        )
        correction = null
        feedback = "Lovely! Find star ${strokeIndex + 2}."
        if (strokeIndex < glyph.strokes.lastIndex) {
            gameFeedback.correct()
            strokeIndex++
            validatorGeneration++
            activeTrace = emptyList()
            autoCompleted = false
            feedback = "Lovely! Find star ${strokeIndex + 1}."
        } else {
            gameFeedback.correct()
            activeTrace = emptyList()
            feedback = "Trail complete!"
            roundComplete = true
        }
    }

    fun handleValidation(result: CometStrokeValidation, point: NormalizedPoint, ending: Boolean = false) {
        when (result) {
            CometStrokeValidation.Ready -> {
                val recovered = correction != null
                correction = null
                activeTrace = listOf(point)
                feedback = when {
                    recovered -> "That’s it — keep going."
                    currentStroke.isDot -> "Tap the dot."
                    else -> "Now follow the arrow."
                }
            }
            is CometStrokeValidation.Advanced -> {
                if (!ending && !autoCompleted) activeTrace = appendCometPoint(activeTrace, point)
                if (result.progress > .55f) feedback = "Keep going to the end."
            }
            CometStrokeValidation.Complete -> finishStroke((activeTrace + point).distinct())
            CometStrokeValidation.WrongStart -> reject(CometCorrectionKind.START)
            CometStrokeValidation.WrongDirection -> reject(CometCorrectionKind.DIRECTION)
            CometStrokeValidation.OffTrack -> reject(CometCorrectionKind.TRACK)
            CometStrokeValidation.BelowBaseline -> reject(CometCorrectionKind.BASELINE)
            CometStrokeValidation.Incomplete -> reject(CometCorrectionKind.FINISH)
        }
    }

    fun beginStroke(point: NormalizedPoint) {
        warnedDuringGesture = false
        autoCompleted = false
        if (assistance != TraceAssistance.FLY_SOLO) {
            handleValidation(validator.begin(point), point)
            return
        }

        if (!CometScaleAdaptiveMatcher.canBegin(point, currentStroke, recallTransform)) {
            reject(CometCorrectionKind.START)
            return
        }
        correction = null
        activeTrace = listOf(point)
        feedback = if (currentStroke.isDot) "Tap the dot." else "Write it in your own size."
    }

    fun moveStroke(point: NormalizedPoint) {
        if (autoCompleted) return
        if (assistance != TraceAssistance.FLY_SOLO) {
            handleValidation(validator.add(point), point)
            return
        }
        if (activeTrace.isNotEmpty()) {
            activeTrace = appendCometPoint(activeTrace, point)
            feedback = "Keep going, then lift at the end."
        }
    }

    fun endStroke(point: NormalizedPoint) {
        if (autoCompleted) return
        if (assistance != TraceAssistance.FLY_SOLO) {
            handleValidation(validator.end(point), point, true)
            return
        }
        if (activeTrace.isEmpty()) return

        val trace = appendCometPoint(activeTrace, point)
        val match = CometScaleAdaptiveMatcher.match(
            trace,
            currentStroke,
            glyph.strokes.first().points.first(),
            recallTransform,
        )
        when (match.validation) {
            CometStrokeValidation.Complete -> {
                if (recallTransform == null) recallTransform = match.transform
                finishStroke(trace)
            }
            CometStrokeValidation.WrongStart -> reject(CometCorrectionKind.START)
            CometStrokeValidation.WrongDirection -> reject(CometCorrectionKind.DIRECTION)
            CometStrokeValidation.Incomplete -> reject(CometCorrectionKind.FINISH)
            else -> reject(CometCorrectionKind.TRACK)
        }
    }

    fun nextRound() {
        if (round < guidedRounds.lastIndex) {
            round++
            strokeIndex = 0
            validatorGeneration++
            activeTrace = emptyList()
            completed.clear()
            correction = null
            feedback = guidedRounds[round].instruction
            usedHint = false
            showPath = false
            roundComplete = false
            autoCompleted = false
            recallTransform = null
        } else {
            val reward = CometRewardCalculator.reward(
                CometPerformanceMetrics(qualities.toList(), corrections.toMap(), TraceAssistance.FLY_SOLO, usedHint),
            )
            finalReward = reward
            gameFeedback.complete()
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
                ),
            )
            onComplete()
            roundComplete = false
        }
    }

    fun resetRound() {
        strokeIndex = 0
        validatorGeneration++
        activeTrace = emptyList()
        completed.clear()
        correction = null
        feedback = assistance.instruction
        usedHint = false
        showPath = false
        roundComplete = false
        autoCompleted = false
        recallTransform = null
    }

    BackHandler { if (round > 0 || completed.isNotEmpty() || activeTrace.isNotEmpty()) showExitDialog = true else onExit() }
    LaunchedEffect(glyph.character, round, showPath, animationsEnabled) {
        if (!showPath) return@LaunchedEffect
        demonstrationClock.snapTo(0f)
        if (animationsEnabled) {
            demonstrationClock.animateTo(
                demonstration.totalDuration,
                animationSpec = tween((demonstration.totalDuration * 1_000).roundToInt(), easing = LinearEasing),
            )
            delay(550)
        } else {
            delay(2_000)
        }
        showPath = false
        feedback = assistance.instruction
    }
    LaunchedEffect(roundComplete, round) {
        if (roundComplete && round == guidedRounds.lastIndex) nextRound()
    }

    SpaceBackground {
        Box(Modifier.fillMaxSize()) {
            if (landscape) {
                Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (leftHanded) {
                        CometPadPanel(glyph, assistance, strokeIndex, completed, activeTrace, store, correction, showPath, demonstrationFrame, recallTransform, Modifier.weight(1f),
                            ::beginStroke, ::moveStroke, ::endStroke)
                        CometGameSidebar(glyph, round, feedback, store, speaker, ::resetRound, { usedHint = true; showPath = true }, { showTools = true }, { pageExit(round, completed, activeTrace, { showExitDialog = true }, onExit) }, Modifier.fillMaxHeight().weight(.48f))
                    } else {
                        CometGameSidebar(glyph, round, feedback, store, speaker, ::resetRound, { usedHint = true; showPath = true }, { showTools = true }, { pageExit(round, completed, activeTrace, { showExitDialog = true }, onExit) }, Modifier.fillMaxHeight().weight(.48f))
                        CometPadPanel(glyph, assistance, strokeIndex, completed, activeTrace, store, correction, showPath, demonstrationFrame, recallTransform, Modifier.weight(1f),
                            ::beginStroke, ::moveStroke, ::endStroke)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    CometGameHeader(glyph, round, store, speaker) { pageExit(round, completed, activeTrace, { showExitDialog = true }, onExit) }
                    CometPromptCard(glyph, assistance)
                    CometPadPanel(glyph, assistance, strokeIndex, completed, activeTrace, store, correction, showPath, demonstrationFrame, recallTransform, Modifier.weight(1f).padding(horizontal = 12.dp),
                        ::beginStroke, ::moveStroke, ::endStroke)
                    Text(feedback, color = if (correction == null) MaxColors.Cyan else MaxColors.Error, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(8.dp).semantics { contentDescription = "Writing feedback: $feedback" })
                    CometActions(::resetRound, { usedHint = true; showPath = true }) { showTools = true }
                }
            }

            if (roundComplete && round < guidedRounds.lastIndex) CometRoundOverlay(round, ::nextRound)
            finalReward?.let { reward ->
                val next = teachingOrder.getOrNull(teachingOrder.indexOf(glyph.character) + 1)
                CometFinalOverlay(glyph, reward, (3 - corrections.values.sum() / 3).coerceAtLeast(1), next, {
                    finalReward = null
                    next?.let(onNext)
                }, onExit)
            }
        }
    }

    if (showExitDialog) AlertDialog(
        onDismissRequest = { showExitDialog = false },
        title = { Text("Leave this flight?") },
        text = { Text("This unfinished handwriting flight will not be saved.") },
        confirmButton = { TextButton(onClick = onExit) { Text("Leave") } },
        dismissButton = { TextButton(onClick = { showExitDialog = false }) { Text("Keep writing") } },
    )
    if (showTools) CometInGameToolsDialog(store) { showTools = false }
}

private fun pageExit(
    round: Int,
    completed: List<List<NormalizedPoint>>,
    active: List<NormalizedPoint>,
    confirm: () -> Unit,
    exit: () -> Unit,
) = if (round > 0 || completed.isNotEmpty() || active.isNotEmpty()) confirm() else exit()

@Composable
private fun CometPadPanel(
    glyph: CometGlyph,
    assistance: TraceAssistance,
    strokeIndex: Int,
    completed: List<List<NormalizedPoint>>,
    active: List<NormalizedPoint>,
    store: PlayerStore,
    correction: CometCorrectionKind?,
    hintVisible: Boolean,
    demonstrationFrame: CometDemonstrationFrame?,
    recallTransform: CometRecallTransform?,
    modifier: Modifier,
    onBegin: (NormalizedPoint) -> Unit,
    onMove: (NormalizedPoint) -> Unit,
    onEnd: (NormalizedPoint) -> Unit,
) {
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        CometTracePad(
            glyph, assistance, strokeIndex, completed, active,
            store.writingLinesEnabled, store.writingScalePercent, store.stylusOnly,
            correction, hintVisible, demonstrationFrame,
            Modifier.fillMaxWidth().aspectRatio(1.18f).widthIn(max = 760.dp),
            onBegin, onMove, onEnd,
            recallTransform = if (assistance == TraceAssistance.FLY_SOLO) recallTransform else null,
        )
    }
}

@Composable
private fun CometGameHeader(glyph: CometGlyph, round: Int, store: PlayerStore, speaker: ParitySpeaker, onExit: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        MaxIconButton(Icons.Rounded.Close, "Exit handwriting", onExit)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Round ${round + 1} of 3", color = MaxColors.Cyan, fontWeight = FontWeight.Bold)
            Text(guidedRounds[round].title, style = MaterialTheme.typography.titleLarge)
        }
        Text("☄ ${store.activeProfile()?.cometPoints ?: 0}", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
        IconButton({ speaker.speak(glyph) }, enabled = store.voiceEnabled) {
            Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Hear ${glyph.exampleWord}")
        }
    }
}

@Composable
private fun CometPromptCard(glyph: CometGlyph, assistance: TraceAssistance) {
    GameCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(glyph.character, style = MaterialTheme.typography.headlineMedium, color = MaxColors.Cyan)
            Column {
                Text(glyph.promptTitle, fontWeight = FontWeight.Bold)
                Text(assistance.instruction, color = MaxColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun CometGameSidebar(
    glyph: CometGlyph,
    round: Int,
    feedback: String,
    store: PlayerStore,
    speaker: ParitySpeaker,
    onReset: () -> Unit,
    onPath: () -> Unit,
    onTools: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CometGameHeader(glyph, round, store, speaker, onExit)
        CometPromptCard(glyph, guidedRounds[round])
        Text(
            "✦  Green star  →  follow the arrow  →  gold ring",
            color = MaxColors.Gold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().background(MaxColors.SpaceRaised.copy(alpha = .84f), RoundedCornerShape(14.dp)).padding(12.dp),
        )
        Text(feedback, color = MaxColors.Cyan, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(6.dp))
        CometActions(onReset, onPath, onTools)
    }
}

@Composable
private fun CometActions(onReset: () -> Unit, onPath: () -> Unit, onTools: () -> Unit) {
    Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SecondaryAction("Restart", onReset, Modifier.weight(1f))
        SecondaryAction("Show path", onPath, Modifier.weight(1f))
        SecondaryAction("Tools", onTools, Modifier.weight(1f))
    }
}

@Composable
internal fun CometInGameToolsDialog(store: PlayerStore, onDismiss: () -> Unit) {
    var handName by remember { mutableStateOf(store.activeProfile()?.writingHand?.name ?: WritingHand.RIGHT.name) }
    var lines by remember { mutableStateOf(store.writingLinesEnabled) }
    var stylus by remember { mutableStateOf(store.stylusOnly) }
    var scale by remember { mutableIntStateOf(store.writingScalePercent.coerceIn(70, 105)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Writing Pad Tools") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Writing hand", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WritingHand.entries.forEach { hand ->
                        FilterChip(handName == hand.name, { handName = hand.name; store.setWritingHand(hand) }, { Text(hand.title) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Writing lines", Modifier.weight(1f)); Switch(lines, { lines = it; store.writingLinesEnabled = it })
                }
                Text("Letter size · $scale%", fontWeight = FontWeight.Bold)
                Slider(scale.toFloat(), { scale = it.roundToInt(); store.writingScalePercent = scale }, valueRange = 70f..105f, steps = 34)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Stylus only", Modifier.weight(1f)); Switch(stylus, { stylus = it; store.stylusOnly = it })
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

@Composable
private fun CometRoundOverlay(round: Int, onContinue: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .72f)).clickable(onClick = onContinue), contentAlignment = Alignment.Center) {
        GameCard(Modifier.padding(28.dp).widthIn(max = 480.dp)) {
            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("☄", style = MaterialTheme.typography.displaySmall)
                Text("Trail ${round + 1} complete", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text("Next: ${guidedRounds[round + 1].title.lowercase()}.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
                PrimaryAction("Next round", onContinue, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
            }
        }
    }
}

@Composable
private fun CometFinalOverlay(glyph: CometGlyph, reward: CometReward, stars: Int, nextCharacter: String?, onNext: () -> Unit, onExit: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .82f)), contentAlignment = Alignment.Center) {
        GameCard(Modifier.padding(20.dp).widthIn(max = 540.dp)) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("★".repeat(stars) + "☆".repeat(3 - stars), color = MaxColors.Gold, style = MaterialTheme.typography.headlineMedium)
                Text(if (glyph.character.firstOrNull()?.isDigit() == true) "Number complete!" else "Letter complete!", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text("You formed ${glyph.promptTitle.lowercase()} from the right place and in the right direction.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
                Text("${reward.score} / 100", style = MaterialTheme.typography.displaySmall, color = MaxColors.Cyan)
                Text(reward.encouragement, color = MaxColors.TextSecondary)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ScoreItem("Path", reward.breakdown.pathAccuracy, 40)
                    ScoreItem("Moves", reward.breakdown.formation, 25)
                    ScoreItem("Lines", reward.breakdown.linePlacement, 15)
                    ScoreItem("Smooth", reward.breakdown.smoothness, 10)
                    ScoreItem("Solo", reward.breakdown.independence, 10)
                }
                Text("+${reward.points} comet points", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                if (nextCharacter != null) PrimaryAction("Next: $nextCharacter", onNext, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
                else PrimaryAction("Back to missions", onExit, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
            }
        }
    }
}

@Composable private fun ScoreItem(label: String, value: Int, maximum: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value/$maximum", fontWeight = FontWeight.Bold, color = MaxColors.Cyan)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaxColors.TextSecondary)
    }
}

@Composable
private fun CometWordEntry(value: String, onValue: (String) -> Unit, onStart: () -> Unit, onBack: () -> Unit) {
    CometImageBackground {
        Column(Modifier.fillMaxSize()) {
            CometHeader("Choose a Word", onBack)
            Column(
                Modifier.fillMaxWidth().widthIn(max = 580.dp).align(Alignment.CenterHorizontally).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Image(painterResource(R.drawable.alien_nova), "Nova", Modifier.size(120.dp).align(Alignment.CenterHorizontally))
                Text("What shall we write?", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text("Use up to 10 letters. Capitals are kept exactly as you type them.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
                OutlinedTextField(
                    value,
                    { entered -> onValue(entered.filter(Char::isLetter).take(10)) },
                    Modifier.fillMaxWidth(),
                    label = { Text("Word") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                )
                PrimaryAction("Start word mission", onStart, Modifier.fillMaxWidth(), value.isNotBlank(), MaxColors.Purple)
            }
        }
    }
}

@Composable
internal fun CometWordMission(
    word: String,
    glyphs: List<CometGlyph>,
    store: PlayerStore,
    title: String = "Word Mission",
    mode: WritingMissionMode = WritingMissionMode.WORD,
    introduction: String = "Write the word",
    onComplete: () -> Unit,
    onExit: () -> Unit,
    onCancel: (() -> Unit)? = null,
) {
    val routes = remember(word) { word.mapNotNull { letter -> glyphs.firstOrNull { it.character == letter.toString() } } }
    if (routes.isEmpty()) { LaunchedEffect(Unit) { onExit() }; return }
    var characterIndex by rememberSaveable(word) { mutableIntStateOf(0) }
    var strokeIndex by rememberSaveable(word, characterIndex) { mutableIntStateOf(0) }
    var validatorGeneration by remember { mutableIntStateOf(0) }
    var active by remember(characterIndex) { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    val completed = remember(characterIndex) { mutableStateListOf<List<NormalizedPoint>>() }
    val qualities = remember(characterIndex) { mutableStateListOf<CometStrokeQuality>() }
    val corrections = remember(characterIndex) { mutableStateMapOf<CometCorrectionKind, Int>() }
    val completedLetters = remember(word) { mutableStateMapOf<Int, List<List<NormalizedPoint>>>() }
    val letterScores = remember(word) { mutableStateMapOf<Int, Int>() }
    var correction by remember(characterIndex) { mutableStateOf<CometCorrectionKind?>(null) }
    var feedback by remember(characterIndex) { mutableStateOf("Use the start star and remember the shape.") }
    var letterComplete by remember(characterIndex) { mutableStateOf(false) }
    var wordComplete by remember(word) { mutableStateOf(false) }
    var showTools by remember { mutableStateOf(false) }
    var showPath by remember(characterIndex) { mutableStateOf(false) }
    var locked by remember(characterIndex) { mutableStateOf(false) }
    var warnedDuringGesture by remember(characterIndex) { mutableStateOf(false) }
    var didSpeechFail by remember(word) { mutableStateOf(false) }
    val glyph = routes[characterIndex]
    val customRecording = remember(word) {
        store.customWords().firstOrNull { it.text.equals(word, ignoreCase = true) }?.recordingFile
    }
    val animationsEnabled = rememberCometAnimationsEnabled()
    val demonstration = remember(glyph.character) { CometDemonstrationTimeline(glyph.strokes) }
    val demonstrationClock = remember(glyph.character) { Animatable(0f) }
    val demonstrationFrame = when {
        !showPath -> null
        animationsEnabled -> demonstration.frame(demonstrationClock.value)
        else -> CometDemonstrationFrame(glyph.strokes.size, null, 1f)
    }
    val stroke = glyph.strokes[strokeIndex]
    val validator = remember(characterIndex, strokeIndex, validatorGeneration) { CometPathValidator(stroke) }
    val speaker = rememberParitySpeaker(store.voiceVolume) { didSpeechFail = true }
    val gameFeedback = rememberGameFeedback(store.soundEnabled, store.soundEffectsVolume)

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
            return
        }
        val isFinalLetter = characterIndex == routes.lastIndex
        val reward = CometRewardCalculator.reward(
            CometPerformanceMetrics(qualities.toList(), corrections.toMap(), TraceAssistance.FLY_SOLO, false),
            completedWord = isFinalLetter,
        )
        val traces = completed.toList()
        completedLetters[characterIndex] = traces
        letterScores[characterIndex] = reward.score
        store.recordWritingAttempt(
            WritingAttempt(
                profileId = store.activeProfileId.orEmpty(),
                character = glyph.character,
                assistance = TraceAssistance.FLY_SOLO,
                score = reward.score,
                pointsEarned = reward.points,
                breakdown = reward.breakdown,
                trace = traces.flatten().take(400),
                corrections = corrections.keys.map(CometCorrectionKind::key).toSet(),
                mode = mode,
            ),
        )
        active = emptyList()
        if (isFinalLetter) gameFeedback.complete() else gameFeedback.correct()
        feedback = if (isFinalLetter) "Word complete!" else "${glyph.character} complete!"
        letterComplete = true
        if (isFinalLetter) {
            wordComplete = true
            onComplete()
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
                feedback = if (result.progress > .55f) "Keep going to the end." else "Stay close to the start-star route."
            }
            CometStrokeValidation.Complete -> finishStroke((active + point).distinct())
            CometStrokeValidation.WrongStart -> reject(CometCorrectionKind.START)
            CometStrokeValidation.WrongDirection -> reject(CometCorrectionKind.DIRECTION)
            CometStrokeValidation.OffTrack -> reject(CometCorrectionKind.TRACK)
            CometStrokeValidation.BelowBaseline -> reject(CometCorrectionKind.BASELINE)
            CometStrokeValidation.Incomplete -> reject(CometCorrectionKind.FINISH)
        }
    }

    LaunchedEffect(characterIndex, letterComplete, wordComplete) {
        if (letterComplete && !wordComplete) {
            delay(1_200)
            characterIndex++
        }
    }
    LaunchedEffect(word) {
        delay(250)
        didSpeechFail = false
        if (store.voiceEnabled) speaker.speakText(word, customRecording)
    }
    LaunchedEffect(glyph.character, showPath, animationsEnabled) {
        if (!showPath) return@LaunchedEffect
        demonstrationClock.snapTo(0f)
        if (animationsEnabled) {
            demonstrationClock.animateTo(
                demonstration.totalDuration,
                animationSpec = tween((demonstration.totalDuration * 1_000).roundToInt(), easing = LinearEasing),
            )
            delay(550)
        } else delay(2_000)
        showPath = false
    }
    BackHandler(onBack = onCancel ?: onExit)
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    val leftHanded = store.activeProfile()?.writingHand == WritingHand.LEFT
    val promptCard: @Composable (Modifier) -> Unit = { cardModifier ->
        GameCard(cardModifier) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(introduction, color = MaxColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        routes.forEachIndexed { index, route ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    route.character,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = when {
                                        index < characterIndex -> MaxColors.Primary
                                        index == characterIndex -> MaxColors.Cyan
                                        else -> MaxColors.TextSecondary
                                    },
                                )
                                if (index == characterIndex) {
                                    Box(Modifier.widthIn(min = 28.dp).height(3.dp).background(MaxColors.Cyan, RoundedCornerShape(50)))
                                }
                                letterScores[index]?.let { score ->
                                    Text(score.toString(), color = MaxColors.Primary, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    if (didSpeechFail) {
                        Text("The word could not play. Tap Hear to try again.", color = MaxColors.Gold, style = MaterialTheme.typography.labelSmall)
                    }
                }
                IconButton(
                    onClick = { didSpeechFail = false; speaker.speakText(word, customRecording) },
                    enabled = store.voiceEnabled,
                ) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Hear $word") }
            }
        }
    }
    val traceArea: @Composable (Modifier) -> Unit = { areaModifier ->
        Box(areaModifier, contentAlignment = Alignment.Center) {
            CometWordTracePad(
                glyphs = routes,
                activeIndex = characterIndex,
                currentStrokeIndex = strokeIndex,
                completedLetters = completedLetters,
                letterScores = letterScores,
                completedTraces = completed,
                activeTrace = active,
                writingLines = store.writingLinesEnabled,
                scalePercent = store.writingScalePercent,
                stylusOnly = store.stylusOnly,
                correction = correction,
                hintVisible = showPath,
                demonstrationFrame = demonstrationFrame,
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                onBegin = { point -> warnedDuringGesture = false; locked = false; handle(validator.begin(point), point) },
                onMove = { point -> if (!locked) handle(validator.add(point), point) },
                onEnd = { point -> if (!locked) handle(validator.end(point), point, true) },
            )
        }
    }
    val feedbackAndActions: @Composable () -> Unit = {
        Text(feedback, color = if (correction == null) MaxColors.Cyan else MaxColors.Gold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(8.dp))
        SecondaryAction("Show Comet Example", {
            active = emptyList(); validatorGeneration++; showPath = true; didSpeechFail = false
            if (store.voiceEnabled) speaker.speakPath(animationsEnabled)
        }, Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryAction("Restart", { validatorGeneration++; active = emptyList(); correction = null }, Modifier.weight(1f))
            SecondaryAction(
                "Hear",
                { didSpeechFail = false; speaker.speakText(word, customRecording) },
                Modifier.weight(1f),
                enabled = store.voiceEnabled,
            )
            SecondaryAction("Tools", { active = emptyList(); validatorGeneration++; showTools = true }, Modifier.weight(1f))
        }
    }
    val sidebar: @Composable (Modifier) -> Unit = { sidebarModifier ->
        Column(sidebarModifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CometHeader(title, onCancel ?: onExit) {
                Text("☄ ${store.activeProfile()?.cometPoints ?: 0}", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
            }
            promptCard(Modifier.fillMaxWidth())
            feedbackAndActions()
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
                    CometHeader(title, onCancel ?: onExit) {
                        Text("☄ ${store.activeProfile()?.cometPoints ?: 0}", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                    }
                    promptCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp))
                    traceArea(Modifier.weight(1f).padding(horizontal = 12.dp))
                    Box(Modifier.padding(horizontal = 12.dp)) { Column { feedbackAndActions() } }
                }
            }
            if (wordComplete) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .8f)), contentAlignment = Alignment.Center) {
                GameCard(Modifier.padding(24.dp).widthIn(max = 500.dp)) {
                    Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(if (mode == WritingMissionMode.ALIEN_MAIL) "Message sent!" else "Word complete!", style = MaterialTheme.typography.headlineMedium)
                        Text(word, style = MaterialTheme.typography.displaySmall, color = MaxColors.Cyan)
                        Text("+${CometRewardCalculator.COMPLETED_WORD_POINTS} word bonus", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                        PrimaryAction("Continue", onExit, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
                    }
                }
            }
        }
    }
    if (showTools) CometInGameToolsDialog(store) { showTools = false }
}

private val cometCoreWords = listOf(
    "a", "I", "am", "an", "as", "at", "be", "by", "go", "he", "in", "is", "it", "me", "my", "no", "of", "on", "or", "so", "to", "up", "us", "we",
    "cat", "dog", "sun", "fish", "moon", "book", "star", "home", "mum", "dad", "and", "can", "get", "big", "red", "run", "look", "see", "the", "this", "that", "with", "from", "play", "school", "friend", "rocket", "comet", "space", "planet",
)

@Composable
internal fun CometWordSessionScreen(
    alienMail: Boolean,
    glyphs: List<CometGlyph>,
    store: PlayerStore,
    sessionLength: Int = 3,
    onPuzzleComplete: () -> Unit,
    onExit: () -> Unit,
) {
    val custom = remember { store.customWords().map(CustomWord::text) }
    val candidates = remember(custom) {
        (custom + cometCoreWords).distinct().filter { word ->
            word.length >= 3 && word.all { letter -> glyphs.any { it.character == letter.toString() } }
        }
    }
    val words = remember(candidates, alienMail) {
        val preferred = if (alienMail) listOf("comet", "space", "planet") else listOf("cat", "dog", "sun")
        (preferred + candidates).distinct().filter(candidates::contains).take(sessionLength.coerceIn(1, 8))
    }
    val sessionStarted = remember { System.currentTimeMillis() }
    var wordIndex by rememberSaveable(alienMail) { mutableIntStateOf(0) }
    var complete by rememberSaveable(alienMail) { mutableStateOf(false) }
    val mode = if (alienMail) WritingMissionMode.ALIEN_MAIL else WritingMissionMode.WORD

    if (complete) {
        val attempts = store.writingAttempts().filter { it.timestamp >= sessionStarted && it.mode == mode }
        val average = attempts.map(WritingAttempt::score).average().takeUnless(Double::isNaN)?.roundToInt() ?: 0
        Box(Modifier.fillMaxSize().background(MaxColors.SpaceDark), contentAlignment = Alignment.Center) {
            GameCard(Modifier.padding(24.dp).widthIn(max = 520.dp)) {
                Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Image(painterResource(R.drawable.alien_nova), "Nova", Modifier.size(104.dp))
                    Text(if (alienMail) "Alien Mail complete!" else "Word Mission complete!", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        CometSummaryValue("Average", average.toString())
                        CometSummaryValue("Points", "+${attempts.sumOf(WritingAttempt::pointsEarned)}")
                        CometSummaryValue("Mastered", attempts.filter { it.score >= 90 }.map(WritingAttempt::character).distinct().size.toString())
                    }
                    PrimaryAction("Back to missions", onExit, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
                    SecondaryAction("Practise another set", { wordIndex = 0; complete = false }, Modifier.fillMaxWidth())
                }
            }
        }
        return
    }
    if (words.isEmpty()) { LaunchedEffect(Unit) { onExit() }; return }
    CometWordMission(
        word = words[wordIndex],
        glyphs = glyphs,
        store = store,
        title = if (alienMail) "Alien Mail" else "Word Mission",
        mode = mode,
        introduction = if (alienMail) "Write your message" else "Write the word",
        onComplete = onPuzzleComplete,
        onExit = {
            if (wordIndex == words.lastIndex) complete = true else wordIndex++
        },
    )
}

@Composable
private fun CometSummaryValue(title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = MaxColors.Cyan)
        Text(title, color = MaxColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
    }
}

private val flightRoutes = listOf(
    CometGlyph("↕", "Rocket launch", "Start at the top and fly straight down.", listOf(CometStroke(listOf(NormalizedPoint(.50f, .12f), NormalizedPoint(.50f, .82f)), false))),
    CometGlyph("—", "Space horizon", "Start on the left and travel straight across.", listOf(CometStroke(listOf(NormalizedPoint(.16f, .50f), NormalizedPoint(.84f, .50f)), false))),
    CometGlyph("M", "Moon mountains", "Follow the sharp slants without lifting.", listOf(CometStroke(listOf(NormalizedPoint(.16f, .78f), NormalizedPoint(.34f, .26f), NormalizedPoint(.52f, .78f), NormalizedPoint(.70f, .26f), NormalizedPoint(.84f, .78f)), false))),
    CometGlyph("○", "Planet orbit", "Start at the top and travel anti-clockwise around.", listOf(CometStroke((0..48).map { step ->
        val angle = -PI / 2.0 - step.toDouble() / 48.0 * 2.0 * PI
        NormalizedPoint((.50 + .27 * cos(angle)).toFloat(), (.49 + .27 * sin(angle)).toFloat())
    }, false))),
    CometGlyph("≈", "Solar waves", "Keep the waves smooth and even.", listOf(CometStroke(listOf(
        NormalizedPoint(.13f, .50f), NormalizedPoint(.24f, .32f), NormalizedPoint(.35f, .50f), NormalizedPoint(.46f, .68f),
        NormalizedPoint(.57f, .50f), NormalizedPoint(.68f, .32f), NormalizedPoint(.79f, .50f), NormalizedPoint(.87f, .64f),
    ), false))),
    CometGlyph("∞", "Infinity loop", "Cross the middle and make two smooth loops.", listOf(CometStroke((0..48).map { step ->
        val angle = step.toDouble() / 48.0 * 2.0 * PI
        NormalizedPoint((.50 + .31 * sin(angle)).toFloat(), (.50 + .18 * sin(2.0 * angle)).toFloat())
    }, false))),
)

@Composable
internal fun CometFlightSchool(store: PlayerStore, onComplete: () -> Unit, onBack: () -> Unit) {
    CometSequencePractice(
        title = "Flight School",
        routes = flightRoutes,
        assistance = TraceAssistance.FOLLOW_GLOW,
        mode = WritingMissionMode.FLIGHT_SCHOOL,
        store = store,
        progressLabel = { index -> "Route ${index + 1} of ${flightRoutes.size} · pre-writing control" },
        completionTitle = "Flight School complete",
        onComplete = onComplete,
        onExit = onBack,
    )
}

@Composable
private fun CometSequencePractice(
    title: String,
    routes: List<CometGlyph>,
    assistance: TraceAssistance,
    mode: WritingMissionMode = WritingMissionMode.GUIDED,
    store: PlayerStore,
    progressLabel: (Int) -> String,
    completionTitle: String,
    bonusPoints: Int = 0,
    onComplete: () -> Unit,
    onExit: () -> Unit,
) {
    if (routes.isEmpty()) { LaunchedEffect(Unit) { onExit() }; return }
    var routeIndex by rememberSaveable(routes.hashCode()) { mutableIntStateOf(0) }
    var strokeIndex by rememberSaveable(routeIndex) { mutableIntStateOf(0) }
    var validatorGeneration by remember { mutableIntStateOf(0) }
    var active by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    val completed = remember(routeIndex) { mutableStateListOf<List<NormalizedPoint>>() }
    val qualities = remember(routeIndex) { mutableStateListOf<CometStrokeQuality>() }
    val corrections = remember(routeIndex) { mutableStateMapOf<CometCorrectionKind, Int>() }
    val sessionRewards = remember { mutableStateListOf<CometReward>() }
    var correction by remember { mutableStateOf<CometCorrectionKind?>(null) }
    var feedback by remember(routeIndex) { mutableStateOf("Begin on the green launch star.") }
    var routeComplete by remember { mutableStateOf(false) }
    var allComplete by remember { mutableStateOf(false) }
    var locked by remember { mutableStateOf(false) }
    var warnedDuringGesture by remember { mutableStateOf(false) }
    val route = routes[routeIndex]
    val guide = route.strokes[strokeIndex]
    val validator = remember(routeIndex, strokeIndex, validatorGeneration) { CometPathValidator(guide) }

    fun reject(kind: CometCorrectionKind) {
        if (warnedDuringGesture) return
        warnedDuringGesture = true
        correction = kind
        corrections[kind] = (corrections[kind] ?: 0) + 1
        feedback = when (kind) {
            CometCorrectionKind.START -> "Begin on the green launch star."
            CometCorrectionKind.DIRECTION -> "Turn around and follow the arrow."
            CometCorrectionKind.TRACK -> "Come back to the glowing route."
            CometCorrectionKind.BASELINE -> "Keep your flight above the line."
            CometCorrectionKind.FINISH -> "Fly all the way to the finish star."
        }
        active = emptyList(); locked = false; validatorGeneration++
    }

    fun finish() {
        if (locked || active.isEmpty()) return
        locked = true
        completed += active
        qualities += cometStrokeQuality(active, guide)
        if (strokeIndex < route.strokes.lastIndex) {
            strokeIndex++; active = emptyList(); locked = false; validatorGeneration++
        } else {
            active = emptyList(); feedback = "Route complete!"; routeComplete = true
        }
    }

    fun handle(result: CometStrokeValidation, point: NormalizedPoint) {
        when (result) {
            CometStrokeValidation.Ready -> { active = listOf(point); correction = null; feedback = "Great start — follow the flight path." }
            is CometStrokeValidation.Advanced -> if (!locked) {
                active = appendCometPoint(active, point)
                feedback = if (result.progress > .65f) "Keep going to the finish star." else "Stay on the glowing route."
            }
            CometStrokeValidation.Complete -> { if (!locked) active = (active + point).distinct(); finish() }
            CometStrokeValidation.WrongStart -> reject(CometCorrectionKind.START)
            CometStrokeValidation.WrongDirection -> reject(CometCorrectionKind.DIRECTION)
            CometStrokeValidation.OffTrack -> reject(CometCorrectionKind.TRACK)
            CometStrokeValidation.BelowBaseline -> reject(CometCorrectionKind.BASELINE)
            CometStrokeValidation.Incomplete -> reject(CometCorrectionKind.FINISH)
        }
    }

    fun advance() {
        val reward = if (mode == WritingMissionMode.FLIGHT_SCHOOL) {
            CometRewardCalculator.rewardForMistakes(corrections.values.sum())
        } else {
            CometRewardCalculator.reward(
                CometPerformanceMetrics(qualities, corrections, assistance, false), completedWord = bonusPoints > 0,
            )
        }
        store.recordWritingAttempt(WritingAttempt(
            profileId = store.activeProfileId.orEmpty(), character = route.character, assistance = assistance,
            score = reward.score, pointsEarned = reward.points, breakdown = reward.breakdown,
            trace = completed.flatten().take(400), corrections = corrections.keys.map(CometCorrectionKind::key).toSet(), mode = mode,
        ))
        sessionRewards += reward
        if (routeIndex < routes.lastIndex) {
            routeIndex++; strokeIndex = 0; active = emptyList(); completed.clear(); routeComplete = false; locked = false; validatorGeneration++
        } else {
            if (bonusPoints > 0) store.addCometPoints(bonusPoints)
            onComplete(); allComplete = true; routeComplete = false
        }
    }

    BackHandler(onBack = onExit)
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    val leftHanded = store.activeProfile()?.writingHand == WritingHand.LEFT
    val headerAndPrompt: @Composable () -> Unit = {
        CometHeader(title, onExit) {
            Text("☄ ${store.activeProfile()?.cometPoints ?: 0}", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
        }
        Text(progressLabel(routeIndex), color = MaxColors.Cyan, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp))
        GameCard(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(route.character, style = MaterialTheme.typography.headlineMedium, color = MaxColors.Cyan, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 58.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(route.exampleWord, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(route.family, color = MaxColors.TextSecondary)
                }
            }
        }
    }
    val traceArea: @Composable (Modifier) -> Unit = { areaModifier ->
        Box(areaModifier.padding(12.dp), contentAlignment = Alignment.Center) {
            CometTracePad(
                route, assistance, strokeIndex, completed, active,
                store.writingLinesEnabled, store.writingScalePercent, store.stylusOnly, correction, false, null,
                Modifier.fillMaxWidth().aspectRatio(1.18f).widthIn(max = 760.dp),
                { point -> warnedDuringGesture = false; locked = false; handle(validator.begin(point), point) },
                { point -> if (!locked) handle(validator.add(point), point) },
                { point -> if (!locked) handle(validator.end(point), point) },
            )
        }
    }
    val feedbackAndActions: @Composable () -> Unit = {
        Text(feedback, color = if (correction == null) MaxColors.Cyan else MaxColors.Error, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(10.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryAction("Start again", {
                strokeIndex = 0; active = emptyList(); completed.clear(); correction = null
                feedback = "Begin on the green launch star."; locked = false; validatorGeneration++
            }, Modifier.weight(1f))
            Spacer(Modifier.weight(1f))
        }
    }
    SpaceBackground {
        Box(Modifier.fillMaxSize()) {
            if (landscape) {
                Row(Modifier.fillMaxSize().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val sidebar: @Composable (Modifier) -> Unit = { sidebarModifier ->
                        Column(sidebarModifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            headerAndPrompt()
                            feedbackAndActions()
                        }
                    }
                    if (leftHanded) {
                        traceArea(Modifier.weight(1f).fillMaxHeight())
                        sidebar(Modifier.weight(.48f).fillMaxHeight())
                    } else {
                        sidebar(Modifier.weight(.48f).fillMaxHeight())
                        traceArea(Modifier.weight(1f).fillMaxHeight())
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    headerAndPrompt()
                    traceArea(Modifier.weight(1f))
                    feedbackAndActions()
                }
            }
            if (routeComplete) CometFlightRouteOverlay(
                route = route,
                reward = CometRewardCalculator.rewardForMistakes(corrections.values.sum()),
                final = routeIndex == routes.lastIndex,
                onContinue = ::advance,
            )
            if (allComplete) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .8f)), contentAlignment = Alignment.Center) {
                GameCard(Modifier.padding(24.dp).widthIn(max = 500.dp)) {
                    Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(completionTitle, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                        Text("Average ${sessionRewards.map(CometReward::score).average().roundToInt()} out of 100 · +${sessionRewards.sumOf(CometReward::points)} points", color = MaxColors.Gold, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        PrimaryAction("Back to missions", onExit, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun CometFlightRouteOverlay(
    route: CometGlyph,
    reward: CometReward,
    final: Boolean,
    onContinue: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .72f)), contentAlignment = Alignment.Center) {
        GameCard(Modifier.padding(24.dp).widthIn(max = 430.dp)) {
            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("✈", style = MaterialTheme.typography.displaySmall, color = MaxColors.Cyan)
                Text("Route complete!", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text("${reward.score} out of 100 · +${reward.points} points", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                PrimaryAction(if (final) "Finish school" else "Next route", onContinue, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
            }
        }
    }
}

@Composable
private fun rememberCometAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
}

@Composable
private fun CometParityConstellation(glyphs: List<CometGlyph>, store: PlayerStore, onSelect: (CometGlyph) -> Unit, onBack: () -> Unit) {
    var selectedCharacter by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = selectedCharacter?.let { character -> glyphs.firstOrNull { it.character == character } }
    val lit = glyphs.count { store.masteryForCharacter(it.character).ordinal >= MasteryLevel.SECURE.ordinal }
    CometImageBackground {
        Column(Modifier.fillMaxSize().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CometHeader("My Constellation", onBack)
            Text("Every secure formation lights a brighter star", color = MaxColors.TextSecondary, modifier = Modifier.align(Alignment.CenterHorizontally))
            GameCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        Text("$lit of ${glyphs.size} stars lit", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${lit * 100 / glyphs.size}%", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(
                        progress = { lit.toFloat() / glyphs.size },
                        modifier = Modifier.fillMaxWidth().height(12.dp),
                        color = MaxColors.Cyan,
                        trackColor = MaxColors.SpaceRaised,
                    )
                    Text("Tap any star to see its score or launch another practice flight.", color = MaxColors.TextSecondary)
                }
            }
            LazyVerticalGrid(
                GridCells.Adaptive(68.dp), contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(9.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(glyphs, key = CometGlyph::character) { glyph ->
                    CometStarButton(glyph, store.masteryForCharacter(glyph.character)) { selectedCharacter = glyph.character }
                }
            }
            selected?.let { glyph ->
                val mastery = store.masteryForCharacter(glyph.character)
                GameCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(glyph.character, style = MaterialTheme.typography.displaySmall, color = masteryColour(mastery), modifier = Modifier.widthIn(min = 70.dp), textAlign = TextAlign.Center)
                        Column(Modifier.weight(1f)) {
                            Text(glyph.promptTitle, fontWeight = FontWeight.Bold)
                            Text("${mastery.title} · best ${store.bestWritingScore(glyph.character)?.let { "$it/100" } ?: "not scored"}", color = MaxColors.TextSecondary)
                            Text(glyph.formationCue, color = MaxColors.Cyan, style = MaterialTheme.typography.labelMedium)
                        }
                        Button(onClick = { onSelect(glyph) }, modifier = Modifier.size(52.dp), contentPadding = PaddingValues(0.dp), colors = ButtonDefaults.buttonColors(containerColor = MaxColors.Primary)) {
                            Text("✈", color = MaxColors.SpaceDark)
                        }
                    }
                }
            }
            GameCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding()) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CometMilestone("First Light", 1, lit, Modifier.weight(1f))
                    CometMilestone("Star Cluster", 15, lit, Modifier.weight(1f))
                    CometMilestone("Galaxy", glyphs.size, lit, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CometStarButton(glyph: CometGlyph, mastery: MasteryLevel, onClick: () -> Unit) {
    val colour = masteryColour(mastery)
    Button(
        onClick = onClick,
        modifier = Modifier.size(58.dp).semantics { contentDescription = "${glyph.promptTitle}, ${mastery.title}" },
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(containerColor = colour.copy(alpha = if (mastery == MasteryLevel.NEW) .20f else .72f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(if (mastery.ordinal >= MasteryLevel.SECURE.ordinal) "★" else if (mastery == MasteryLevel.PRACTISING) "◐" else "☆", color = colour, style = MaterialTheme.typography.headlineMedium)
            Text(glyph.character, color = if (mastery.ordinal >= MasteryLevel.SECURE.ordinal) MaxColors.SpaceDark else Color.White, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun CometMilestone(title: String, threshold: Int, lit: Int, modifier: Modifier) {
    val unlocked = lit >= threshold
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(if (unlocked) "✦" else "🔒", style = MaterialTheme.typography.titleLarge, color = if (unlocked) MaxColors.Gold else MaxColors.TextSecondary)
        Text(title, textAlign = TextAlign.Center, color = if (unlocked) Color.White else MaxColors.TextSecondary, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun CometParitySettings(store: PlayerStore, onBack: () -> Unit) {
    var scale by rememberSaveable { mutableIntStateOf(store.writingScalePercent.coerceIn(70, 105)) }
    var handName by rememberSaveable { mutableStateOf(store.activeProfile()?.writingHand?.name ?: WritingHand.RIGHT.name) }
    var lines by rememberSaveable { mutableStateOf(store.writingLinesEnabled) }
    var stylus by rememberSaveable { mutableStateOf(store.stylusOnly) }
    CometImageBackground {
        Column(Modifier.fillMaxSize()) {
            CometHeader("Writing Pad Tools", onBack)
            Column(Modifier.fillMaxWidth().widthIn(max = 620.dp).align(Alignment.CenterHorizontally).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GameCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Writing hand", style = MaterialTheme.typography.titleLarge)
                        Text("In landscape, the pad moves away from your writing hand.", color = MaxColors.TextSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            WritingHand.entries.forEach { hand -> FilterChip(handName == hand.name, { handName = hand.name; store.setWritingHand(hand) }, { Text(hand.title) }) }
                        }
                    }
                }
                SettingSwitchCard("Writing lines", "Top, x-height, baseline and descender", lines) { lines = it; store.writingLinesEnabled = it }
                GameCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Letter size · $scale%", style = MaterialTheme.typography.titleLarge)
                        Slider(scale.toFloat(), { scale = it.roundToInt(); store.writingScalePercent = scale }, valueRange = 70f..105f, steps = 34)
                    }
                }
                SettingSwitchCard("Stylus only", "Ignore finger drawing and accept a pen only", stylus) { stylus = it; store.stylusOnly = it }
            }
        }
    }
}

@Composable
private fun SettingSwitchCard(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    GameCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleLarge); Text(detail, color = MaxColors.TextSecondary) }
            Switch(checked, onChange)
        }
    }
}

private fun recommendedGlyphParity(glyphs: List<CometGlyph>, store: PlayerStore): CometGlyph =
    glyphs.minWithOrNull(compareBy<CometGlyph> { store.masteryForCharacter(it.character).ordinal }.thenBy { teachingOrder.indexOf(it.character).let { value -> if (value < 0) Int.MAX_VALUE else value } })
        ?: glyphs.first()

private fun adaptiveRecallTargets(
    glyphs: List<CometGlyph>,
    store: PlayerStore,
    characters: List<String>,
    count: Int,
): List<CometGlyph> = characters.mapNotNull { character -> glyphs.firstOrNull { it.character == character } }
    .sortedWith(
        compareBy<CometGlyph> { store.masteryForCharacter(it.character).ordinal }
            .thenBy { store.bestWritingScore(it.character) ?: -1 }
            .thenBy { characters.indexOf(it.character) },
    )
    .take(count.coerceAtLeast(1))

private fun masteryColour(mastery: MasteryLevel): Color = when (mastery) {
    MasteryLevel.NEW -> MaxColors.SpaceRaised
    MasteryLevel.PRACTISING -> MaxColors.Purple
    MasteryLevel.SECURE -> MaxColors.Cyan
    MasteryLevel.MASTERED -> MaxColors.Primary
}

private fun familyTitle(family: String): String = when (family) {
    "magicC" -> "Magic C Comets"
    "downstrokes" -> "Downstroke Rockets"
    "scoops" -> "Scoop & Slant Stars"
    "bumps" -> "Bump Robots"
    "specials" -> "Special Shapes"
    "numbers" -> "Number Nebula"
    "capitals" -> "A–Z Constellation"
    else -> "Choose practice"
}

private fun familyHint(family: String): String = when (family) {
    "magicC" -> "Back and around"
    "downstrokes" -> "Start high and go down"
    "scoops" -> "Scoop or slant"
    "bumps" -> "Down, back up, and over"
    "specials" -> "Watch each movement"
    "numbers" -> "Write 0 to 9"
    "capitals" -> "Tall, clear letters A to Z"
    else -> "Pick one symbol and start straight away"
}

private class ParitySpeaker(private val speech: CometSpeechService) {
    fun speak(glyph: CometGlyph) {
        speech.speakLesson(glyph)
    }

    fun speakText(text: String, recordingFile: String? = null) {
        speech.speakWord(text, recordingFile = recordingFile)
    }

    fun speakPath(animated: Boolean) {
        speech.speakPath(animated)
    }
}

@Composable
private fun rememberParitySpeaker(volume: Float = 0.9f, onPlaybackFailure: () -> Unit = {}): ParitySpeaker {
    val context = LocalContext.current
    val currentFailureHandler by rememberUpdatedState(onPlaybackFailure)
    val speech = remember(context, volume) { CometSpeechService(context, volume) { currentFailureHandler() } }
    DisposableEffect(speech) { onDispose { speech.close() } }
    return remember(speech) { ParitySpeaker(speech) }
}
