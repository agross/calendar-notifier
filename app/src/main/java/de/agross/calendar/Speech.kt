package de.agross.calendar

import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

internal fun TextToSpeech.speakAlert(text: String, volume: Int, id: String): Int {
    setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build())
    val args = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume / 100f) }
    return speak(text, TextToSpeech.QUEUE_FLUSH, args, id)
}

@Composable
internal fun SpeechPreview(profile: Profile) {
    val now = remember { System.currentTimeMillis() }
    val event = remember { Event("example", "", "Work", "Design review", now + 10 * MIN, now + 70 * MIN) }
    val first = profile.speak(event, 0, now)
    val repeat = profile.speak(event, 1, now + 50 * MIN)
    var playing by remember(profile) { mutableStateOf<Int?>(null) }
    var failed by remember(profile) { mutableStateOf(false) }
    val context = LocalContext.current.applicationContext

    LifecycleResumeEffect(profile) { onPauseOrDispose { playing = null } }
    playing?.let { index ->
        DisposableEffect(index, profile) {
            val main = Handler(Looper.getMainLooper())
            var disposed = false
            fun finish(success: Boolean) {
                main.post {
                    if (!disposed) {
                        failed = !success
                        playing = null
                    }
                }
            }
            val listener = object : UtteranceProgressListener() {
                override fun onStart(id: String) = Unit
                override fun onDone(id: String) = finish(true)
                @Deprecated("Required by UtteranceProgressListener")
                override fun onError(id: String) = finish(false)
                override fun onStop(id: String, interrupted: Boolean) = finish(true)
            }
            lateinit var voice: TextToSpeech
            voice = TextToSpeech(context) { status ->
                // Initialization can fail synchronously, before the constructor returns.
                main.post {
                    if (disposed) return@post
                    val text = if (index == 0) first else repeat
                    if (status != TextToSpeech.SUCCESS ||
                        voice.setOnUtteranceProgressListener(listener) != TextToSpeech.SUCCESS ||
                        voice.speakAlert(text, profile.volume, "preview-$index") != TextToSpeech.SUCCESS
                    ) finish(false)
                }
            }
            onDispose {
                disposed = true
                voice.stop()
                voice.shutdown()
            }
        }
    }

    val effects = previewEffects(profile)
    var selected by remember(profile) { mutableIntStateOf(0) }
    Caption("Sample event · ${event.title} · ${event.calendar}")
    Group {
        listOf(first, repeat).forEachIndexed { index, text ->
            val label = if (index == 0) "First alert" else "Repeat alert"
            Line(label, detail = text)
            val active = playing == index || (effects.active && selected == index)
            val audible = profile.volume > 0 && text.isNotBlank()
            Action(if (active) "Stop preview" else "Preview ${label.lowercase()}", audible || effects.available) {
                failed = false
                effects.stop()
                playing = if (!active && audible) index else null
                if (!active) {
                    selected = index
                    effects.start(context)
                }
            }
        }
    }
    if (failed) Hint("Couldn’t play speech. Check your Android text-to-speech settings and voice data.")
}
