package com.maxpuzzles.fire.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.media.MediaPlayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.maxpuzzles.fire.data.CustomWord
import com.maxpuzzles.fire.data.MasteryLevel
import com.maxpuzzles.fire.data.PlayerStore
import com.maxpuzzles.fire.data.WritingAttempt
import com.maxpuzzles.fire.data.WritingHand
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.ScreenHeader
import com.maxpuzzles.fire.ui.SecondaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.theme.MaxColors
import java.io.File

private enum class ParentPage { OVERVIEW, PROFILES, WORDS, WRITING, TIMER }

@Composable
fun MissionControlScreen(
    store: PlayerStore,
    initialPage: String = "OVERVIEW",
    skipGate: Boolean = false,
    onDataChanged: () -> Unit,
    onExportPdf: () -> Unit,
    onBack: () -> Unit,
) {
    var unlocked by rememberSaveable(skipGate) { mutableStateOf(skipGate) }
    if (!unlocked) {
        ParentAccessGate(
            store = store,
            onApproved = { unlocked = true },
            onBack = onBack,
        )
        return
    }

    var pageName by rememberSaveable(initialPage) { mutableStateOf(initialPage) }
    var revision by remember { mutableIntStateOf(0) }
    val page = ParentPage.entries.firstOrNull { it.name == pageName } ?: ParentPage.OVERVIEW
    val standaloneWords = skipGate && initialPage == ParentPage.WORDS.name
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(if (standaloneWords) "My Words" else "Mission Control", onBack)
            if (!standaloneWords) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                ) {
                    ParentPage.entries.forEach { option ->
                        FilterChip(
                            selected = page == option,
                            onClick = { pageName = option.name },
                            label = { Text(option.name.lowercase().replaceFirstChar(Char::uppercase)) },
                        )
                    }
                }
            }
            when (page) {
                ParentPage.OVERVIEW -> ParentOverview(store, revision, onExportPdf)
                ParentPage.PROFILES -> ParentProfiles(store, revision) {
                    revision++
                    onDataChanged()
                }
                ParentPage.WORDS -> CustomWordsManager(store, revision) {
                    revision++
                    onDataChanged()
                }
                ParentPage.WRITING -> WritingHistory(store, revision)
                ParentPage.TIMER -> TimerControls(store, revision) {
                    revision++
                    onDataChanged()
                }
            }
        }
    }
}

