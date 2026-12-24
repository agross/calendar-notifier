package de.agross.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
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
enum class ActionWidth(val label: String) {
    AUTO("Auto"), THIRD("⅓"), HALF("½"), FULL("Full")
}

@Serializable
data class AlertChoice(val kind: AlertKind, val minutes: Int = 0, val width: ActionWidth = ActionWidth.AUTO) {
    val identity get() = kind to minutes
    val snoozeMinutes get() = when (kind) {
        AlertKind.SNOOZE -> 10
        AlertKind.TIME -> minutes
        else -> null
    }
    constructor(minutes: Int) : this(AlertKind.TIME, minutes)
    val label get() = if (kind == AlertKind.TIME) SnoozePreset(minutes).label else kind.title
    fun command(silent: Boolean) = when (kind) {
        AlertKind.SNOOZE, AlertKind.TIME -> "snooze:$snoozeMinutes"
        AlertKind.CUSTOM -> "custom"
        AlertKind.DISMISS -> "Dismiss"
        AlertKind.COMPLETE -> "Complete"
        AlertKind.SILENCE -> if (silent) "Unsilence" else "Silence"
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
        val delay = choice.snoozeMinutes ?: return@filter true
        SnoozePreset(delay).target(event, now, profile) != null
    }.ifEmpty { listOf(AlertChoice(AlertKind.DISMISS)) }
}

internal fun Config.notificationActions(event: Event, now: Long) = availableActions(event, now).take(3)

// A notification can outlive a button's target even when no repeat is due.
internal fun AlertChoice.expiresAt(event: Event, profile: Profile): Long? {
    val delay = snoozeMinutes ?: return null
    if (delay < 0) return event.start / MIN * MIN + delay * MIN
    val firstBlockedMinute = when (profile.stop) {
        "Start" -> (event.start + MIN - 1) / MIN
        "End" -> event.end / MIN + 1
        else -> return null
    }
    return (firstBlockedMinute - delay) * MIN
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

internal data class ActionColors(val fill: Color, val ink: Color, val outline: BorderStroke? = BorderStroke(1.dp, ink))

internal enum class ActionPalette(val light: ActionColors, val dark: ActionColors) {
    Delay(ActionColors(Color(0xFF9DE6B2), Color(0xFF073B20)),
        ActionColors(Color(0xFF104B30), Color(0xFFACF5C4))),
    BeforeStart(ActionColors(Color(0xFFFFCF68), Color(0xFF482900)),
        ActionColors(Color(0xFF583A00), Color(0xFFFFDC88))),
    Dismiss(ActionColors(Color(0xFFFFB4AB), Color(0xFF61070E)),
        ActionColors(Color(0xFF62232A), Color(0xFFFFD1CD))),
    Silence(ActionColors(Color(0xFFA7D2FF), Color(0xFF002F60)),
        ActionColors(Color(0xFF123F69), Color(0xFFCAE5FF))),
    Custom(ActionColors(Color.White, Color(0xFF344742)),
        ActionColors(Color(0xFF303638), Color(0xFFE2E9EA))),
    Complete(ActionColors(Color(0xFF801D2A), Color.White, null),
        ActionColors(Color(0xFFAC2434), Color.White));

    fun forSurface(surface: Color) = if (surface.luminance() < 0.5f) dark else light
}

internal val AlertChoice.palette get() = when (kind) {
    AlertKind.SNOOZE -> ActionPalette.Delay
    AlertKind.TIME -> if (minutes < 0) ActionPalette.BeforeStart else ActionPalette.Delay
    AlertKind.DISMISS -> ActionPalette.Dismiss
    AlertKind.SILENCE -> ActionPalette.Silence
    AlertKind.CUSTOM -> ActionPalette.Custom
    AlertKind.COMPLETE -> ActionPalette.Complete
}

internal fun AlertChoice.buttonTitle(silent: Boolean) = when (kind) {
    AlertKind.TIME -> label.replace(" minutes", " min").replace(" minute", " min")
    else -> title(silent)
}

@Composable
internal fun AlertChoices(app: Notifier, config: Config, alert: Alert, pick: () -> Unit, close: () -> Unit = {}) {
    val choices = config.availableActions(alert.event, currentMinute())
    ActionButtons(choices, alert.silent) { choice ->
        when (choice.kind) {
            AlertKind.CUSTOM -> pick()
            else -> {
                app.action(choice.command(alert.silent), alert.key)
                close()
            }
        }
    }
}

@Composable
internal fun ActionPreview(actions: List<AlertChoice>, close: () -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.padding(16.dp).widthIn(max = 560.dp), shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(16.dp)) {
                Text("Alert preview", style = MaterialTheme.typography.titleLarge)
                Text("Preview only. Actual alerts show applicable actions.",
                    Modifier.padding(vertical = 12.dp), style = MaterialTheme.typography.bodyMedium)
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    ActionButtons(actions.ifEmpty { listOf(AlertChoice(AlertKind.DISMISS)) }, silent = false, select = null)
                }
                TextButton(close, Modifier.align(Alignment.End)) { Text("Close") }
            }
        }
    }
}

@Composable
internal fun ActionButtons(choices: List<AlertChoice>, silent: Boolean, select: ((AlertChoice) -> Unit)?) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth.value / (96 * LocalDensity.current.fontScale)).toInt().coerceIn(1, 3)
        val gap = 16.dp
        val available = maxWidth + gap
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            for (row in actionRows(choices, columns)) {
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (choice in row) {
                        val size = when (choice.width) {
                            ActionWidth.AUTO -> Modifier.weight(1f)
                            ActionWidth.THIRD -> Modifier.width(available / 3 - gap)
                            ActionWidth.HALF -> Modifier.width(available / 2 - gap)
                            ActionWidth.FULL -> Modifier.fillMaxWidth()
                        }
                        val palette = choice.palette.forSurface(MaterialTheme.colorScheme.surface)
                        Button(onClick = { select?.invoke(choice) }, enabled = select != null,
                            modifier = size.fillMaxHeight().heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.fill, contentColor = palette.ink,
                                disabledContainerColor = palette.fill, disabledContentColor = palette.ink),
                            border = palette.outline,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)) {
                            Text(choice.buttonTitle(silent), fontSize = 13.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

// Six units represent both halves and thirds exactly. Auto buttons share leftover space in their row.
internal fun actionRows(choices: List<AlertChoice>, columns: Int): List<List<AlertChoice>> = buildList {
    var start = 0
    var used = 0
    choices.forEachIndexed { index, choice ->
        val units = when (choice.width) {
            ActionWidth.THIRD -> 2
            ActionWidth.HALF -> 3
            ActionWidth.FULL -> 6
            ActionWidth.AUTO -> when {
                choice.kind == AlertKind.COMPLETE || choice.kind == AlertKind.CUSTOM || choice.minutes < 0 -> 6
                else -> 6 / columns
            }
        }
        if (used + units > 6) {
            add(choices.subList(start, index))
            start = index
            used = 0
        }
        used += units
    }
    if (start < choices.size) add(choices.subList(start, choices.size))
}
