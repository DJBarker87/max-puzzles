package com.maxpuzzles.fire.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.maxpuzzles.fire.ui.GameCard
import com.maxpuzzles.fire.ui.PrimaryAction
import com.maxpuzzles.fire.ui.ScreenHeader
import com.maxpuzzles.fire.ui.SecondaryAction
import com.maxpuzzles.fire.ui.SpaceBackground
import com.maxpuzzles.fire.ui.rememberGameFeedback
import com.maxpuzzles.fire.ui.theme.MaxColors
import java.util.Locale

private val rocketDots = listOf(
    0.50f to 0.08f,
    0.40f to 0.24f,
    0.40f to 0.50f,
    0.20f to 0.70f,
    0.39f to 0.66f,
    0.39f to 0.84f,
    0.50f to 0.96f,
    0.61f to 0.84f,
    0.61f to 0.66f,
    0.80f to 0.70f,
    0.60f to 0.50f,
    0.60f to 0.24f,
)

@Composable
fun DotToDotScreen(soundEnabled: Boolean, onPuzzleComplete: () -> Unit, onBack: () -> Unit) {
    val feedback = rememberGameFeedback(soundEnabled)
    var nextDot by rememberSaveable { mutableIntStateOf(1) }
    var message by rememberSaveable { mutableStateOf("Start at dot 1") }
    var recorded by rememberSaveable { mutableStateOf(false) }
    val complete = nextDot > rocketDots.size
    LaunchedEffect(complete) {
        if (complete && !recorded) {
            recorded = true
            onPuzzleComplete()
        }
    }

    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Dot-to-Dot Discovery", onBack)
            Text(
                if (complete) "A rocket! Ready for launch." else message,
                style = MaterialTheme.typography.titleMedium,
                color = if (complete) MaxColors.Gold else MaxColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .padding(16.dp),
            ) {
                val dotSize = 48.dp
                Canvas(Modifier.fillMaxSize()) {
                    if (nextDot > 1) {
                        val finished = if (complete) rocketDots.size else nextDot - 1
                        val path = Path()
                        rocketDots.take(finished).forEachIndexed { index, point ->
                            val offset = Offset(point.first * size.width, point.second * size.height)
                            if (index == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
                        }
                        if (complete) {
                            val first = rocketDots.first()
                            path.lineTo(first.first * size.width, first.second * size.height)
                        }
                        drawPath(path, MaxColors.Teal, style = Stroke(width = 8f, cap = StrokeCap.Round))
                    }
                }
                rocketDots.forEachIndexed { index, point ->
                    val number = index + 1
                    val selected = number < nextDot
                    Button(
                        onClick = {
                            if (number == nextDot) {
                                nextDot++
                                if (nextDot > rocketDots.size) feedback.complete() else feedback.correct()
                                message = if (nextDot > rocketDots.size) "Picture complete!" else "Great—now tap $nextDot"
                            } else if (!selected) {
                                feedback.incorrect()
                                message = "Find dot $nextDot next"
                            }
                        },
                        enabled = !selected && !complete,
                        shape = CircleShape,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (number == nextDot) MaxColors.Gold else MaxColors.SpaceRaised,
                            contentColor = MaxColors.SpaceDark,
                            disabledContainerColor = MaxColors.Teal,
                            disabledContentColor = MaxColors.SpaceDark,
                        ),
                        modifier = Modifier
                            .size(dotSize)
                            .offset(
                                x = maxWidth * point.first - dotSize / 2,
                                y = maxHeight * point.second - dotSize / 2,
                            )
                            .semantics { contentDescription = "Dot $number" },
                    ) {
                        Text("$number", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
            if (complete) {
                PrimaryAction(
                    "Make another picture",
                    { nextDot = 1; message = "Start at dot 1"; recorded = false },
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                )
            } else {
                SecondaryAction(
                    "Start again",
                    { nextDot = 1; message = "Start at dot 1" },
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }
        }
    }
}

// Mirrors the built-in England Year 1 pool used by the iOS app. The sequence starts with
// approachable phonics words before mixing in common exception words and weekdays.
private val spellingWords = listOf(
    "off", "well", "miss", "buzz", "back", "bank", "think", "pocket", "rabbit",
    "catch", "fetch", "have", "give", "cats", "dogs", "catches", "hunting", "hunted",
    "hunter", "quicker", "quickest", "kit", "happy", "funny", "rain", "coin", "play",
    "toy", "home", "five", "blue", "night", "food", "book", "boat", "out", "now",
    "snow", "chief", "short", "fair", "year", "phonics", "which", "unhappy",
    "football", "bedroom", "farmyard", "the", "do", "to", "today", "of", "said",
    "says", "are", "were", "was", "is", "his", "has", "you", "your", "they", "be",
    "he", "me", "she", "we", "no", "go", "so", "by", "my", "here", "there",
    "where", "love", "come", "some", "one", "once", "ask", "friend", "school",
    "put", "push", "pull", "full", "house", "our", "Monday", "Tuesday", "Wednesday",
    "Thursday", "Friday", "Saturday", "Sunday",
)

@Composable
fun StarSpellerScreen(soundEnabled: Boolean, onPuzzleComplete: () -> Unit, onBack: () -> Unit) {
    val feedback = rememberGameFeedback(soundEnabled)
    val context = LocalContext.current
    var wordIndex by rememberSaveable { mutableIntStateOf(0) }
    var answer by rememberSaveable(wordIndex) { mutableStateOf("") }
    var message by rememberSaveable(wordIndex) { mutableStateOf("Listen, then type the word") }
    var complete by rememberSaveable(wordIndex) { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val word = spellingWords[wordIndex % spellingWords.size]
    DisposableEffect(context) {
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine.language = Locale.UK
                ttsReady = true
            }
        }
        tts = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            tts = null
        }
    }

    fun speak() {
        if (ttsReady) tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "spelling-word")
        else message = "The voice isn’t ready. Try the speaker again."
    }

    fun check() {
        if (answer.trim().lowercase() == word) {
            complete = true
            feedback.complete()
            message = "Brilliant spelling!"
            onPuzzleComplete()
        } else {
            feedback.incorrect()
            message = "Not quite. Listen once more and check every letter."
        }
    }

    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Star Speller", onBack)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Icon(
                    if (complete) Icons.Rounded.Celebration else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = if (complete) MaxColors.Gold else MaxColors.Purple,
                    modifier = Modifier.size(86.dp),
                )
                Text(
                    message,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    color = if (complete) MaxColors.Gold else Color.White,
                )
                if (!complete) {
                    Button(
                        onClick = ::speak,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = MaxColors.Purple, contentColor = MaxColors.SpaceDark),
                        modifier = Modifier.size(88.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Hear the word", modifier = Modifier.size(40.dp))
                    }
                    Text("${word.length} letters", color = MaxColors.TextSecondary, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it.filter(Char::isLetter).take(12); message = "Listen, then type the word" },
                        label = { Text("Type the word") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (answer.isNotBlank()) check() }),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaxColors.Purple),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PrimaryAction("Check spelling", ::check, Modifier.fillMaxWidth(), enabled = answer.isNotBlank(), color = MaxColors.Purple)
                } else {
                    Text(word, style = MaterialTheme.typography.displaySmall, color = MaxColors.Cyan)
                    PrimaryAction(
                        "Next word",
                        { wordIndex++; answer = ""; complete = false; message = "Listen, then type the word" },
                        Modifier.fillMaxWidth(),
                        color = MaxColors.Purple,
                    )
                }
            }
        }
    }
}