@Composable
private fun ParentAccessGate(store: PlayerStore, onApproved: () -> Unit, onBack: () -> Unit) {
    var stage by rememberSaveable { mutableStateOf(if (store.hasParentPasscode()) "passcode" else "math") }
    var value by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }
    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Grown-up access", onBack)
            GameCard(
                Modifier.fillMaxWidth().widthIn(max = 480.dp).align(Alignment.CenterHorizontally).padding(24.dp),
            ) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        when (stage) {
                            "math" -> "Grown-up check"
                            "setup" -> "Create a parent passcode"
                            else -> "Enter parent passcode"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        when (stage) {
                            "math" -> "What is 7 × 8?"
                            "setup" -> "Choose four digits. Children should not know this code."
                            else -> "Enter the four-digit code for Mission Control."
                        },
                        color = MaxColors.TextSecondary,
                    )
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it.filter(Char::isDigit).take(4); error = "" },
                        label = { Text(if (stage == "math") "Answer" else "Passcode") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (stage == "setup") {
                        OutlinedTextField(
                            value = confirm,
                            onValueChange = { confirm = it.filter(Char::isDigit).take(4); error = "" },
                            label = { Text("Confirm passcode") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (error.isNotEmpty()) Text(error, color = MaxColors.Error)
                    PrimaryAction(
                        if (stage == "setup") "Save passcode" else "Continue",
                        {
                            when (stage) {
                                "math" -> if (value == "56") {
                                    stage = "setup"
                                    value = ""
                                } else {
                                    error = "That answer is not right."
                                }
                                "setup" -> if (value.length == 4 && value == confirm && store.setParentPasscode(value)) {
                                    onApproved()
                                } else {
                                    error = "Enter the same four digits twice."
                                }
                                else -> if (store.verifyParentPasscode(value)) {
                                    onApproved()
                                } else {
                                    error = "Passcode not recognised."
                                }
                            }
                        },
                        Modifier.fillMaxWidth(),
                        enabled = value.isNotEmpty(),
                    )
                    if (stage == "passcode") {
                        TextButton(
                            onClick = {
                                stage = "math"
                                value = ""
                                error = ""
                            },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Text("Forgot the code? Use the grown-up check")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParentOverview(store: PlayerStore, revision: Int, onExportPdf: () -> Unit) {
    val profile = remember(revision) { store.activeProfile() }
    val writing = remember(revision) { store.writingAttempts() }
    val spelling = remember(revision) { store.spellingAttempts() }
    Column(
        Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("${profile?.name ?: "Player"}’s progress", style = MaterialTheme.typography.headlineMedium)
        ParentMetric("Overall", "${profile?.puzzlesCompleted ?: 0} activities · ${profile?.coins ?: 0} stars")
        ParentMetric("Circuit Challenge", "${store.circuitTotalStars()} / 210 story stars")
        ParentMetric("Dot-to-Dot Discovery", "${store.completedDotPuzzleIds().size} / 84 pictures")
        ParentMetric(
            "Comet Writer",
            "${writing.size} attempts · ${writing.count { it.score >= 80 }} strong flights",
        )
        ParentMetric(
            "Star Speller",
            "${spelling.size} attempts · ${spelling.count { it.firstTry }} first-try words",
        )
        StarSpellingProgress(store, spelling)
        Button(onClick = onExportPdf, modifier = Modifier.fillMaxWidth().height(54.dp)) {
            Icon(Icons.Rounded.PictureAsPdf, null)
            Text(" Save local progress PDF")
        }
        Text(
            "Reports stay on this device unless you choose where to save or share them.",
            color = MaxColors.TextSecondary,
        )
    }
}

@Composable
private fun StarSpellingProgress(store: PlayerStore, attempts: List<com.maxpuzzles.fire.data.SpellingAttempt>) {
    val successful = attempts.count { it.wasSuccessful }
    val firstTry = attempts.count { it.firstTry }
    val grouped = attempts.groupBy { it.word.trim().lowercase() }
    val words = grouped.map { (word, records) ->
        val mastery = store.spellingMastery(word)
        val support = records.sumOf { it.errorCount + it.hintUses }
        Triple(word, mastery, support)
    }.sortedWith(
        compareBy<Triple<String, MasteryLevel, Int>> { it.second.ordinal }
            .thenByDescending { it.third }
            .thenByDescending { item -> grouped[item.first].orEmpty().maxOfOrNull { it.timestamp } ?: 0L },
    ).take(12)

    GameCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Spelling progress", style = MaterialTheme.typography.titleLarge)
            Text(
                "Star Speller records attempts, successful spellings, corrections and hint use.",
                color = MaxColors.TextSecondary,
            )
            if (attempts.isEmpty()) {
                Text("No spelling evidence yet", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Text("Complete a Star Speller word and its result will appear here.", color = MaxColors.TextSecondary)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpellingMetric("Attempts", attempts.size.toString(), Modifier.weight(1f))
                    SpellingMetric("First try", "${if (successful == 0) 0 else (firstTry * 100f / successful).toInt()}%", Modifier.weight(1f))
                    SpellingMetric("Hints", attempts.sumOf { it.hintUses }.toString(), Modifier.weight(1f))
                    SpellingMetric("Mastered", grouped.keys.count { store.spellingMastery(it) == MasteryLevel.MASTERED }.toString(), Modifier.weight(1f))
                }
                words.forEach { (word, mastery, _) ->
                    val records = grouped.getValue(word)
                    Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(word, modifier = Modifier.widthIn(min = 105.dp), style = MaterialTheme.typography.titleMedium)
                        Column(Modifier.weight(1f)) {
                            Text(mastery.name.lowercase().replaceFirstChar(Char::uppercase), color = masteryColor(mastery))
                            Text(
                                "${records.size} attempt${if (records.size == 1) "" else "s"} · ${records.sumOf { it.errorCount }} error${if (records.sumOf { it.errorCount } == 1) "" else "s"} · ${records.sumOf { it.hintUses }} hint${if (records.sumOf { it.hintUses } == 1) "" else "s"}",
                                color = MaxColors.TextSecondary,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpellingMetric(title: String, value: String, modifier: Modifier) {
    GameCard(modifier.height(70.dp)) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaxColors.Cyan)
            Text(title, color = MaxColors.TextSecondary, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ParentMetric(title: String, detail: String) {
    GameCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(detail, color = MaxColors.TextSecondary)
        }
    }
}

@Composable
private fun ParentProfiles(store: PlayerStore, revision: Int, changed: () -> Unit) {
    val profiles = remember(revision) { store.profiles() }
    var newName by rememberSaveable { mutableStateOf("") }
    var newHandName by rememberSaveable { mutableStateOf(WritingHand.RIGHT.name) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val duplicateName = newName.isNotBlank() && !store.isProfileNameAvailable(newName)
    Column(
        Modifier
            .fillMaxSize()
            .widthIn(max = 700.dp)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        profiles.forEach { profile ->
            GameCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(profile.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        if (profiles.size > 1) {
                            IconButton(onClick = { pendingDeleteId = profile.id }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete ${profile.name}", tint = MaxColors.Error)
                            }
                        }
                    }
                    Text("${profile.puzzlesCompleted} activities · ${profile.coins} stars", color = MaxColors.TextSecondary)
                    if (profile.id == store.activeProfileId) {
                        Text("Writing hand", color = MaxColors.Cyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WritingHand.entries.forEach { hand ->
                                FilterChip(
                                    selected = profile.writingHand == hand,
                                    onClick = { store.setWritingHand(hand); changed() },
                                    label = { Text(hand.title) },
                                )
                            }
                        }
                    } else {
                        SecondaryAction("Make active", { store.selectProfile(profile.id); changed() }, Modifier.fillMaxWidth())
                    }
                }
            }
        }
        GameCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Add a child", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(
                    newName,
                    { newName = it.take(PlayerStore.MAX_NAME_LENGTH) },
                    label = { Text("Name") },
                    isError = duplicateName,
                    supportingText = if (duplicateName) ({ Text("That name already has a profile.") }) else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WritingHand.entries.forEach { hand ->
                        FilterChip(
                            selected = newHandName == hand.name,
                            onClick = { newHandName = hand.name },
                            label = { Text(hand.title) },
                        )
                    }
                }
                PrimaryAction(
                    "Add profile",
                    {
                        store.createProfile(newName, WritingHand.valueOf(newHandName))
                        newName = ""
                        changed()
                    },
                    Modifier.fillMaxWidth(),
                    enabled = newName.isNotBlank() && !duplicateName,
                )
            }
        }
    }
    pendingDeleteId?.let { id ->
        val profile = profiles.firstOrNull { it.id == id }
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Delete ${profile?.name ?: "profile"}?") },
            text = { Text("This removes this child’s progress, handwriting history, words and local recordings. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    store.recordingFilesForProfile(id).forEach { File(it).delete() }
                    if (store.deleteProfile(id)) changed()
                    pendingDeleteId = null
                }) { Text("Delete profile", color = MaxColors.Error) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteId = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun CustomWordsManager(store: PlayerStore, revision: Int, changed: () -> Unit) {
    val context = LocalContext.current
    val words = remember(revision) { store.customWords() }
    var word by rememberSaveable { mutableStateOf("") }
    var sentence by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf("") }
    var recordingId by remember { mutableStateOf<String?>(null) }
    var pendingWord by remember { mutableStateOf<CustomWord?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var playingId by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var editingWord by remember { mutableStateOf<CustomWord?>(null) }
    var editingSentence by rememberSaveable { mutableStateOf("") }

    fun stopPlayback() {
        player?.release()
        player = null
        playingId = null
    }

    fun togglePlayback(target: CustomWord) {
        if (playingId == target.id) {
            stopPlayback()
            return
        }
        stopPlayback()
        val path = target.recordingFile ?: return
        runCatching {
            player = MediaPlayer().also { media ->
                media.setDataSource(path)
                media.setOnCompletionListener { finished ->
                    finished.release()
                    player = null
                    playingId = null
                }
                media.setOnErrorListener { failed, _, _ ->
                    failed.release()
                    player = null
                    playingId = null
                    message = "That voice prompt could not play."
                    true
                }
                media.prepare()
                media.start()
                playingId = target.id
            }
        }.onFailure {
            stopPlayback()
            message = "That voice prompt could not play."
        }
    }

    fun startRecording(target: CustomWord) {
        val directory = File(context.filesDir, "family-prompts").apply { mkdirs() }
        val file = File(directory, "${store.activeProfileId}-${target.id}.m4a")
        val created = MediaRecorder()
        runCatching {
            created.setAudioSource(MediaRecorder.AudioSource.MIC)
            created.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            created.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            created.setOutputFile(file.absolutePath)
            created.prepare()
            created.start()
            recorder = created
            recordingId = target.id
            message = "Recording “${target.text}”…"
        }.onFailure {
            created.release()
            message = "The microphone could not start."
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val target = pendingWord
        pendingWord = null
        if (granted && target != null) startRecording(target)
        else if (!granted) message = "Microphone permission is needed only to save your own prompt."
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.readBytes()
                } ?: error("The file could not be opened")
                require(bytes.size <= 1_000_000) { "That file is too large. Choose a word list smaller than 1 MB." }
                bytes.toString(Charsets.UTF_8)
            }.onSuccess { raw ->
                val candidates = cometImportCandidates(raw)
                var added = 0
                var skipped = 0
                candidates.forEach { (candidate, candidateContext) ->
                    if (store.addCustomWord(candidate, candidateContext)) added++ else skipped++
                }
                message = when {
                    added == 0 -> "No new words found. Use unique words containing 1–10 letters."
                    skipped > 0 -> "Imported $added ${if (added == 1) "word" else "words"}. Skipped $skipped duplicate or unusable entries."
                    else -> "Imported $added ${if (added == 1) "word" else "words"}."
                }
                if (added > 0) changed()
            }.onFailure { failure ->
                message = failure.message ?: "That file could not be read. Save it as UTF-8 TXT or CSV and try again."
            }
        }
    }

    fun requestRecording(target: CustomWord) {
        stopPlayback()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startRecording(target)
        } else {
            pendingWord = target
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun stopRecording() {
        val target = words.firstOrNull { it.id == recordingId }
        val active = recorder
        recorder = null
        recordingId = null
        if (active != null && target != null) {
            val succeeded = runCatching { active.stop() }.isSuccess
            active.release()
            val file = File(context.filesDir, "family-prompts/${store.activeProfileId}-${target.id}.m4a")
            if (succeeded && file.isFile) {
                store.updateCustomWord(target.copy(recordingFile = file.absolutePath))
                message = "Saved the prompt for “${target.text}”."
                changed()
            } else {
                message = "That recording was too short. Try again."
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop() }
            recorder?.release()
            player?.release()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Add a practice word", style = MaterialTheme.typography.headlineMedium)
        Text("For ${store.activeProfile()?.name ?: "this child"} · used in Comet Writer and Star Speller", color = MaxColors.Cyan)
        Text("Use 1–10 letters. Add an optional example sentence so sound-alike words are clear.", color = MaxColors.TextSecondary)
        Button(onClick = { importLauncher.launch("*/*") }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Rounded.FolderOpen, null)
            Text(" Import TXT or CSV list")
        }
        Text("or add one word", color = MaxColors.TextSecondary, modifier = Modifier.align(Alignment.CenterHorizontally))
        OutlinedTextField(word, { word = it.filter(Char::isLetter).take(PlayerStore.MAX_CUSTOM_WORD_LENGTH) }, label = { Text("Word") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(sentence, { sentence = it.take(PlayerStore.MAX_CONTEXT_SENTENCE_LENGTH) }, label = { Text("Example sentence (optional)") }, modifier = Modifier.fillMaxWidth())
        Text("For contextual imports, use CSV headings “word,context” or write “word :: example sentence” on each line.", color = MaxColors.TextSecondary)
        PrimaryAction("Add word", {
            if (store.addCustomWord(word, sentence)) {
                word = ""
                sentence = ""
                message = "Word added."
                changed()
            } else {
                message = "Use a new word containing letters only."
            }
        }, Modifier.fillMaxWidth(), enabled = word.isNotBlank())
        if (message.isNotEmpty()) Text(message, color = MaxColors.Gold)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Saved words", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Text("${words.size}/${PlayerStore.MAX_CUSTOM_WORDS}", color = MaxColors.Cyan)
        }
        if (words.isEmpty()) {
            Text("No custom words yet. Star Speller will use its England Year 1 starter list, and Comet Writer’s built-in list is still available.", color = MaxColors.TextSecondary)
        }
        words.forEach { custom ->
            GameCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(custom.text, style = MaterialTheme.typography.titleLarge)
                        Text(custom.context ?: "No context sentence", color = MaxColors.TextSecondary)
                        if (custom.recordingFile != null) Text("Family recording saved", color = MaxColors.Primary)
                    }
                    TextButton(onClick = { editingWord = custom; editingSentence = custom.context.orEmpty() }) {
                        Text("Context")
                    }
                    if (custom.recordingFile != null) {
                        IconButton(onClick = { togglePlayback(custom) }) {
                            Icon(
                                if (playingId == custom.id) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = if (playingId == custom.id) "Stop voice prompt" else "Play voice prompt",
                                tint = MaxColors.Cyan,
                            )
                        }
                    }
                    IconButton(onClick = {
                        if (recordingId == custom.id) stopRecording() else requestRecording(custom)
                    }) {
                        Icon(
                            if (recordingId == custom.id) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = if (recordingId == custom.id) "Stop recording" else "Record ${custom.text}",
                            tint = if (recordingId == custom.id) MaxColors.Error else MaxColors.Cyan,
                        )
                    }
                    IconButton(onClick = {
                        store.deleteCustomWord(custom.id)?.let { File(it).delete() }
                        changed()
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete ${custom.text}", tint = MaxColors.Error)
                    }
                }
            }
        }
        GameCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("🔒  Private by design", color = MaxColors.Primary, style = MaterialTheme.typography.titleMedium)
                Text("Recordings are optional, made only after a tap, and stored locally inside the app. They are deleted with the word or profile.", color = MaxColors.TextSecondary)
            }
        }
    }
    editingWord?.let { custom ->
        AlertDialog(
            onDismissRequest = { editingWord = null },
            title = { Text("Example for “${custom.text}”") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Use a short sentence that makes the meaning obvious, especially for sound-alike words.", color = MaxColors.TextSecondary)
                    OutlinedTextField(
                        editingSentence,
                        { editingSentence = it.take(PlayerStore.MAX_CONTEXT_SENTENCE_LENGTH) },
                        label = { Text("Example sentence (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("${editingSentence.length}/${PlayerStore.MAX_CONTEXT_SENTENCE_LENGTH}", color = MaxColors.TextSecondary, modifier = Modifier.align(Alignment.End))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    store.updateCustomWord(custom.copy(context = editingSentence))
                    editingWord = null
                    changed()
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingWord = null }) { Text("Cancel") } },
        )
    }
}

internal fun cometImportCandidates(raw: String): List<Pair<String, String?>> {
    val lines = raw.lineSequence().map(String::trim).filter(String::isNotEmpty).toMutableList()
    val firstColumns = lines.firstOrNull()?.split(',')?.map { it.lowercase().filter { character -> character in 'a'..'z' } }.orEmpty()
    val hasContextHeader = firstColumns.firstOrNull() in setOf("word", "words") &&
        firstColumns.drop(1).any { it in setOf("context", "sentence", "example", "examplesentence") }
    if (hasContextHeader) {
        lines.removeAt(0)
        return lines.map { line ->
            val columns = line.split(',', limit = 2)
            columns.first().trim().trim('"') to columns.getOrNull(1)?.trim()?.trim('"')
        }
    }
    return buildList {
        lines.forEach { line ->
            when {
                " :: " in line -> {
                    val parts = line.split(" :: ", limit = 2)
                    add(parts[0] to parts.getOrNull(1))
                }
                '\t' in line -> {
                    val parts = line.split('\t', limit = 2)
                    add(parts[0] to parts.getOrNull(1))
                }
                else -> line.split(' ', ',', ';', '|').filter(String::isNotBlank).forEach { add(it to null) }
            }
        }
        if (firstOrNull()?.first?.lowercase()?.filter { it in 'a'..'z' } in setOf("word", "words")) removeAt(0)
    }
}

@Composable
private fun WritingHistory(store: PlayerStore, revision: Int) {
    val attempts = remember(revision) { store.writingAttempts().reversed() }
    var replay by remember { mutableStateOf<WritingAttempt?>(null) }
    Column(
        Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Writing history", style = MaterialTheme.typography.headlineMedium)
        if (attempts.isEmpty()) Text("No writing attempts yet.", color = MaxColors.TextSecondary)
        attempts.take(80).forEach { attempt ->
            GameCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(attempt.character, style = MaterialTheme.typography.headlineMedium, color = masteryColor(store.masteryForCharacter(attempt.character)))
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text("${attempt.score} / 100 · ${attempt.assistance.title}")
                        Text(attempt.corrections.joinToString().ifBlank { "No correction flagged" }, color = MaxColors.TextSecondary)
                    }
                    IconButton(onClick = { replay = attempt }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Replay ${attempt.character}")
                    }
                }
            }
        }
    }
    replay?.let { attempt ->
        AlertDialog(
            onDismissRequest = { replay = null },
            title = { Text("Replay ${attempt.character} · ${attempt.score}/100") },
            text = {
                Canvas(Modifier.fillMaxWidth().height(320.dp)) {
                    if (attempt.trace.size > 1) {
                        val path = Path()
                        attempt.trace.forEachIndexed { index, point ->
                            val offset = Offset(point.x * size.width, (point.y / 1.08f) * size.height)
                            if (index == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
                        }
                        drawPath(path, MaxColors.Gold, style = Stroke(12f, cap = StrokeCap.Round))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { replay = null }) { Text("Close") } },
        )
    }
}

@Composable
private fun TimerControls(store: PlayerStore, revision: Int, changed: () -> Unit) {
    val state = remember(revision) { store.playTimerState() }
    Column(
        Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Play timer", style = MaterialTheme.typography.headlineMedium)
        Text(
            "The timer uses wall-clock time and locks the games when it ends. A parent passcode unlocks Mission Control.",
            color = MaxColors.TextSecondary,
        )
        if (state != null) {
            val remaining = state.remainingMillis()
            ParentMetric("Active timer", "${remaining / 60_000} minutes remaining")
            PrimaryAction("Remove timer", { store.removePlayTimer(); changed() }, Modifier.fillMaxWidth(), color = MaxColors.Error)
        } else {
            listOf(15, 30, 45, 60).forEach { minutes ->
                SecondaryAction("Start $minutes minute timer", { store.startPlayTimer(minutes); changed() }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun masteryColor(mastery: MasteryLevel): Color = when (mastery) {
    MasteryLevel.NEW -> MaxColors.TextSecondary
    MasteryLevel.PRACTISING -> MaxColors.Purple
    MasteryLevel.SECURE -> MaxColors.Cyan
    MasteryLevel.MASTERED -> MaxColors.Primary
}
