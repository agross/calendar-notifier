package de.agross.calendar

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class ActionWidthTest {
    private val third = AlertChoice(AlertKind.CUSTOM, width = ActionWidth.THIRD)
    private val half = AlertChoice(AlertKind.TIME, -10, ActionWidth.HALF)
    private val full = AlertChoice(AlertKind.DISMISS, width = ActionWidth.FULL)
    private val auto = AlertChoice(AlertKind.SILENCE)

    @Test fun mixedWidthsWrapWithoutReordering() {
        val actions = listOf(third, half, auto, full)
        assertEquals(listOf(listOf(third, half), listOf(auto), listOf(full)), actionRows(actions, 3))
        assertEquals(listOf(listOf(half, auto)), actionRows(listOf(half, auto), 2))
        assertEquals(listOf(listOf(half), listOf(auto)), actionRows(listOf(half, auto), 1))
    }

    @Test fun oldSettingsUseAutoAndNewBackupsRetainWidths() {
        val old = Json.decodeFromString<Backup>("""{"config":{"alertActions":[{"kind":"SILENCE"}]}}""")
        assertEquals(listOf(auto), old.validate().config.alertActions)
        val backup = Backup(Config(alertActions = listOf(third, half, full, auto)))
        assertEquals(backup, Json.decodeFromString<Backup>(Json.encodeToString(backup)).validate())
    }

    @Test fun widthDoesNotMakeAnActionUnique() {
        assertThrows(IllegalArgumentException::class.java) {
            Backup(Config(alertActions = listOf(half, AlertChoice(-10)))).validate()
        }
    }
}
