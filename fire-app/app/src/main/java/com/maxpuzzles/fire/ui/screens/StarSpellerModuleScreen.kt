package com.maxpuzzles.fire.ui.screens

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Help
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.R
import com.maxpuzzles.fire.audio.CometSpeechService
import com.maxpuzzles.fire.data.ActiveSpellingSession
import com.maxpuzzles.fire.data.CustomWord
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.data.SpellingAttempt
import com.maxpuzzles.fire.data.StarCatalog
import com.maxpuzzles.fire.data.StarPracticeGroup
import com.maxpuzzles.fire.data.StarSpellerPolicy
import com.maxpuzzles.fire.data.StarWordLibrary
import com.maxpuzzles.fire.game.CometGlyphCatalog
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.ScreenHeader
import com.maxpuzzles.fire.ui.SecondaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.rememberGameFeedback
import com.maxpuzzles.fire.ui.theme.MaxColors
import kotlinx.coroutines.delay

private enum class StarPage { MENU, GAME, HANDWRITE, SUMMARY }

@Composable
fun StarSpellerModuleScreen(
    store: PlayerStore,
    voiceEnabled: Boolean,
    voiceVolume: Float,
    soundEffectsEnabled: Boolean,
    soundEffectsVolume: Float,
    onVoiceChanged: (Boolean) -> Unit,
    onPuzzleComplete: () -> Unit,
    onManageWords: () -> Unit,
    onProgress: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val library = remember { StarCatalog.load(context) }
    val glyphs = remember { CometGlyphCatalog.load(context) }
    val customWords = store.customWords()
    val initialGroup = if (customWords.isEmpty()) StarPracticeGroup.STARTER else StarPracticeGroup.CUSTOM
    var pageName by rememberSaveable { mutableStateOf(StarPage.MENU.name) }
    var groupName by rememberSaveable { mutableStateOf(initialGroup.name) }
    var sessionLength by rememberSaveable { mutableIntStateOf(5) }
    var wordsCsv by rememberSaveable { mutableStateOf("") }
    var wordIndex by rememberSaveable { mutableIntStateOf(0) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var answer by rememberSaveable { mutableStateOf("") }
    var hintUses by rememberSaveable { mutableIntStateOf(0) }
    var checkAttempts by rememberSaveable { mutableIntStateOf(0) }
    var errorCount by rememberSaveable { mutableIntStateOf(0) }
    var readyToWrite by rememberSaveable { mutableStateOf(false) }
    var recordedCurrentWord by rememberSaveable { mutableStateOf(false) }
    var incorrectIndicesCsv by rememberSaveable { mutableStateOf("") }
    var showReplaceDialog by rememberSaveable { mutableStateOf(false) }
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    var showHowTo by rememberSaveable { mutableStateOf(!store.hasStartedStarSpeller()) }

    val page = StarPage.entries.firstOrNull { it.name == pageName } ?: StarPage.MENU
    val group = StarPracticeGroup.entries.firstOrNull { it.name == groupName } ?: initialGroup
    val words = wordsCsv.split('|').filter(String::isNotBlank)
    val currentWord = words.getOrNull(wordIndex).orEmpty()
    val incorrectIndices = incorrectIndicesCsv.split(',').mapNotNull(String::toIntOrNull).toSet()

    fun persistSession(isReady: Boolean = readyToWrite) {
        if (words.isNotEmpty()) {
            store.saveSpellingSession(
                ActiveSpellingSession(group.name, words, wordIndex.coerceIn(words.indices), score, isReady),
            )
        }
    }

    fun resetWordState() {
        answer = ""
        hintUses = 0
        checkAttempts = 0
        errorCount = 0
        readyToWrite = false
        recordedCurrentWord = false
    }

    fun beginSession() {
        val pool = library.words(group, store.customWords().map(CustomWord::text)).filter { word ->
            word.isNotEmpty() && word.all { character ->
                glyphs.any { it.character.equals(character.toString(), ignoreCase = false) } ||
                    glyphs.any { it.character.equals(character.toString(), ignoreCase = true) }
            }
        }
        val selected = store.adaptiveWords(pool, sessionLength)
        if (selected.isEmpty()) return
        wordsCsv = selected.joinToString("|")
        wordIndex = 0
        score = 0
        incorrectIndicesCsv = ""
        resetWordState()
        store.saveSpellingSession(ActiveSpellingSession(group.name, selected, 0, 0, false))
        store.markStarSpellerStarted()
        showHowTo = false
        pageName = StarPage.GAME.name
    }

    fun requestStart() {
        if (!voiceEnabled) return
        if (store.activeSpellingSession() != null) showReplaceDialog = true else beginSession()
    }

    fun resumeSession(session: ActiveSpellingSession) {
        wordsCsv = session.words.joinToString("|")
        wordIndex = session.currentIndex.coerceIn(session.words.indices)
        score = session.score.coerceAtLeast(0)
        groupName = StarPracticeGroup.entries.firstOrNull { it.name == session.group }?.name ?: StarPracticeGroup.STARTER.name
        resetWordState()
        readyToWrite = session.readyForHandwriting
        recordedCurrentWord = session.readyForHandwriting
        store.markStarSpellerStarted()
        showHowTo = false
        pageName = StarPage.GAME.name
    }

    fun recordAbandonedAttemptIfNeeded() {
        if (recordedCurrentWord || (checkAttempts == 0 && hintUses == 0) || currentWord.isEmpty()) return
        store.recordSpellingAttempt(
            SpellingAttempt(
                profileId = store.activeProfileId.orEmpty(),
                word = currentWord.trim().lowercase(),
                checkAttempts = checkAttempts.coerceAtLeast(1),
                errorCount = errorCount,
                hintUses = hintUses,
                wasSuccessful = false,
                points = 0,
            ),
        )
        recordedCurrentWord = true
    }

    fun advanceAfterHandwriting() {
        if (wordIndex >= words.lastIndex) {
            store.saveSpellingSession(null)
            onPuzzleComplete()
            pageName = StarPage.SUMMARY.name
        } else {
            wordIndex++
            resetWordState()
            persistSession(false)
            pageName = StarPage.GAME.name
        }
    }

    when (page) {
        StarPage.MENU -> StarMenu(
            store = store,
            library = library,
            selectedGroup = group,
            sessionLength = sessionLength,
            soundEnabled = voiceEnabled,
            showHowTo = showHowTo,
            onGroup = { groupName = it.name },
            onLength = { sessionLength = it },
            onToggleHowTo = { showHowTo = !showHowTo },
            onEnableVoice = { onVoiceChanged(true) },
            onStart = ::requestStart,
            onResume = store.activeSpellingSession()?.let { session -> { resumeSession(session) } },
            onManageWords = onManageWords,
            onProgress = onProgress,
            onBack = onBack,
        )

        StarPage.GAME -> StarWordGame(
            library = library,
            store = store,
            word = currentWord,
            wordNumber = wordIndex + 1,
            wordCount = words.size,
            score = score,
            answer = answer,
            hintUses = hintUses,
            readyToWrite = readyToWrite,
            voiceVolume = voiceVolume,
            soundEffectsEnabled = soundEffectsEnabled,
            soundEffectsVolume = soundEffectsVolume,
            onAnswer = { answer = it },
            onHintOpened = { hintUses++; persistSession() },
            onCorrect = {
                checkAttempts++
                val earned = StarSpellerPolicy.points(hintUses)
                score += earned
                readyToWrite = true
                store.recordSpellingAttempt(
                    SpellingAttempt(
                        profileId = store.activeProfileId.orEmpty(),
                        word = currentWord.trim().lowercase(),
                        checkAttempts = checkAttempts,
                        errorCount = errorCount,
                        hintUses = hintUses,
                        wasSuccessful = true,
                        points = earned,
                    ),
                )
                recordedCurrentWord = true
                persistSession(true)
            },
            onWrong = {
                checkAttempts++
                errorCount++
                incorrectIndicesCsv = (incorrectIndices + wordIndex).sorted().joinToString(",")
            },
            onHandwrite = { pageName = StarPage.HANDWRITE.name },
            onSpellAloud = ::advanceAfterHandwriting,
            onBack = { showExitDialog = true },
        )

        StarPage.HANDWRITE -> CometWordMission(
            word = library.displayForm(currentWord),
            glyphs = glyphs,
            store = store,
            title = "Star Speller",
            introduction = "Write the word",
            onComplete = {},
            onExit = ::advanceAfterHandwriting,
            onCancel = { pageName = StarPage.GAME.name },
        )

        StarPage.SUMMARY -> StarSummary(
            wordCount = words.size,
            firstTryCount = (words.size - incorrectIndices.size).coerceAtLeast(0),
            score = score,
            onAgain = {
                wordIndex = 0
                score = 0
                incorrectIndicesCsv = ""
                resetWordState()
                store.saveSpellingSession(ActiveSpellingSession(group.name, words, 0, 0, false))
                pageName = StarPage.GAME.name
            },
            onBack = { pageName = StarPage.MENU.name },
        )
    }

    if (showReplaceDialog) {
        AlertDialog(
            onDismissRequest = { showReplaceDialog = false },
            title = { Text("Start a new spelling mission?") },
            text = { Text("The saved place in the unfinished mission will be replaced.") },
            confirmButton = {
                TextButton(onClick = { showReplaceDialog = false; store.saveSpellingSession(null); beginSession() }) {
                    Text("Start new mission")
                }
            },
            dismissButton = { TextButton(onClick = { showReplaceDialog = false }) { Text("Keep current mission") } },
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Leave spelling mission?") },
            text = { Text("Your place is saved, so you can continue this word when you return.") },
            confirmButton = {
                TextButton(onClick = {
                    recordAbandonedAttemptIfNeeded()
                    persistSession()
                    showExitDialog = false
                    pageName = StarPage.MENU.name
                }) { Text("Leave mission") }
            },
            dismissButton = { TextButton(onClick = { showExitDialog = false }) { Text("Keep playing") } },
        )
    }
}

@Composable
private fun StarMenu(
    store: PlayerStore,
    library: StarWordLibrary,
    selectedGroup: StarPracticeGroup,
    sessionLength: Int,
    soundEnabled: Boolean,
    showHowTo: Boolean,
    onGroup: (StarPracticeGroup) -> Unit,
    onLength: (Int) -> Unit,
    onToggleHowTo: () -> Unit,
    onEnableVoice: () -> Unit,
    onStart: () -> Unit,
    onResume: (() -> Unit)?,
    onManageWords: () -> Unit,
    onProgress: () -> Unit,
    onBack: () -> Unit,
) {
    val custom = store.customWords().map(CustomWord::text)
    val groups = StarPracticeGroup.entries.filter { it != StarPracticeGroup.CUSTOM || custom.isNotEmpty() }
    val practiceWords = library.words(selectedGroup, custom)
    val configuration = LocalConfiguration.current
    val landscape = configuration.screenWidthDp > configuration.screenHeightDp
    val groupColumnCount = if (landscape) 4 else 2
    BackHandler(onBack = onBack)
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxWidth().widthIn(max = 860.dp).align(Alignment.CenterHorizontally).weight(1f)
                    .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                StarMenuHeader(practiceWords.size, onBack)

                if (onResume != null) {
                    val session = store.activeSpellingSession()
                    GameCard(Modifier.fillMaxWidth().border(1.dp, MaxColors.Gold.copy(alpha = .42f), RoundedCornerShape(20.dp))) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Bookmark, null, tint = MaxColors.Gold, modifier = Modifier.size(30.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                Text("Mission saved", style = MaterialTheme.typography.titleLarge)
                                Text("Resume word ${(session?.currentIndex ?: 0) + 1} of ${session?.words?.size ?: 0}.", color = MaxColors.TextSecondary)
                            }
                            Button(onClick = if (soundEnabled) onResume else onEnableVoice, colors = ButtonDefaults.buttonColors(containerColor = MaxColors.Gold)) {
                                Text(if (soundEnabled) "Resume" else "Turn on voice", color = MaxColors.SpaceDark, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                GameCard(Modifier.fillMaxWidth().border(1.dp, MaxColors.Primary.copy(alpha = .38f), RoundedCornerShape(24.dp))) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("Choose today’s practice", style = MaterialTheme.typography.titleLarge)
                        Text("Start with a phonics level or let adaptive practice revisit words that needed help.", color = MaxColors.TextSecondary)

                        if (!soundEnabled) {
                            GameCard(Modifier.fillMaxWidth().background(MaxColors.Gold.copy(alpha = .08f))) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Spoken instructions are off", color = MaxColors.Gold, fontWeight = FontWeight.Bold)
                                    Text("Star Speller needs voice prompts so the word stays hidden.", color = MaxColors.TextSecondary)
                                    TextButton(onClick = onEnableVoice) { Text("Turn on spoken instructions", color = MaxColors.Cyan) }
                                }
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SecondaryAction("Manage words", onManageWords, Modifier.weight(1f))
                            PrimaryAction(
                                "Start $sessionLength words",
                                onStart,
                                Modifier.weight(1f),
                                enabled = soundEnabled && practiceWords.isNotEmpty(),
                                color = MaxColors.Primary,
                            )
                        }

                        Text("Change practice", fontWeight = FontWeight.Bold)
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(groupColumnCount),
                            modifier = Modifier.fillMaxWidth()
                                .height((((groups.size + groupColumnCount - 1) / groupColumnCount) * 76).dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(groups) { group ->
                                val selected = selectedGroup == group
                                FilterChip(
                                    selected = selected,
                                    onClick = { onGroup(group) },
                                    label = {
                                        Column(Modifier.padding(vertical = 5.dp)) {
                                            Text(group.title, fontWeight = FontWeight.Bold)
                                            Text(group.subtitle, style = MaterialTheme.typography.labelSmall)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(68.dp),
                                )
                            }
                        }

                        Text("Mission length", fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 5, 10).forEach { length ->
                                FilterChip(
                                    selected = sessionLength == length,
                                    onClick = { onLength(length) },
                                    label = { Text("$length words") },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                )
                            }
                        }

                        if (practiceWords.isEmpty()) {
                            Text("These words cannot be used with the handwriting tool. Ask a grown-up to review the custom list.", color = MaxColors.Gold)
                        } else {
                            Text("${selectedGroup.title} · ${practiceWords.size} words", color = MaxColors.TextSecondary, fontWeight = FontWeight.Bold)
                            Text(
                                practiceWords.take(8).joinToString("  ·  ") { library.displayForm(it) } +
                                    if (practiceWords.size > 8) "  +${practiceWords.size - 8} more" else "",
                                color = MaxColors.Cyan,
                            )
                        }

                        SecondaryAction("Grown-up spelling summary", onProgress, Modifier.fillMaxWidth())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Lock, null, tint = MaxColors.TextSecondary, modifier = Modifier.size(18.dp))
                            Text(" Attempts, errors, hints and word mastery for ${store.activeProfile()?.name ?: "this child"}", color = MaxColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                GameCard(Modifier.fillMaxWidth().border(1.dp, MaxColors.Purple.copy(alpha = .5f), RoundedCornerShape(24.dp))) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.star_speller_icon), null, Modifier.size(120.dp))
                        Column(Modifier.padding(start = 20.dp)) {
                            Text("Hear it. Type it. Write it.", style = MaterialTheme.typography.headlineSmall)
                            Text("Every correct keyboard spelling unlocks the same handwriting tool used by Comet Writer.", color = MaxColors.TextSecondary)
                        }
                    }
                }

                GameCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = onToggleHowTo, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.Help, null, tint = MaxColors.Cyan)
                            Text(" How to play", modifier = Modifier.weight(1f), textAlign = TextAlign.Start, fontWeight = FontWeight.Bold)
                            Icon(if (showHowTo) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                        }
                        if (showHowTo) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StarInstruction("1", "Listen", "Hear the word as often as you need.", Modifier.weight(1f))
                                StarInstruction("2", "Spell", "Type the word using the keyboard.", Modifier.weight(1f))
                                StarInstruction("3", "Handwrite", "Form every letter in Comet Writer.", Modifier.weight(1f))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun StarMenuHeader(wordCount: Int, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        ScreenHeader("Star Speller", onBack) {
            Text(
                "ABC  $wordCount",
                color = MaxColors.Cyan,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            "Listen, spell, then write",
            color = MaxColors.TextSecondary,
            modifier = Modifier.padding(start = 72.dp),
        )
    }
}

