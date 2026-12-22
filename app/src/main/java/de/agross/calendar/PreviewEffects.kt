package de.agross.calendar

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay

internal fun vibrationPattern(setting: String): LongArray? = when (setting) {
    "Short" -> longArrayOf(0, 300)
    "Double" -> longArrayOf(0, 200, 150, 200)
    else -> null
}

// Preview taps use touch feedback, which Android controls separately from the ringer.
internal fun vibrationAttributes(preview: Boolean): VibrationAttributes =
    VibrationAttributes.createForUsage(
        if (preview) VibrationAttributes.USAGE_TOUCH else VibrationAttributes.USAGE_NOTIFICATION
    )

internal fun Vibrator.vibrateAlert(setting: String, preview: Boolean = false) {
    val pattern = vibrationPattern(setting) ?: return
    vibrate(VibrationEffect.createWaveform(pattern, -1), vibrationAttributes(preview))
}

internal fun ledColor(setting: String): Int? = when (setting) {
    "Green" -> android.graphics.Color.GREEN
    "Violet" -> android.graphics.Color.MAGENTA
    else -> null
}

internal fun NotificationManager.reminderChannel(setting: String): String {
    val id = "alerts-$setting"
    val channel = NotificationChannel(id, "Reminders · $setting", NotificationManager.IMPORTANCE_HIGH)
    channel.setSound(null, null)
    channel.enableVibration(false)
    val color = ledColor(setting)
    channel.enableLights(color != null)
    if (color != null) channel.lightColor = color
    createNotificationChannel(channel)
    return id
}

private const val LED_PREVIEW_ID = 7001
private const val LED_DURATION = 3000L

// Keep short sounds from cutting off the second pulse or hiding the LED immediately.
internal class PreviewEffects(context: Context, private val profile: Profile) {
    private val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val pattern = vibrationPattern(profile.vibration)
    val color = ledColor(profile.led)
    val available = color != null || pattern != null
    var started by mutableLongStateOf(0L)
        private set
    val active get() = started != 0L
    val duration = if (color != null) LED_DURATION else pattern?.sum() ?: 0L

    fun start(context: Context) {
        if (!available) return
        started = SystemClock.elapsedRealtime()
        vibrator.vibrateAlert(profile.vibration, preview = true)
        if (color != null && context.checkSelfPermission(POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            val notification = Notification.Builder(context, manager.reminderChannel(profile.led))
                .setSmallIcon(R.drawable.bell).setContentTitle("LED preview · ${profile.led}")
                .setTimeoutAfter(LED_DURATION).setLocalOnly(true).build()
            manager.notify(LED_PREVIEW_ID, notification)
        }
    }

    fun stop() {
        if (!active) return
        if (pattern != null && SystemClock.elapsedRealtime() - started < pattern.sum()) vibrator.cancel()
        if (color != null) manager.cancel(LED_PREVIEW_ID)
        started = 0L
    }
}

@Composable
internal fun previewEffects(profile: Profile): PreviewEffects {
    val context = LocalContext.current
    val effects = remember(profile, context) { PreviewEffects(context, profile) }
    LifecycleResumeEffect(effects) { onPauseOrDispose { effects.stop() } }
    if (effects.active) {
        LaunchedEffect(effects, effects.started) {
            delay(effects.duration)
            effects.stop()
        }
        effects.color?.let {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CalendarMark(Color(it))
                Text("LED preview · ${profile.led}")
            }
        }
    }
    return effects
}
