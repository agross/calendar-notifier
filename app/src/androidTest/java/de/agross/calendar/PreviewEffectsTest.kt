package de.agross.calendar

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.NotificationManager
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PreviewEffectsTest {
    @get:Rule val grants = GrantPermissionRule.grant(POST_NOTIFICATIONS)

    @Test fun previewUsesTouchFeedbackWhileRemindersUseNotificationPolicy() {
        assertEquals(android.os.VibrationAttributes.USAGE_TOUCH, vibrationAttributes(preview = true).usage)
        assertEquals(android.os.VibrationAttributes.USAGE_NOTIFICATION, vibrationAttributes(preview = false).usage)
    }

    @Test fun vibrationMatchesAlertPatterns() {
        assertNull(vibrationPattern("Off"))
        assertArrayEquals(longArrayOf(0, 300), vibrationPattern("Short"))
        assertArrayEquals(longArrayOf(0, 200, 150, 200), vibrationPattern("Double"))
    }

    @Test fun silentPreviewUsesSelectedLightAndCleansUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = context.getSystemService(NotificationManager::class.java)
        fun preview() = manager.activeNotifications.firstOrNull { it.id == 7001 }
        fun awaitPreview(present: Boolean) {
            repeat(30) {
                if ((preview() != null) == present) return
                Thread.sleep(40)
            }
            fail("Expected LED preview present: $present")
        }
        for ((setting, color) in listOf("Green" to Color.GREEN, "Violet" to Color.MAGENTA, "Off" to null)) {
            val effects = PreviewEffects(context, Profile(volume = 0, vibration = "Off", led = setting))
            try {
                effects.start(context)
                assertEquals(color != null, effects.active)
                awaitPreview(color != null)
                if (color != null) {
                    val notification = requireNotNull(preview()).notification
                    assertEquals("alerts-$setting", notification.channelId)
                    assertEquals(color, manager.getNotificationChannel(notification.channelId).lightColor)
                    assertEquals(3000L, notification.timeoutAfter)
                }
            } finally {
                effects.stop()
            }
            awaitPreview(false)
        }
    }
}
