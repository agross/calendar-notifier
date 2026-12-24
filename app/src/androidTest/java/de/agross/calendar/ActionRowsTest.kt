package de.agross.calendar

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.toPixelMap

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ActionRowsTest {
    @get:Rule val ui = createComposeRule()
    private val initial = listOf(AlertKind.SNOOZE, AlertKind.DISMISS, AlertKind.SILENCE, AlertKind.CUSTOM).map { AlertChoice(it) }
    private var saved = initial
    private var generation by mutableIntStateOf(0)

    private fun open() {
        ui.setContent {
            key(generation) {
                Column(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                    AlertActionEditor(saved) { saved = it }
                }
            }
        }
    }

    private fun handle(name: String) = ui.onNodeWithContentDescription("Move $name")
    private fun row(name: String) = ui.onNodeWithText(name)
    private fun y(name: String) = handle(name).fetchSemanticsNode().boundsInRoot.center.y
    private fun move(from: String, to: String, abort: Boolean = false) {
        val distance = y(to) - y(from)
        handle(from).performTouchInput {
            down(center)
            moveBy(Offset(0f, distance))
            if (abort) cancel() else up()
        }
    }
    private fun save() = row("Save changes").performScrollTo().performClick()

    @Test fun editorHandlesRetainActionColors() {
        val dark = androidx.compose.runtime.mutableStateOf(false)
        val choices = initial + AlertChoice(AlertKind.COMPLETE)
        ui.setContent {
            MaterialTheme(colorScheme = if (dark.value) darkColorScheme() else lightColorScheme()) {
                Column(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                    AlertActionEditor(choices) {}
                }
            }
        }
        for (night in listOf(false, true)) {
            ui.runOnIdle { dark.value = night }
            for (choice in choices) {
                val pixels = handle(choice.kind.title).performScrollTo().captureToImage().toPixelMap()
                val colors = if (night) choice.palette.dark else choice.palette.light
                assertEquals(choice.kind.title, colors.fill, pixels[pixels.width / 2, pixels.height / 5])
                assertTrue((0 until pixels.height).any { pixels[pixels.width / 2, it] == colors.ink })
            }
        }
    }

    @Test fun draftWidthAppearsInPreviewAndSurvivesSaving() {
        open()
        row("Snooze").performClick()
        row("Width").performClick()
        row("½").performClick()
        row("Apply").performClick()
        row("Preview").performClick()
        fun previewBounds(label: String) = ui.onNode(hasText(label) and hasAnyAncestor(isDialog()))
            .fetchSemanticsNode().boundsInRoot
        val snooze = previewBounds("Snooze")
        assertEquals(snooze.width, previewBounds("Dismiss").width, 1f)
        assertTrue(previewBounds("Silence").top > snooze.bottom)
        row("Close").performClick()
        assertEquals(initial, saved)
        save()
        assertEquals(initial.first().copy(width = ActionWidth.HALF), saved.first())
        ui.runOnIdle { generation++ }
        row("Snooze").performClick()
        ui.onNode(hasText("½") and hasAnyAncestor(isDialog())).assertExists()
    }

    @Test fun previewShowsDraftWithoutSavingOrRunningActions() {
        open()
        move("Custom", "Snooze")
        row("Dismiss").performTouchInput { swipeLeft() }
        row("Preview").performClick()
        fun previewButton(label: String) = ui.onNode(hasText(label) and hasAnyAncestor(isDialog()))
        previewButton("Dismiss").assertDoesNotExist()
        val custom = previewButton("Custom").assertIsNotEnabled().fetchSemanticsNode()
        val snooze = previewButton("Snooze").assertIsNotEnabled().fetchSemanticsNode()
        assertTrue(custom.boundsInRoot.bottom <= snooze.boundsInRoot.top)
        row("Close").performClick()
        assertTrue(y("Custom") < y("Snooze"))
        row("Dismiss").assertDoesNotExist()
        assertEquals(initial, saved)
    }

    @Test fun emptyDraftPreviewsFallbackWithoutAddingIt() {
        saved = emptyList()
        open()
        row("Preview").performClick()
        row("Dismiss").assertIsNotEnabled()
        row("Close").performClick()
        save()
        assertTrue(saved.isEmpty())
    }

    @Test fun reorderAndSwipeOnlyChangeDraftUntilSaved() {
        open()
        move("Custom", "Snooze")
        assertTrue(y("Custom") < y("Snooze"))
        move("Custom", "Silence")
        assertTrue(y("Silence") < y("Custom"))
        move("Custom", "Snooze")
        row("Dismiss").performTouchInput { swipeLeft() }
        row("Dismiss").assertDoesNotExist()
        row("Silence").performTouchInput { swipeRight() }
        row("Silence").assertDoesNotExist()
        assertEquals(initial, saved)
        save()
        assertEquals(listOf(initial.last(), initial.first()), saved)
        val event = Event("1", "2", "Calendar", "Meeting", 60000L, 120000L, "", "", false, emptyList(), true)
        assertEquals(saved, Config(alertActions = saved).notificationActions(event, 0L))
        ui.runOnIdle { generation++ }
        assertTrue(y("Custom") < y("Snooze"))
        row("Dismiss").assertDoesNotExist()
    }

    @Test fun canceledGesturesKeepDialogAndListIntact() {
        open()
        move("Custom", "Snooze", abort = true)
        row("Dismiss").performTouchInput { swipe(center, centerRight * 0.6f) }
        row("Silence").performTouchInput { down(center); moveBy(Offset(width * 0.45f, 0f)); cancel() }
        row("Edit action").assertDoesNotExist()
        save()
        assertEquals(initial, saved)
        row("Dismiss").performClick()
        row("Move up").performClick()
        assertTrue(y("Dismiss") < y("Snooze"))
        row("Dismiss").performClick()
        row("Move down").performClick()
        row("Dismiss").performClick()
        row("Remove").performClick()
        save()
        assertEquals(initial - initial[1], saved)
    }

    @Test fun longListScrollsAndDragReachesPastViewport() {
        saved = initial + (1..30).map { AlertChoice(it) }
        val original = saved
        open()
        val first = y("Snooze")
        row("Custom").performTouchInput { swipeUp() }
        ui.waitForIdle()
        assertTrue(y("Snooze") < first)
        row("Snooze").performScrollTo()
        val bottom = ui.onRoot().fetchSemanticsNode().boundsInRoot.bottom
        val distance = bottom - y("Snooze") - 8f
        handle("Snooze").performTouchInput { down(center); moveBy(Offset(0f, distance)) }
        ui.mainClock.advanceTimeBy(2500)
        handle("Snooze").performTouchInput { up() }
        save()
        assertTrue(saved.indexOf(initial.first()) > 10)
        assertEquals(original.drop(1), saved - initial.first())
    }
}
