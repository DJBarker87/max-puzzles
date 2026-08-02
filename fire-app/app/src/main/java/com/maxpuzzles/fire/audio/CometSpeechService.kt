package com.maxpuzzles.fire.audio

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.maxpuzzles.fire.R
import com.maxpuzzles.fire.game.CometGlyph
import java.io.File
import java.util.Locale
import java.util.UUID

object CometAudioFocusBus {
    private val listeners = linkedSetOf<(Boolean) -> Unit>()
    private var active = false

    fun addListener(listener: (Boolean) -> Unit) {
        listeners += listener
        listener(active)
    }

    fun removeListener(listener: (Boolean) -> Unit) {
        listeners -= listener
    }

    internal fun setSpeechActive(value: Boolean) {
        if (active == value) return
        active = value
        listeners.toList().forEach { it(value) }
    }
}

/** British-English Comet Writer prompts assembled from speech and the reviewed iOS phonemes. */
class CometSpeechService(
    context: Context,
    private val volume: Float = 0.9f,
    private val onPlaybackFailure: () -> Unit = {},
) : AutoCloseable {
    private sealed interface Step {
        data class Spoken(val text: String) : Step
        data class Phoneme(val resource: Int) : Step
        data class Pause(val millis: Long) : Step
    }

    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val pending = ArrayDeque<Step>()
    private var player: MediaPlayer? = null
    private var ready = false
    private var initializationFinished = false
    private var failureReported = false
    private var closed = false
    private var utteranceId: String? = null
    private var tts: TextToSpeech? = null

    init {
        val engine = TextToSpeech(appContext) { status ->
            // Some Fire/Android builds invoke onInit before the constructor assignment returns.
            handler.post {
                val activeEngine = tts ?: return@post
                initializationFinished = true
                val languageStatus = if (status == TextToSpeech.SUCCESS) {
                    activeEngine.setLanguage(Locale.UK)
                } else {
                    TextToSpeech.LANG_NOT_SUPPORTED
                }
                ready = status == TextToSpeech.SUCCESS &&
                    languageStatus != TextToSpeech.LANG_MISSING_DATA &&
                    languageStatus != TextToSpeech.LANG_NOT_SUPPORTED
                if (ready) {
                    activeEngine.setSpeechRate(.43f)
                    activeEngine.setPitch(1.05f)
                } else {
                    reportFailure()
                }
                // Reviewed phoneme recordings remain usable even if synthesized speech is not.
                runNext()
            }
        }
        tts = engine
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit
                override fun onDone(id: String?) {
                    if (id == utteranceId) handler.post {
                        utteranceId = null
                        runNext()
                    }
                }
                @Deprecated("Deprecated by Android")
                override fun onError(id: String?) {
                    if (id == utteranceId) handler.post {
                        utteranceId = null
                        reportFailure()
                        runNext()
                    }
                }
                override fun onError(id: String?, errorCode: Int) = onError(id)
        })
    }

    fun speakLesson(glyph: CometGlyph) {
        if (glyph.character.firstOrNull()?.isDigit() == true) {
            play(
                listOf(
                    Step.Spoken("Number ${glyph.character}."),
                    Step.Pause(1_000),
                    Step.Spoken("${glyph.character} is ${glyph.exampleWord}."),
                ),
            )
            return
        }
        val sounds = phonemes(glyph.character) ?: return
        play(
            listOf(Step.Spoken("Letter."), Step.Pause(120)) +
                sounds.map(Step::Phoneme) +
                Step.Pause(1_000) +
                sounds.map(Step::Phoneme) +
                listOf(Step.Pause(100), Step.Spoken(examplePhrase(glyph))),
        )
    }

    fun speakLetterSound(glyph: CometGlyph) {
        if (glyph.character.firstOrNull()?.isDigit() == true) {
            play(
                listOf(
                    Step.Spoken("Listen for the number name."), Step.Pause(120),
                    Step.Spoken("Number ${glyph.character}."), Step.Pause(1_000),
                    Step.Spoken("Now write that number."),
                ),
            )
            return
        }
        val sounds = phonemes(glyph.character) ?: return
        play(
            listOf(Step.Spoken("Letter."), Step.Pause(120)) +
                sounds.map(Step::Phoneme) + Step.Pause(1_000) +
                sounds.map(Step::Phoneme) +
                listOf(Step.Pause(100), Step.Spoken(examplePhrase(glyph)), Step.Pause(120), Step.Spoken("Now write that letter.")),
        )
    }

    fun speakPath(animated: Boolean) = speakText(
        if (animated) "Watch the comet write this letter, then have a go."
        else "The path is shown. Start at the green star and follow the arrows.",
    )

    fun speakWord(word: String, introduction: String = "Write the word", recordingFile: String? = null) {
        val cleaned = word.trim()
        if (recordingFile != null && File(recordingFile).isFile) {
            if (playRecording(recordingFile) { speakWord(word, introduction, null) }) return
        }
        if (cleaned.length == 1 && cleaned.lowercase() !in setOf("a", "i")) {
            val sounds = phonemes(cleaned) ?: return
            play(
                listOf(Step.Spoken("Write this one-letter sound."), Step.Pause(120)) +
                    sounds.map(Step::Phoneme) +
                    listOf(Step.Pause(100), Step.Spoken("Now write the highlighted letter.")),
            )
        } else {
            speakText("$introduction $cleaned. Write it on one line. Now write the highlighted letter.")
        }
    }

    /** Plays a hidden-word Star Speller prompt, preferring a family recording when available. */
    fun speakPrompt(prompt: String, recordingFile: String? = null) {
        if (recordingFile != null && File(recordingFile).isFile) {
            if (playRecording(recordingFile) { speakText(prompt) }) return
        }
        speakText(prompt)
    }

    fun speakText(text: String) = play(listOf(Step.Spoken(text)))

    fun stop() {
        pending.clear()
        handler.removeCallbacksAndMessages(null)
        utteranceId = null
        tts?.stop()
        player?.release()
        player = null
        @Suppress("DEPRECATION")
        audioManager.abandonAudioFocus(null)
        CometAudioFocusBus.setSpeechActive(false)
    }

    override fun close() {
        if (closed) return
        closed = true
        stop()
        tts?.shutdown()
        tts = null
    }

    private fun play(steps: List<Step>) {
        stop()
        failureReported = false
        pending.addAll(steps)
        CometAudioFocusBus.setSpeechActive(true)
        @Suppress("DEPRECATION")
        audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        runNext()
    }

    private fun playRecording(path: String, fallback: () -> Unit): Boolean {
        stop()
        CometAudioFocusBus.setSpeechActive(true)
        @Suppress("DEPRECATION")
        audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        return runCatching {
            player = MediaPlayer().also { media ->
                media.setDataSource(path)
                val safeVolume = volume.coerceIn(0f, 1f)
                media.setVolume(safeVolume, safeVolume)
                media.setOnCompletionListener {
                    it.release()
                    player = null
                    @Suppress("DEPRECATION")
                    audioManager.abandonAudioFocus(null)
                    CometAudioFocusBus.setSpeechActive(false)
                }
                media.setOnErrorListener { failed, _, _ ->
                    failed.release()
                    player = null
                    @Suppress("DEPRECATION")
                    audioManager.abandonAudioFocus(null)
                    CometAudioFocusBus.setSpeechActive(false)
                    handler.post(fallback)
                    true
                }
                media.prepare()
                media.start()
            }
        }.onFailure {
            player?.release()
            player = null
            CometAudioFocusBus.setSpeechActive(false)
        }.isSuccess
    }

    private fun runNext() {
        if (closed || !initializationFinished || player != null || utteranceId != null) return
        val step = pending.removeFirstOrNull()
        if (step == null) {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
            CometAudioFocusBus.setSpeechActive(false)
            return
        }
        when (step) {
            is Step.Pause -> handler.postDelayed(::runNext, step.millis)
            is Step.Spoken -> {
                if (!ready) {
                    reportFailure()
                    runNext()
                    return
                }
                val id = "comet-${UUID.randomUUID()}"
                utteranceId = id
                val activeEngine = tts
                if (activeEngine == null) {
                    utteranceId = null
                    runNext()
                    return
                }
                val parameters = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f))
                }
                val result = activeEngine.speak(step.text, TextToSpeech.QUEUE_FLUSH, parameters, id)
                if (result == TextToSpeech.ERROR) {
                    utteranceId = null
                    reportFailure()
                    runNext()
                    return
                }
                // The listener clears this before asking for the next queued item.
                handler.postDelayed({
                    if (utteranceId == id && activeEngine.isSpeaking.not()) {
                        utteranceId = null
                        runNext()
                    }
                }, 120)
            }
            is Step.Phoneme -> {
                player = MediaPlayer.create(appContext, step.resource)?.also { media ->
                    val safeVolume = volume.coerceIn(0f, 1f)
                    media.setVolume(safeVolume, safeVolume)
                    media.setOnCompletionListener {
                        it.release()
                        player = null
                        runNext()
                    }
                    media.setOnErrorListener { failed, _, _ ->
                        failed.release()
                        player = null
                        reportFailure()
                        runNext()
                        true
                    }
                    media.start()
                }
                if (player == null) {
                    reportFailure()
                    runNext()
                }
            }
        }
    }

    private fun reportFailure() {
        if (failureReported) return
        failureReported = true
        onPlaybackFailure()
    }

    private fun examplePhrase(glyph: CometGlyph): String =
        if (glyph.character.lowercase() == "x") "is at the end of fox."
        else "is for ${glyph.exampleWord}."

    private fun phonemes(character: String): List<Int>? = when (character.lowercase()) {
        "a" -> listOf(R.raw.phoneme_v_trap)
        "b" -> listOf(R.raw.phoneme_c_b)
        "c", "k" -> listOf(R.raw.phoneme_c_k)
        "d" -> listOf(R.raw.phoneme_c_d)
        "e" -> listOf(R.raw.phoneme_v_dress)
        "f" -> listOf(R.raw.phoneme_c_f)
        "g" -> listOf(R.raw.phoneme_c_g)
        "h" -> listOf(R.raw.phoneme_c_h)
        "i" -> listOf(R.raw.phoneme_v_kit)
        "j" -> listOf(R.raw.phoneme_c_dzh)
        "l" -> listOf(R.raw.phoneme_c_l)
        "m" -> listOf(R.raw.phoneme_c_m)
        "n" -> listOf(R.raw.phoneme_c_n)
        "o" -> listOf(R.raw.phoneme_v_lot)
        "p" -> listOf(R.raw.phoneme_c_p)
        "q" -> listOf(R.raw.phoneme_c_k, R.raw.phoneme_c_w)
        "r" -> listOf(R.raw.phoneme_c_r)
        "s" -> listOf(R.raw.phoneme_c_s)
        "t" -> listOf(R.raw.phoneme_c_t)
        "u" -> listOf(R.raw.phoneme_v_strut)
        "v" -> listOf(R.raw.phoneme_c_v)
        "w" -> listOf(R.raw.phoneme_c_w)
        "x" -> listOf(R.raw.phoneme_c_k, R.raw.phoneme_c_s)
        "y" -> listOf(R.raw.phoneme_c_yod)
        "z" -> listOf(R.raw.phoneme_c_z)
        else -> null
    }
}
