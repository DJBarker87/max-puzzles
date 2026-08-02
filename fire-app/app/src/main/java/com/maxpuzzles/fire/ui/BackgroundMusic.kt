package com.maxpuzzles.fire.ui

import android.media.MediaPlayer
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.maxpuzzles.fire.audio.CometAudioFocusBus

@Composable
fun BackgroundMusic(@RawRes track: Int, enabled: Boolean, volume: Float = 0.2f) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(volume, activePlayer) {
        val safeVolume = volume.coerceIn(0f, 1f)
        activePlayer?.setVolume(safeVolume, safeVolume)
    }

    DisposableEffect(track, enabled, lifecycleOwner) {
        if (!enabled) {
            activePlayer = null
            onDispose { }
        } else {
            val player = MediaPlayer.create(context.applicationContext, track).apply {
                isLooping = true
                val safeVolume = volume.coerceIn(0f, 1f)
                setVolume(safeVolume, safeVolume)
            }
            activePlayer = player
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> if (!player.isPlaying) player.start()
                    Lifecycle.Event.ON_STOP -> if (player.isPlaying) player.pause()
                    else -> Unit
                }
            }
            val speechListener: (Boolean) -> Unit = { speechActive ->
                when {
                    speechActive && player.isPlaying -> player.pause()
                    !speechActive && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) && !player.isPlaying -> player.start()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) player.start()
            CometAudioFocusBus.addListener(speechListener)

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                CometAudioFocusBus.removeListener(speechListener)
                player.stop()
                player.release()
                if (activePlayer === player) activePlayer = null
            }
        }
    }
}
