package de.agross.calendar

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.semantics.SemanticsProperties

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ActionButtonsTest {
    @get:Rule val ui = createComposeRule()

    private fun bounds(label: String) = ui.onNodeWithText(label).fetchSemanticsNode().boundsInRoot

    private fun checkFill(label: String, expected: Color) {
        val pixels = ui.onNodeWithText(label).captureToImage().toPixelMap()
        assertEquals(label, expected, pixels[pixels.width / 2, pixels.height / 5])
    }

    @Test fun actionsKeepTheirColorsInBothThemes() = checkActionColors {
        Box(Modifier.height(320.dp).verticalScroll(rememberScrollState())) {
            ActionButtons(defaultAlertActions, false) {}
        }
    }

    @Test fun previewKeepsActionColorsInBothThemes() = checkActionColors {
        ActionPreview(defaultAlertActions) {}
    }

    // Keep the same window attached while changing the palette.
    private fun checkActionColors(content: @androidx.compose.runtime.Composable () -> Unit) {
        val dark = androidx.compose.runtime.mutableStateOf(false)
        ui.setContent {
            val scheme = if (dark.value) androidx.compose.material3.darkColorScheme(primary = Color.Yellow)
                else androidx.compose.material3.lightColorScheme(primary = Color.Magenta)
            androidx.compose.material3.MaterialTheme(colorScheme = scheme, content = content)
        }
        for (night in listOf(false, true)) {
            ui.runOnIdle { dark.value = night }
            fun checkVisibleFill(label: String, expected: Color) {
                ui.onNodeWithText(label).performScrollTo().assertIsDisplayed()
                checkFill(label, expected)
            }
            fun colors(category: ActionPalette) = if (night) category.dark else category.light
            checkVisibleFill("Snooze", colors(ActionPalette.Delay).fill)
            checkVisibleFill("In 5 min", colors(ActionPalette.Delay).fill)
            checkVisibleFill("10 min before start", colors(ActionPalette.BeforeStart).fill)
            checkVisibleFill("Dismiss", colors(ActionPalette.Dismiss).fill)
            checkVisibleFill("Silence", colors(ActionPalette.Silence).fill)
            checkVisibleFill("Custom", colors(ActionPalette.Custom).fill)
            val custom = ui.onNodeWithText("Custom").captureToImage().toPixelMap()
            assertTrue((0 until custom.height / 5).any { custom[custom.width / 2, it] == colors(ActionPalette.Custom).ink })
            checkVisibleFill(DISMISS_OCCURRENCE_LABEL, colors(ActionPalette.Complete).fill)
        }
    }

    @Test fun categoriesAndShortLabelsPreserveTheSelectedAction() {
        var selected: AlertChoice? = null
        ui.setContent {
            Box(Modifier.width(310.dp)) {
                ActionButtons(defaultAlertActions, false) { selected = it }
            }
        }
        assertEquals(bounds("Snooze").top, bounds("Silence").top)
        checkFill("Snooze", Color(0xFF9DE6B2))
        checkFill("In 5 min", Color(0xFF9DE6B2))
        checkFill("10 min before start", Color(0xFFFFCF68))
        checkFill("Dismiss", Color(0xFFFFB4AB))
        checkFill("Silence", Color(0xFFA7D2FF))
        checkFill("Custom", Color.White)
        val custom = bounds("Custom")
        assertEquals(custom.top - bounds("In 1 day").bottom,
            bounds(DISMISS_OCCURRENCE_LABEL).top - custom.bottom, 1f)
        checkFill(DISMISS_OCCURRENCE_LABEL, Color(0xFF801D2A))
        ui.onNodeWithText("10 min before start").performClick()
        assertEquals(AlertChoice(-10), selected)
    }

    @Test fun bellYieldsToChoicesBeforeScrolling() {
        val height = androidx.compose.runtime.mutableStateOf(240.dp)
        ui.setContent {
            RingLayout(Modifier.width(310.dp).height(height.value)) {
                Box(Modifier.height(100.dp))
                ActionButtons(listOf(AlertChoice(AlertKind.CUSTOM), AlertChoice(AlertKind.DISMISS, width = ActionWidth.FULL)), false, null)
            }
        }
        fun scrollRange() = ui.onNode(hasScrollAction()).fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        assertEquals(0f, scrollRange().maxValue(), 0f)
        ui.runOnIdle { height.value = 140.dp }
        assertTrue(scrollRange().maxValue() > 0f)
        ui.onNodeWithText("Dismiss").performScrollTo()
        assertTrue(scrollRange().value() > 0f)
    }

    @Test fun fixedFractionsKeepTheirWidthEvenOnIncompleteRows() {
        val actions = listOf(AlertChoice(AlertKind.CUSTOM, width = ActionWidth.THIRD),
            AlertChoice(AlertKind.SILENCE, width = ActionWidth.HALF),
            AlertChoice(AlertKind.SNOOZE, width = ActionWidth.HALF),
            AlertChoice(AlertKind.DISMISS, width = ActionWidth.FULL))
        ui.setContent { Box(Modifier.width(310.dp)) { ActionButtons(actions, false, null) } }
        val third = bounds("Custom")
        val half = bounds("Silence")
        val full = bounds("Dismiss")
        val gap = half.left - third.right
        assertEquals(third.top, half.top)
        assertEquals(full.width, third.width * 3 + gap * 2, 2f)
        assertEquals(full.width, half.width * 2 + gap, 2f)
        assertEquals(half.width, bounds("Snooze").width, 1f)
        val expectedGap = with(ui.density) { 16.dp.toPx() }
        assertEquals(expectedGap, gap, 1f)
        assertEquals(expectedGap, bounds("Snooze").top - half.bottom, 1f)
        assertEquals(expectedGap, full.top - bounds("Snooze").bottom, 1f)
    }

    @Test fun largeTextKeepsReorderedActionsAndBlueUnsilence() {
        val order = listOf(AlertKind.SILENCE, AlertKind.CUSTOM, AlertKind.DISMISS, AlertKind.COMPLETE, AlertKind.SNOOZE)
        ui.setContent {
            val density = Density(LocalDensity.current.density, fontScale = 1.6f)
            CompositionLocalProvider(LocalDensity provides density) {
                Box(Modifier.width(260.dp)) {
                    ActionButtons(order.map { AlertChoice(it) }, true) {}
                }
            }
        }
        checkFill("Unsilence", Color(0xFFA7D2FF))
        val rows = listOf("Unsilence", "Custom", "Dismiss", DISMISS_OCCURRENCE_LABEL, "Snooze").map(::bounds)
        assertTrue(rows.zipWithNext().all { (first, next) -> first.bottom <= next.top })
    }
}
