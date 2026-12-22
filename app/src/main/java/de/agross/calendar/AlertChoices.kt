package de.agross.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable

@Serializable
enum class AlertKind(val title: String) {
    SNOOZE("Snooze"), DISMISS("Dismiss"), COMPLETE(DISMISS_OCCURRENCE_LABEL),
    SILENCE("Silence"), TIME("Snooze by minutes"), CUSTOM("Custom")
}

@Serializable
data class AlertChoice(val kind: AlertKind, val minutes: Int = 0) {
    constructor(minutes: Int) : this(AlertKind.TIME, minutes)
    val label get() = if (kind == AlertKind.TIME) SnoozePreset(minutes).label else kind.title
    fun command(silent: Boolean) = when (kind) {
        AlertKind.SNOOZE -> "snooze"
        AlertKind.CUSTOM -> "custom"
        AlertKind.DISMISS -> "Dismiss"
        AlertKind.COMPLETE -> "Complete"
        AlertKind.SILENCE -> if (silent) "Unsilence" else "Silence"
        AlertKind.TIME -> "snooze:$minutes"
    }
    fun title(silent: Boolean) = if (kind == AlertKind.SILENCE && silent) "Unsilence" else label
}

internal val defaultAlertActions = listOf(
    AlertChoice(AlertKind.SNOOZE), AlertChoice(AlertKind.DISMISS), AlertChoice(AlertKind.SILENCE),
    AlertChoice(5), AlertChoice(10), AlertChoice(-10), AlertChoice(15), AlertChoice(30),
    AlertChoice(60), AlertChoice(1440), AlertChoice(AlertKind.CUSTOM), AlertChoice(AlertKind.COMPLETE)
)

internal fun Config.availableActions(event: Event, now: Long): List<AlertChoice> {
    val profile = profile(event.cal)
    return alertActions.filter { choice ->
        choice.kind != AlertKind.TIME || SnoozePreset(choice.minutes).target(event, now, profile) != null
    }.ifEmpty { listOf(AlertChoice(AlertKind.DISMISS)) }
}

internal fun Config.notificationActions(event: Event, now: Long) = availableActions(event, now).take(3)

// A notification can outlive a button's target even when no repeat is due.
internal fun AlertChoice.expiresAt(event: Event, profile: Profile): Long? {
    if (kind != AlertKind.TIME) return null
    if (minutes < 0) return event.start / MIN * MIN + minutes * MIN
    val firstBlockedMinute = when (profile.stop) {
        "Start" -> (event.start + MIN - 1) / MIN
        "End" -> event.end / MIN + 1
        else -> return null
    }
    return (firstBlockedMinute - minutes) * MIN
}

@Composable
internal fun currentMinute(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(MIN - System.currentTimeMillis() % MIN)
            now = System.currentTimeMillis()
        }
    }
    return now
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AlertChoices(app: Notifier, config: Config, alert: Alert, pick: (Boolean) -> Unit, close: () -> Unit = {}) {
    val choices = config.availableActions(alert.event, currentMinute())
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (choice in choices) {
            OutlinedButton(onClick = {
                when (choice.kind) {
                    AlertKind.SNOOZE -> pick(false)
                    AlertKind.CUSTOM -> pick(true)
                    else -> {
                        app.action(choice.command(alert.silent), alert.key)
                        close()
                    }
                }
            }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)) {
                Text(choice.title(alert.silent))
            }
        }
    }
}
