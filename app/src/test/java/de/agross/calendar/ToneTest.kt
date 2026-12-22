package de.agross.calendar

import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class ToneTest {
    @Test fun existingProfilesKeepFixedVolume() {
        val profile = Json.decodeFromString<Profile>("""{"volume":42}""")
        assertFalse(profile.increasingVolume)
        assertEquals(0.42f, profile.volumeForPlay(0), 0.0001f)
        assertEquals(42, profile.volume)
    }

    @Test fun fivePlaysStepUpToSelectedMaximumAfterSaving() {
        val profile = Profile(increasingVolume = true, plays = 5, volume = 65)
        val saved = Json.encodeToString(Profile.serializer(), profile)
        val restored = Json.decodeFromString<Profile>(saved)
        assertArrayEquals(floatArrayOf(.13f, .26f, .39f, .52f, .65f),
            FloatArray(5) { restored.volumeForPlay(it) }, .0001f)
    }

    @Test fun singleAndFixedPlaysUseSelectedVolume() {
        val profile = Profile(increasingVolume = true, volume = 80)
        assertEquals(.8f, profile.volumeForPlay(0), .0001f)
        val fixed = profile.copy(increasingVolume = false, plays = 5)
        repeat(5) { assertEquals(.8f, fixed.volumeForPlay(it), .0001f) }
    }

    @Test fun everySequenceStartsQuietlyAndEndsAtMaximum() {
        for (count in 2..5) {
            val profile = Profile(increasingVolume = true, plays = count, volume = 100)
            assertEquals(.2f, profile.volumeForPlay(0), .0001f)
            assertEquals(1f, profile.volumeForPlay(count - 1), .0001f)
            for (i in 1 until count) assertTrue(profile.volumeForPlay(i) > profile.volumeForPlay(i - 1))
        }
    }
}
