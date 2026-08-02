package com.maxpuzzles.fire.ui

import android.media.AudioManager
import android.media.ToneGenerator
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

class GameFeedback internal constructor(
    private val tones: ToneGenerator,
    private val view: View,
) {
    var enabled: Boolean = true

    fun correct() {
        if (enabled) tones.startTone(ToneGenerator.TONE_PROP_ACK, 90)
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    fun incorrect() {
        if (enabled) tones.startTone(ToneGenerator.TONE_PROP_NACK, 120)
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    fun complete() {
        if (enabled) tones.startTone(ToneGenerator.TONE_PROP_BEEP2, 180)
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    internal fun release() = tones.release()
}

@Composable
fun rememberGameFeedback(enabled: Boolean, volume: Float = 0.55f): GameFeedback {
    val toneVolume = (volume.coerceIn(0f, 1f) * 100).toInt()
    val view = LocalView.current
    val feedback = remember(toneVolume, view) {
        GameFeedback(ToneGenerator(AudioManager.STREAM_MUSIC, toneVolume), view)
    }
    feedback.enabled = enabled
    DisposableEffect(feedback) {
        onDispose { feedback.release() }
    }
    return feedback
}
