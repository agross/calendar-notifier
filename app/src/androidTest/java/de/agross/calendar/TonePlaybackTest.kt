package de.agross.calendar

import android.media.AudioManager
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.*
import org.junit.Test

class TonePlaybackTest {
    @Test fun defaultTonePlaysOnceOrRepeatsWithoutChangingSystemVolume() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val audio = context.getSystemService(AudioManager::class.java)
        val volume = audio.getStreamVolume(AudioManager.STREAM_NOTIFICATION)
        for (increasing in listOf(false, true)) {
            val done = CountDownLatch(1)
            var completed = false
            val startTimes = mutableListOf<Long>()
            lateinit var player: TonePlayer
            instrumentation.runOnMainSync {
                val profile = Profile(increasingVolume = increasing, volume = 1, plays = if (increasing) 2 else 1, pause = 1)
                player = TonePlayer(context, profile, active = {
                    startTimes.add(android.os.SystemClock.elapsedRealtime())
                    true
                }) {
                    completed = it
                    done.countDown()
                }
                player.play()
            }
            try {
                assertTrue(done.await(30, TimeUnit.SECONDS))
                assertTrue(completed)
                assertEquals(if (increasing) 2 else 1, startTimes.size)
                if (increasing) assertTrue(startTimes[1] - startTimes[0] >= 1000L)
                assertEquals(volume, audio.getStreamVolume(AudioManager.STREAM_NOTIFICATION))
            } finally {
                instrumentation.runOnMainSync { player.stop() }
            }
        }
    }
}
