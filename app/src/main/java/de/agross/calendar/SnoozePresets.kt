package de.agross.calendar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@JvmInline
value class SnoozePreset(val minutes: Int) {
    val label: String get() {
        val amount = kotlin.math.abs(minutes.toLong())
        val duration = when (amount) {
            1L -> "1 minute"
            60L -> "1 hour"
            1440L -> "1 day"
            else -> "$amount minutes"
        }
        return if (minutes < 0) "$duration before start" else "In $duration"
    }

    fun target(event: Event, now: Long, profile: Profile): Long? {
        if (minutes == 0 || (minutes < 0 && now >= event.start)) return null
        val time = (if (minutes < 0) event.start else now) + minutes * MIN
        val minute = time / MIN * MIN
        return minute.takeIf { it > now && !profile.ended(event, it) }
    }
}

@Composable
internal fun MinuteField(input: String, edit: (String) -> Unit) {
    val value = input.toIntOrNull()?.takeIf { it != 0 }
    OutlinedTextField(input, { edit(it.trim().replace('−', '-')) },
        modifier = Modifier.fillMaxWidth(), label = { Text("Minutes") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        trailingIcon = {
            TextButton({ edit(if (input.startsWith('-')) input.drop(1) else "-" + input.removePrefix("+")) }) { Text("+/−") }
        },
        supportingText = { Text(when {
            value != null -> SnoozePreset(value).label
            input in listOf("", "-", "+") -> "5 for in 5 minutes, -10 for 10 minutes before start"
            else -> "Enter a nonzero whole number."
        }) },
        isError = value == null && input !in listOf("", "-", "+"))
}

@Composable
internal fun AlertActionEditor(initial: List<AlertChoice>, save: (List<AlertChoice>) -> Unit) {
    var actions by remember { mutableStateOf(initial) }
    var editing by remember { mutableStateOf<Int?>(null) }
    Hint("Drag the handle to reorder, swipe left or right to remove, or tap to edit. Notifications show the first three available actions. Open the alert for the full list.")
    var preview by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ editing = actions.size }, Modifier.weight(1f)) { Text("Add action") }
        OutlinedButton({ preview = true }, Modifier.weight(1f)) { Text("Preview") }
    }
    if (preview) ActionPreview(actions) { preview = false }
    if (actions.isNotEmpty()) Group {
        ActionRows(actions, edit = { editing = it }, update = { actions = it })
    }
    if (actions.none { it.kind != AlertKind.TIME }) Hint("Dismiss is available if no configured action applies.")
    Action("Save changes") { save(actions) }
    editing?.let { index ->
        val original = actions.getOrNull(index)
        var kind by remember(index) { mutableStateOf(original?.kind ?: AlertKind.TIME) }
        var input by remember(index) { mutableStateOf(original?.minutes?.takeIf { it != 0 }?.toString().orEmpty()) }
        var width by remember(index) { mutableStateOf(original?.width ?: ActionWidth.AUTO) }
        val choice = if (kind == AlertKind.TIME) {
            input.toIntOrNull()?.takeIf { it != 0 }?.let { AlertChoice(kind, it, width) }
        } else AlertChoice(kind, width = width)
        val duplicate = choice != null && choice.identity != original?.identity && actions.any { it.identity == choice.identity }
        val valid = choice != null && !duplicate
        fun replace(position: Int, value: AlertChoice?) {
            actions = actions.toMutableList().apply {
                if (original != null) removeAt(index)
                if (value != null) add(position, value)
            }
            editing = null
        }
        AlertDialog(onDismissRequest = { editing = null },
            title = { Text(if (original == null) "Add action" else "Edit action") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice("Action", kind, AlertKind.entries, { it.title }) { kind = it }
                    when (kind) {
                        AlertKind.TIME -> MinuteField(input) { input = it }
                        AlertKind.SNOOZE -> Text("Choose a saved delay when the alert rings.")
                        AlertKind.CUSTOM -> Text("Enter a one-time delay or a return date and time for this alert.")
                        else -> Unit
                    }
                    Choice("Width", width, ActionWidth.entries, { it.label }) { width = it }
                    if (duplicate) Text("This action already exists.", color = MaterialTheme.colorScheme.error)
                    if (original != null) {
                        Row {
                            TextButton({ replace(index - 1, choice) }, enabled = index > 0 && valid) { Text("Move up") }
                            TextButton({ replace(index + 1, choice) }, enabled = index < actions.lastIndex && valid) { Text("Move down") }
                        }
                        TextButton({ replace(index, null) }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                    }
                }
            },
            confirmButton = {
                TextButton({ replace(index, choice) }, enabled = valid) { Text(if (original == null) "Add" else "Apply") }
            },
            dismissButton = { TextButton({ editing = null }) { Text("Cancel") } })
    }
}
