package com.maxpuzzles.fire.ui

import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import com.maxpuzzles.fire.audio.CometAudioFocusBus

/** Plays the same one-shot victory track shipped by the iOS Circuit Challenge summary. */
@Composable
fun VictoryMusic(enabled: Boolean, volume: Float) {
    val context = LocalContext.current
    DisposableEffect(enabled, volume) {
        if (!enabled) {
            onDispose { }
        } else {
            val player = MediaPlayer()
            val prepared = runCatching {
                context.assets.openFd("victory_music.m4a").use { descriptor ->
                    player.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
                }
                player.isLooping = false
                val safeVolume = volume.coerceIn(0f, 1f)
                player.setVolume(safeVolume, safeVolume)
                player.setOnCompletionListener {
                    it.release()
                    CometAudioFocusBus.setSpeechActive(false)
                }
                player.prepare()
                CometAudioFocusBus.setSpeechActive(true)
                player.start()
            }.isSuccess

            onDispose {
                if (prepared) runCatching { player.stop() }
                runCatching { player.release() }
                CometAudioFocusBus.setSpeechActive(false)
            }
        }
    }
}
