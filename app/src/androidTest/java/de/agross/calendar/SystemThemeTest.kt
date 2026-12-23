package de.agross.calendar

import android.content.res.Configuration
import androidx.compose.material3.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SystemThemeTest {
    @get:Rule val ui = createComposeRule()

    @Test fun followsPlatformColorsInBothModes() {
        val dark = mutableStateOf(false)
        lateinit var actual: ColorScheme
        lateinit var expected: ColorScheme
        ui.setContent {
            val context = LocalContext.current
            expected = if (dark.value) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            val configuration = Configuration(LocalConfiguration.current).apply {
                val night = if (dark.value) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
            }
            CompositionLocalProvider(LocalConfiguration provides configuration) {
                CalendarTheme { actual = MaterialTheme.colorScheme }
            }
        }
        for (night in listOf(false, true)) {
            ui.runOnIdle { dark.value = night }
            ui.runOnIdle {
                assertEquals(expected.primary, actual.primary)
                assertEquals(expected.primaryContainer, actual.primaryContainer)
                assertEquals(expected.surface, actual.surface)
                with(actual) {
                    readable(onPrimary, primary)
                    readable(onPrimaryContainer, primaryContainer)
                    readable(onSecondaryContainer, secondaryContainer)
                    readable(onSurface, surfaceContainerHigh)
                    for (panel in listOf(surface, surfaceContainer)) {
                        readable(onSurface, panel)
                        readable(onSurfaceVariant, panel)
                        readable(primary, panel)
                    }
                    if (night) for (panel in listOf(surface, primaryContainer, surfaceContainer,
                            surfaceContainerHigh, surfaceContainerHighest, secondaryContainer)) {
                        assertTrue("Bright night surface $panel", panel.luminance() < 0.1f)
                    }
                }
            }
        }
    }

    private fun readable(text: Color, surface: Color) {
        val a = text.luminance() + 0.05f
        val b = surface.luminance() + 0.05f
        assertTrue("$text on $surface", maxOf(a, b) / minOf(a, b) >= 4.5f)
    }

    @Test fun onlyMissingCalendarColorsFollowTheAccent() {
        val feed = Feed(emptyList(), emptyMap(), mapOf("work" to android.graphics.Color.RED))
        val accent = mutableStateOf(Color.Blue)
        var assigned = Color.Unspecified
        var missing = Color.Unspecified
        ui.setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = accent.value)) {
                assigned = feed.calendarColor("work")
                missing = feed.calendarColor("personal")
            }
        }
        for (color in listOf(Color.Blue, Color.Magenta)) {
            ui.runOnIdle { accent.value = color }
            ui.runOnIdle {
                assertEquals(Color.Red, assigned)
                assertEquals(color, missing)
            }
        }
    }
}
