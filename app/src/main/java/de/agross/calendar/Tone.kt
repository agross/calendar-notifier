package de.agross.calendar

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

internal fun Profile.volumeForPlay(index: Int): Float {
    val maximum = volume / 100f
    if (!increasingVolume || plays <= 1 || index >= plays - 1) return maximum
    return maximum * (0.2f + 0.8f * index / (plays - 1))
}

// One main-thread player per alert or preview. Only this player's gain changes.
internal class TonePlayer(
    private val context: Context,
    private val profile: Profile,
    private val active: () -> Boolean = { true },
    private val finished: (Boolean) -> Unit = {}
) {
    private val handler = Handler(Looper.getMainLooper())
    private var sound: MediaPlayer? = null
    private var playIndex = 0

    fun play() {
        playIndex = 0
        runCatching {
            val uri = if (profile.tone == "default") Settings.System.DEFAULT_NOTIFICATION_URI else Uri.parse(profile.tone)
            val player = MediaPlayer()
            sound = player
            player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build())
            player.setOnErrorListener { _, _, _ -> finish(false); true }
            player.setOnPreparedListener { start() }
            player.setOnCompletionListener {
                if (++playIndex < profile.plays) handler.postDelayed({ start() }, profile.pause * 1000L)
                else finish(true)
            }
            player.setDataSource(context, uri)
            player.prepareAsync()
        }.onFailure(::failed)
    }

    private fun start() {
        val player = sound ?: return
        if (!active()) return stop()
        runCatching {
            val level = profile.volumeForPlay(playIndex)
            player.setVolume(level, level)
            player.start()
        }.onFailure(::failed)
    }

    private fun failed(error: Throwable) {
        Log.w("Calendar", "Playing ringtone", error)
        finish(false)
    }

    private fun finish(success: Boolean) {
        stop()
        finished(success)
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        sound?.release()
        sound = null
    }
}

@Composable
internal fun TonePreview(profile: Profile) {
    val context = LocalContext.current
    var preview by remember { mutableStateOf<TonePlayer?>(null) }
    var failed by remember(profile.tone) { mutableStateOf(false) }
    fun stop() {
        preview?.stop()
        preview = null
    }
    LifecycleResumeEffect(profile) {
        onPauseOrDispose { stop() }
    }
    val effects = previewEffects(profile)
    val audible = profile.tone.isNotEmpty() && profile.volume > 0
    val active = preview != null || effects.active
    Action(if (active) "Stop preview" else "Preview alert", audible || effects.available) {
        if (active) {
            effects.stop()
            stop()
        } else {
            failed = false
            effects.start(context)
            if (!audible) return@Action
            val player = TonePlayer(context, profile) { success ->
                preview = null
                failed = !success
            }
            preview = player
            player.play()
        }
    }
    if (failed) Hint("Couldn’t play this ringtone. Choose another tone and try again.")
}
