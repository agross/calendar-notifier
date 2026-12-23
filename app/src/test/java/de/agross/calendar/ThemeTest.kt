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
        for (palette in ActionPalette.entries) readable(palette.ink, palette.fill)
    }
}