@Composable
private fun StarInstruction(number: String, title: String, detail: String, modifier: Modifier) {
    GameCard(modifier.height(118.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(number, color = MaxColors.Gold, fontWeight = FontWeight.ExtraBold)
            Text(title, fontWeight = FontWeight.Bold)
            Text(detail, color = MaxColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun StarWordGame(
    library: StarWordLibrary,
    store: PlayerStore,
    word: String,
    wordNumber: Int,
    wordCount: Int,
    score: Int,
    answer: String,
    hintUses: Int,
    readyToWrite: Boolean,
    voiceVolume: Float,
    soundEffectsEnabled: Boolean,
    soundEffectsVolume: Float,
    onAnswer: (String) -> Unit,
    onHintOpened: () -> Unit,
    onCorrect: () -> Unit,
    onWrong: () -> Unit,
    onHandwrite: () -> Unit,
    onSpellAloud: () -> Unit,
    onBack: () -> Unit,
) {
    val custom = store.customWords().firstOrNull { it.text.equals(word, ignoreCase = true) }
    val contextSentence = custom?.context ?: library.context(word)
    val displayed = library.displayForm(word)
    val feedback = rememberGameFeedback(soundEffectsEnabled, soundEffectsVolume)
    val context = LocalContext.current
    val accessibility = remember(context) {
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    }
    val talkBack = accessibility.isTouchExplorationEnabled
    val speaker = rememberStarSpellingSpeaker(library, voiceVolume)
    var message by rememberSaveable(word) { mutableStateOf(if (readyToWrite) "Correct. Handwrite the word when you are ready." else "Listen carefully, then type the word.") }
    var correction by rememberSaveable(word) { mutableStateOf(false) }
    var hintActive by rememberSaveable(word) { mutableStateOf(false) }
    var audioFailed by rememberSaveable(word) { mutableStateOf(false) }
    var spokenAlternative by rememberSaveable(word) { mutableStateOf(false) }
    var focusGeneration by rememberSaveable(word) { mutableIntStateOf(0) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp

    fun speak() {
        if (talkBack) return
        audioFailed = false
        speaker.speak(word, contextSentence, custom?.recordingFile) { audioFailed = true }
    }

    fun check() {
        val normalized = answer.trim().lowercase().filter(Char::isLetter)
        if (normalized.isEmpty() || readyToWrite) return
        if (normalized == word.trim().lowercase()) {
            correction = false
            hintActive = false
            message = "Correct. Now handwrite the word."
            feedback.correct()
            keyboard?.hide()
            onCorrect()
        } else {
            correction = true
            hintActive = false
            message = "Almost! Listen again, check each letter, and try once more."
            feedback.incorrect()
            onWrong()
            speak()
            focusGeneration++
        }
    }

    LaunchedEffect(word, readyToWrite) {
        if (!readyToWrite) {
            delay(350)
            speak()
        }
    }
    LaunchedEffect(word, readyToWrite, focusGeneration, talkBack) {
        if (!readyToWrite && !talkBack && !hintActive) {
            delay(if (focusGeneration == 0) 550 else 350)
            runCatching { focusRequester.requestFocus() }
            keyboard?.show()
        }
    }
    BackHandler(onBack = onBack)

    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxWidth().widthIn(max = 900.dp).align(Alignment.CenterHorizontally).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    ScreenHeader("Star Speller", onBack) {
                        Text(
                            "★ $score   ${word.length} letters",
                            color = MaxColors.Gold,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        "Word $wordNumber of $wordCount",
                        color = MaxColors.Cyan,
                        modifier = Modifier.padding(start = 72.dp),
                    )
                }
                LinearProgressIndicator(progress = { (wordNumber - 1f) / wordCount.coerceAtLeast(1) }, modifier = Modifier.fillMaxWidth())

                if (landscape) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
                        ListenCard(word, library.spokenPrompt(word, contextSentence), audioFailed, ::speak, Modifier.weight(1f))
                        SpellingCard(
                            displayed, word, answer, hintUses, readyToWrite, correction, hintActive, message, talkBack, spokenAlternative,
                            focusRequester, onAnswer = {
                                onAnswer(it)
                                if (correction) { correction = false; message = "Make your changes, then check the word again." }
                            },
                            onToggleHint = {
                                if (hintActive) {
                                    hintActive = false; message = "Keep spelling with the full keyboard."; focusGeneration++
                                } else {
                                    hintActive = true; message = "Three keys are lit. Choose the next letter."; keyboard?.hide(); onHintOpened()
                                }
                            },
                            onHintLetter = { letter ->
                                onAnswer(answer + letter); hintActive = false; message = "Good choice. Keep spelling the word."; focusGeneration++
                            },
                            onCheck = ::check,
                            onHandwrite = onHandwrite,
                            onAlternative = { spokenAlternative = true },
                            onAlternativeDone = onSpellAloud,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    ListenCard(word, library.spokenPrompt(word, contextSentence), audioFailed, ::speak, Modifier.fillMaxWidth())
                    SpellingCard(
                        displayed, word, answer, hintUses, readyToWrite, correction, hintActive, message, talkBack, spokenAlternative,
                        focusRequester, onAnswer = {
                            onAnswer(it)
                            if (correction) { correction = false; message = "Make your changes, then check the word again." }
                        },
                        onToggleHint = {
                            if (hintActive) {
                                hintActive = false; message = "Keep spelling with the full keyboard."; focusGeneration++
                            } else {
                                hintActive = true; message = "Three keys are lit. Choose the next letter."; keyboard?.hide(); onHintOpened()
                            }
                        },
                        onHintLetter = { letter ->
                            onAnswer(answer + letter); hintActive = false; message = "Good choice. Keep spelling the word."; focusGeneration++
                        },
                        onCheck = ::check,
                        onHandwrite = onHandwrite,
                        onAlternative = { spokenAlternative = true },
                        onAlternativeDone = onSpellAloud,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ListenCard(
    word: String,
    accessiblePrompt: String,
    audioFailed: Boolean,
    onSpeak: () -> Unit,
    modifier: Modifier,
) {
    GameCard(modifier.border(1.dp, MaxColors.Purple.copy(alpha = .48f), RoundedCornerShape(24.dp))) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Listen carefully", style = MaterialTheme.typography.titleLarge)
            Text("The word stays hidden until you spell it.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
            Button(
                onClick = onSpeak,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaxColors.Purple.copy(alpha = .28f)),
                modifier = Modifier.size(116.dp).border(2.dp, MaxColors.Cyan.copy(alpha = .6f), CircleShape).semantics {
                    contentDescription = accessiblePrompt
                },
            ) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = MaxColors.Cyan, modifier = Modifier.size(44.dp)) }
            if (audioFailed) {
                Text("The word could not play. Check the sound, then try again.", color = MaxColors.Gold, textAlign = TextAlign.Center)
                Button(onClick = onSpeak, colors = ButtonDefaults.buttonColors(containerColor = MaxColors.Gold)) {
                    Text("Try voice prompt again", color = MaxColors.SpaceDark, fontWeight = FontWeight.Bold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                repeat(word.length) { Box(Modifier.width(24.dp).height(4.dp).background(MaxColors.Cyan.copy(alpha = .72f), RoundedCornerShape(50))) }
            }
            Text("${word.length} letter${if (word.length == 1) "" else "s"}", color = MaxColors.TextSecondary)
        }
    }
}

@Composable
private fun SpellingCard(
    displayedWord: String,
    word: String,
    answer: String,
    hintUses: Int,
    readyToWrite: Boolean,
    correction: Boolean,
    hintActive: Boolean,
    message: String,
    talkBack: Boolean,
    spokenAlternative: Boolean,
    focusRequester: FocusRequester,
    onAnswer: (String) -> Unit,
    onToggleHint: () -> Unit,
    onHintLetter: (Char) -> Unit,
    onCheck: () -> Unit,
    onHandwrite: () -> Unit,
    onAlternative: () -> Unit,
    onAlternativeDone: () -> Unit,
    modifier: Modifier,
) {
    GameCard(modifier.border(1.dp, (if (readyToWrite) MaxColors.Primary else MaxColors.Cyan).copy(alpha = .5f), RoundedCornerShape(24.dp))) {
        Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (readyToWrite) {
                Icon(Icons.Rounded.CheckCircle, null, tint = MaxColors.Primary, modifier = Modifier.size(58.dp))
                Text("Great spelling!", style = MaterialTheme.typography.headlineSmall)
                Text(displayedWord, style = MaterialTheme.typography.headlineLarge, color = MaxColors.Cyan, fontWeight = FontWeight.ExtraBold)
                Text("Now handwrite the whole word in Comet Writer.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
                PrimaryAction("Handwrite $displayedWord", onHandwrite, Modifier.fillMaxWidth(), color = MaxColors.Cyan)
                if (talkBack) {
                    if (spokenAlternative) {
                        Text("Spell each letter aloud, then mark this step complete.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
                        PrimaryAction("Done spelling aloud", onAlternativeDone, Modifier.fillMaxWidth(), color = MaxColors.Primary)
                    } else {
                        SecondaryAction("Spell aloud instead", onAlternative, Modifier.fillMaxWidth())
                    }
                }
                return@Column
            }

            Text("Type the word", style = MaterialTheme.typography.titleLarge)
            Text("Use the keyboard, then check your spelling.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
            OutlinedTextField(
                value = answer,
                onValueChange = { onAnswer(it.filter(Char::isLetter).take(PlayerStore.MAX_CUSTOM_WORD_LENGTH)) },
                label = { Text("Type here") },
                singleLine = true,
                enabled = !hintActive,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onCheck() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (correction) MaxColors.Gold else MaxColors.Cyan,
                    unfocusedBorderColor = if (correction) MaxColors.Gold else Color.White.copy(alpha = .18f),
                ),
                modifier = Modifier.fillMaxWidth().height(68.dp).focusRequester(focusRequester).semantics {
                    contentDescription = "Spell the spoken word"
                },
            )

            val canUseHint = hintActive ||
                (answer.trim().length < word.length && StarSpellerPolicy.canUseAnotherHint(hintUses))
            Button(
                onClick = onToggleHint,
                enabled = canUseHint,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaxColors.SpaceDark,
                    contentColor = if (hintActive) MaxColors.Cyan else MaxColors.Gold,
                ),
            ) {
                Icon(if (hintActive) Icons.Rounded.Keyboard else Icons.Rounded.Lightbulb, null)
                Text(if (hintActive) " Show full keyboard" else " Hint: 3 keys (-10)", fontWeight = FontWeight.Bold)
            }

            if (hintActive) {
                val visible = StarCatalog.hintLetters(word, answer.trim().length)
                Text("Choose the next letter", color = MaxColors.TextSecondary)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(6),
                    modifier = Modifier.fillMaxWidth().height(230.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(('a'..'z').toList()) { letter ->
                        val shown = letter in visible
                        Button(
                            onClick = { onHintLetter(letter) },
                            enabled = shown,
                            modifier = Modifier.height(44.dp).semantics { if (shown) contentDescription = "Letter ${letter.uppercase()}" },
                            contentPadding = ButtonDefaults.ContentPadding,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaxColors.Cyan,
                                disabledContainerColor = MaxColors.SpaceDark.copy(alpha = .48f),
                            ),
                        ) { Text(if (shown) letter.uppercase() else " ", color = MaxColors.SpaceDark, fontWeight = FontWeight.ExtraBold) }
                    }
                }
            }

            Text(message, color = if (correction) MaxColors.Gold else MaxColors.TextSecondary, textAlign = TextAlign.Center)
            PrimaryAction("Check word", onCheck, Modifier.fillMaxWidth(), enabled = answer.isNotBlank(), color = MaxColors.Primary)
            Text("${StarSpellerPolicy.points(hintUses)} points available", color = MaxColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun StarSummary(
    wordCount: Int,
    firstTryCount: Int,
    score: Int,
    onAgain: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    SpaceBackground {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        ) {
            Icon(Icons.Rounded.Star, null, tint = MaxColors.Gold, modifier = Modifier.size(76.dp))
            Text("Spelling mission complete!", style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            Text("You completed every spelling and writing step.", color = MaxColors.TextSecondary, textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth().widthIn(max = 520.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryStat(wordCount.toString(), if (wordCount == 1) "Word" else "Words", Modifier.weight(1f))
                SummaryStat(firstTryCount.toString(), "First try", Modifier.weight(1f))
                SummaryStat(score.toString(), "Score", Modifier.weight(1f))
            }
            PrimaryAction("Play this list again", onAgain, Modifier.fillMaxWidth().widthIn(max = 460.dp), color = MaxColors.Primary)
            SecondaryAction("Back to Star Speller", onBack, Modifier.fillMaxWidth().widthIn(max = 460.dp))
        }
    }
}

@Composable
private fun SummaryStat(value: String, label: String, modifier: Modifier) {
    GameCard(modifier.height(118.dp)) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaxColors.Cyan, fontWeight = FontWeight.ExtraBold)
            Text(label, color = MaxColors.TextSecondary)
        }
    }
}

private class StarSpellingSpeaker(
    private val speech: CometSpeechService,
    private val library: StarWordLibrary,
) {
    private var failure: (() -> Unit)? = null

    fun speak(word: String, context: String?, recordingFile: String?, onFailure: () -> Unit) {
        failure = onFailure
        speech.speakPrompt(library.spokenPrompt(word, context), recordingFile)
    }

    fun reportFailure() {
        failure?.invoke()
    }
}

@Composable
private fun rememberStarSpellingSpeaker(library: StarWordLibrary, volume: Float): StarSpellingSpeaker {
    val context = LocalContext.current
    var wrapper by remember { mutableStateOf<StarSpellingSpeaker?>(null) }
    val speech = remember(context, volume) {
        CometSpeechService(context, volume) { wrapper?.reportFailure() }
    }
    if (wrapper == null) wrapper = StarSpellingSpeaker(speech, library)
    DisposableEffect(speech) { onDispose { speech.close() } }
    return requireNotNull(wrapper)
}
