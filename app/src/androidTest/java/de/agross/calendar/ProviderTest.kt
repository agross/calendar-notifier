package de.agross.calendar

import android.Manifest.permission.*
import android.app.NotificationManager
import android.content.ContentUris
import android.content.ContentValues
import android.provider.CalendarContract.*
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.util.UUID

class ProviderTest {
    @get:Rule val grants = GrantPermissionRule.grant(READ_CALENDAR, WRITE_CALENDAR, POST_NOTIFICATIONS)
    private val app get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Notifier

    private fun withCalendar(test: (Long) -> Unit) {
        val cr = app.contentResolver
        val account = "test-${UUID.randomUUID()}"
        val calendars = Calendars.CONTENT_URI.buildUpon().appendQueryParameter("caller_is_syncadapter", "true")
            .appendQueryParameter(Calendars.ACCOUNT_NAME,account).appendQueryParameter(Calendars.ACCOUNT_TYPE,"LOCAL").build()
        val calendar = requireNotNull(cr.insert(calendars, ContentValues().apply {
            put(Calendars.ACCOUNT_NAME,account); put(Calendars.ACCOUNT_TYPE,"LOCAL")
            put(Calendars.NAME,account); put(Calendars.CALENDAR_DISPLAY_NAME,account)
            put(Calendars.OWNER_ACCOUNT,account); put(Calendars.VISIBLE,1); put(Calendars.SYNC_EVENTS,1)
            put(Calendars.CALENDAR_ACCESS_LEVEL,Calendars.CAL_ACCESS_OWNER)
        }))
        val id = ContentUris.parseId(calendar)
        try {
            test(id)
        } finally {
            cr.delete(ContentUris.withAppendedId(calendars,id),null,null)
        }
    }

    @Test fun calendarColorsFollowProviderChangesById() = withCalendar { first ->
        withCalendar { second ->
            fun setColor(id: Long, color: Int) {
                val values = ContentValues().apply { put(Calendars.CALENDAR_COLOR, color) }
                app.contentResolver.update(ContentUris.withAppendedId(Calendars.CONTENT_URI,id),values,null,null)
            }
            fun colors() = app.loadEvents(State(),System.currentTimeMillis()).colors
            setColor(first, android.graphics.Color.RED)
            setColor(second, android.graphics.Color.BLUE)
            val initial = colors()
            assertEquals(android.graphics.Color.RED, initial[first.toString()])
            assertEquals(android.graphics.Color.BLUE, initial[second.toString()])
            setColor(first, android.graphics.Color.GREEN)
            assertEquals(android.graphics.Color.GREEN, colors()[first.toString()])
        }
    }

    @Test fun onlyEntriesWithActualReminderRowsAreEligible() = withCalendar { id ->
            val cr = app.contentResolver
            val now = System.currentTimeMillis()
            val start = (now/DAY+1)*DAY
            for(day in listOf(false,true)) {
                val event = requireNotNull(cr.insert(Events.CONTENT_URI,ContentValues().apply {
                    put(Events.CALENDAR_ID,id); put(Events.TITLE,"Provider test")
                    put(Events.DTSTART,start); put(Events.DTEND,start+if(day) DAY else 60*MIN)
                    put(Events.ALL_DAY,if(day) 1 else 0); put(Events.EVENT_TIMEZONE,"UTC")
                }))
                val eventId = ContentUris.parseId(event)
                fun read() = app.loadEvents(State(),now).events.single { it.id=="device:$eventId" }
                val profile = Profile(custom=true)
                assertTrue(read().targets(profile).isEmpty())
                val reminder = requireNotNull(cr.insert(Reminders.CONTENT_URI, ContentValues().apply {
                    put(Reminders.EVENT_ID,eventId); put(Reminders.METHOD,Reminders.METHOD_ALERT); put(Reminders.MINUTES,10)
                }))
                assertEquals(if(day) 2 else 1,read().targets(profile).size)
                cr.delete(reminder,null,null)
                assertTrue(read().targets(profile).isEmpty())
            }
    }

    @Test fun reminderPostsAndDismissalClearsNotification() = withCalendar { id ->
        val nm = app.getSystemService(NotificationManager::class.java)
        val cr = app.contentResolver
        val now = System.currentTimeMillis()/MIN*MIN
        val event = requireNotNull(cr.insert(Events.CONTENT_URI,ContentValues().apply {
            put(Events.CALENDAR_ID,id); put(Events.TITLE,"Notification test")
            put(Events.DTSTART,now+10*MIN); put(Events.DTEND,now+20*MIN)
            put(Events.EVENT_TIMEZONE,"UTC")
        }))
        val eventId = ContentUris.parseId(event)
        val key = "device:$eventId:${now+10*MIN}:${now+20*MIN}:$now"
        fun awaitPosted(expected:Boolean) {
            repeat(40) {
                if(nm.activeNotifications.any { it.tag==key } == expected) return
                Thread.sleep(50)
            }
            fail("Expected notification present: $expected")
        }
        try {
            requireNotNull(cr.insert(Reminders.CONTENT_URI,ContentValues().apply {
                put(Reminders.EVENT_ID,eventId); put(Reminders.METHOD,Reminders.METHOD_ALERT); put(Reminders.MINUTES,10)
            }))
            app.refresh("Test", now)
            awaitPosted(true)
            val notification = nm.activeNotifications.single { it.tag==key }.notification
            assertNotNull(notification.contentIntent)
            if (!nm.canUseFullScreenIntent()) assertNull(notification.fullScreenIntent)
            assertEquals(listOf("Snooze","Dismiss","Silence"),notification.actions.map { it.title.toString() })
            notification.actions[1].actionIntent.send()
            awaitPosted(false)
        } finally {
            nm.cancel(key, 1)
        }
    }
}
