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

    @Test fun textAndControlsStayReadable() {
        for (palette in listOf(lightPalette, darkPalette)) with(palette) {
            readable(onBackground, background)
            readable(onPrimary, primary)
            readable(primary, primaryContainer)
            readable(onSecondaryContainer, secondaryContainer)
            readable(primary, surfaceContainerHigh)
            readable(primary, surfaceContainerHighest)
            for (panel in listOf(surface, surfaceContainer)) {
                readable(onSurface, panel)
                readable(onSurfaceVariant, panel)
                readable(primary, panel)
            }
        }
    }

    @Test fun nightModeKeepsAllLargeSurfacesDark() {
        with(darkPalette) {
            for (panel in listOf(background, surface, primaryContainer, surfaceContainer,
                    surfaceContainerHigh, surfaceContainerHighest, secondaryContainer)) {
                assertTrue("Bright night surface $panel", panel.luminance() < 0.1f)
            }
        }
    }
}
