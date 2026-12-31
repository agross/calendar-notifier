package de.agross.calendar

import android.net.NetworkCapabilities
import android.app.job.JobScheduler
import android.content.ComponentName
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class UpdateDeviceTest {
    @get:org.junit.Rule val grants = androidx.test.rule.GrantPermissionRule.grant(android.Manifest.permission.POST_NOTIFICATIONS)

    @Test fun updateNotificationShowsVersionAndClearsWhenCurrent() {
        val manager = app.getSystemService(android.app.NotificationManager::class.java)
        fun posted() = manager.activeNotifications.map { it.notification }.filter { it.channelId == "app-updates" }
        fun awaitState(visible: Boolean) {
            repeat(100) {
                if (posted().isNotEmpty() == visible) return
                Thread.sleep(25)
            }
            fail("Expected update notification visibility $visible")
        }
        try {
            app.showUpdateNotification("0.100.0")
            awaitState(true)
            val notification = posted().single()
            assertEquals("Calendar Notifier 0.100.0 available", notification.extras.getString(android.app.Notification.EXTRA_TITLE))
            assertTrue(notification.contentIntent.isActivity)
            assertTrue(notification.flags and android.app.Notification.FLAG_AUTO_CANCEL != 0)
        } finally {
            app.showUpdateNotification(null)
        }
        awaitState(false)
    }

    private val app = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun launchRegistersOnePersistentNetworkJob() {
        val jobs = app.getSystemService(JobScheduler::class.java)
        val component = ComponentName(app, UpdateJob::class.java)
        fun scheduled() = jobs.allPendingJobs.filter { it.service == component }
        ActivityScenario.launch(MainActivity::class.java).use { activity ->
            val deadline = android.os.SystemClock.elapsedRealtime() + 10000
            while (scheduled().isEmpty() && android.os.SystemClock.elapsedRealtime() < deadline) {
                Thread.sleep(100)
            }
            val job = scheduled().single()
            assertTrue(job.isPersisted)
            assertTrue(job.isPeriodic)
            assertEquals(86400000L, job.intervalMillis)
            assertTrue(job.requiredNetwork!!.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            activity.recreate()
            assertEquals(job.id, scheduled().single().id)
        }
    }

    @Test fun platformReadsSigningIdentityFromTheRealDebugApk() {
        val installed = app.installedIdentity()
        assertTrue(installed.signers.isNotEmpty())
        assertEquals(installed, app.archiveIdentity(File(app.applicationInfo.sourceDir)))
        val invalid = File.createTempFile("invalid", ".apk", app.cacheDir)
        try {
            invalid.writeText("not a package")
            assertNull(app.archiveIdentity(invalid))
        } finally {
            invalid.delete()
        }
    }
}