private val writingSymbols = (
    "coagqdiltkjvwuyfrnmhpbesxz" +
        "0123456789" +
        "COAGQDILTKJVWUYFRNMHPBESXZ"
    ).map(Char::toString)

@Composable
fun CometWriterScreen(soundEnabled: Boolean, onPuzzleComplete: () -> Unit, onBack: () -> Unit) {
    val feedback = rememberGameFeedback(soundEnabled)
    var symbolIndex by rememberSaveable { mutableIntStateOf(0) }
    var attempt by rememberSaveable(symbolIndex) { mutableIntStateOf(0) }
    var message by rememberSaveable(symbolIndex) { mutableStateOf("Trace over the glowing guide") }
    val strokes = remember(symbolIndex, attempt) { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var complete by rememberSaveable(symbolIndex) { mutableStateOf(false) }
    val symbol = writingSymbols[symbolIndex % writingSymbols.size]

    fun checkTrace() {
        val points = strokes.sumOf { it.size } + activeStroke.size
        if (points >= 25) {
            complete = true
            feedback.complete()
            message = "Lovely control! Your comet stayed moving."
            onPuzzleComplete()
        } else {
            feedback.incorrect()
            message = "Keep going—trace the whole symbol before checking."
        }
    }

    SpaceBackground {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader("Comet Writer", onBack)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Write $symbol", style = MaterialTheme.typography.headlineMedium)
                Text(message, color = if (complete) MaxColors.Gold else MaxColors.TextSecondary, textAlign = TextAlign.Center)
                GameCard(Modifier.fillMaxWidth().weight(1f)) {
                    Canvas(
                        Modifier
                            .fillMaxSize()
                            .semantics { contentDescription = "Writing pad for $symbol" }
                            .pointerInput(symbolIndex, attempt) {
                                detectDragGestures(
                                    onDragStart = { start -> activeStroke = listOf(start) },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        activeStroke = activeStroke + change.position
                                    },
                                    onDragEnd = {
                                        if (activeStroke.isNotEmpty()) strokes += activeStroke
                                        activeStroke = emptyList()
                                    },
                                    onDragCancel = { activeStroke = emptyList() },
                                )
                            },
                    ) {
                        drawContext.canvas.nativeCanvas.drawText(
                            symbol,
                            size.width / 2f,
                            size.height * 0.72f,
                            android.graphics.Paint().apply {
                                color = android.graphics.Color.argb(100, 103, 232, 249)
                                textSize = size.minDimension * 0.72f
                                textAlign = android.graphics.Paint.Align.CENTER
                                typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
                                style = android.graphics.Paint.Style.STROKE
                                strokeWidth = 10f
                            },
                        )
                        (strokes + listOf(activeStroke)).filter { it.size > 1 }.forEach { stroke ->
                            val path = Path().apply {
                                moveTo(stroke.first().x, stroke.first().y)
                                stroke.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(path, MaxColors.Gold, style = Stroke(width = 18f, cap = StrokeCap.Round))
                            drawPath(path, Color.White, style = Stroke(width = 5f, cap = StrokeCap.Round))
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SecondaryAction(
                        "Clear",
                        { attempt++; message = "Trace over the glowing guide"; complete = false },
                        Modifier.weight(1f),
                    )
                    PrimaryAction(
                        if (complete) "Next symbol" else "Check trace",
                        {
                            if (complete) {
                                symbolIndex++
                                attempt++
                                complete = false
                                message = "Trace over the glowing guide"
                            } else checkTrace()
                        },
                        Modifier.weight(1f),
                        color = MaxColors.Cyan,
                    )
                }
            }
        }
    }
}
