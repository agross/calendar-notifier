package de.agross.calendar

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    private fun readable(text: Color, surface: Color) {
        val a = text.luminance() + 0.05f
        val b = surface.luminance() + 0.05f
        assertTrue("$text on $surface", maxOf(a, b) / minOf(a, b) >= 4.5f)
    }

    @Test fun actionLabelsStayReadableInEveryTheme() {
        for (palette in ActionPalette.entries) {
            for (surface in listOf(Color.White, Color.Black)) {
                val colors = palette.forSurface(surface)
                readable(colors.ink, colors.fill)
                readable(if (colors.outline == null) colors.fill else colors.ink, surface)
            }
        }
    }

    @Test fun onlyBeforeStartPresetsUseAmber() {
        assertTrue(AlertChoice(-1).palette == ActionPalette.BeforeStart)
        assertTrue(AlertChoice(-60).palette == ActionPalette.BeforeStart)
        assertTrue(AlertChoice(5).palette == ActionPalette.Delay)
        assertTrue(AlertChoice(AlertKind.SNOOZE).palette == ActionPalette.Delay)
    }
}
