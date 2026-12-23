package de.agross.calendar

import android.Manifest.permission.*
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.*
import java.time.*

fun Context.allowed(name: String) = checkSelfPermission(name) == PackageManager.PERMISSION_GRANTED
val mandatory = listOf(READ_CALENDAR, POST_NOTIFICATIONS)

data class Feed(
    val events: List<Event>,
    val calendars: Map<String,String>,
    val colors: Map<String,Int> = emptyMap(),
    val sources: Map<String,String> = emptyMap()
) {
    val calendarSections by lazy {
        val order = java.text.Collator.getInstance().apply { strength = java.text.Collator.SECONDARY }
        calendars.entries.sortedWith(compareBy(order) { entry: Map.Entry<String, String> -> entry.value }.thenBy { it.key })
            .groupBy { sources[it.key] ?: "Device" }
            .entries.sortedWith(compareBy(order) { it.key })
    }
}

internal fun calendarSource(type: String?, account: String?): String {
    val name = account.orEmpty().trim()
    return when (type) {
        android.provider.CalendarContract.ACCOUNT_TYPE_LOCAL -> "Device"
        "com.google" -> "Google Calendar $name".trimEnd()
        else -> name.ifBlank { type.orEmpty().ifBlank { "Device" } }
    }
}

fun Context.loadEvents(state: State, now: Long): Feed {
    val events = linkedMapOf<String,Event>()
    val calendars = mutableMapOf<String, String>()
    val colors = mutableMapOf<String, Int>()
    val sources = mutableMapOf<String, String>()
    val from = minOf(now - 2*DAY, state.checked.takeIf { it > 0 } ?: now).coerceAtLeast(now - 30*DAY)
    val until = now + 33*DAY
    val ranges = mutableListOf(from until until)
    // Keep old, still-active occurrences in scope without scanning every intervening day.
    state.alerts.map { it.event.start }.distinct().filter { it !in from until until }
        .forEach { ranges.add(it-DAY until it+DAY) }
    if(allowed(READ_CALENDAR)) {
        val cr = contentResolver
        cr.query(Calendars.CONTENT_URI,arrayOf(Calendars._ID,Calendars.CALENDAR_DISPLAY_NAME,Calendars.CALENDAR_COLOR,
            Calendars.ACCOUNT_TYPE,Calendars.ACCOUNT_NAME),
            null,null,null)?.use { c ->
            while(c.moveToNext()) {
                val id = c.getString(0)
                calendars[id] = c.getString(1) ?: "Calendar"
                sources[id] = calendarSource(c.getString(3), c.getString(4))
                if (!c.isNull(2)) colors[id] = c.getInt(2) or 0xff000000.toInt()
            }
        } ?: error("Calendar list unavailable")
        val indices = arrayOf(Instances.EVENT_ID,Instances.CALENDAR_ID,Instances.TITLE,Instances.BEGIN,
            Instances.END,Instances.DESCRIPTION,Instances.EVENT_LOCATION,Instances.ALL_DAY,Instances.VISIBLE)
        val device = mutableListOf<Event>()
        for(range in ranges) {
            val builder = Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder,range.first)
            ContentUris.appendId(builder,range.last)
            cr.query(builder.build(),indices,"deleted=0 AND (eventStatus!=2 OR eventStatus IS NULL)",
                null,null)?.use { c ->
                while(c.moveToNext()) {
                    val allDay = c.getInt(7) != 0
                    fun time(i: Int): Long {
                        val t = c.getLong(i)
                        return if(allDay) Instant.ofEpochMilli(t).atZone(ZoneOffset.UTC).toLocalDate()
                            .atStartOfDay().ms() else t
                    }
                    val cal = c.getString(1)
                    device.add(Event("device:"+c.getString(0),cal,calendars[cal] ?: "Calendar",
                        c.getString(2).orEmpty().ifBlank { "Untitled event" },time(3),time(4),
                        c.getString(5).orEmpty(),c.getString(6).orEmpty(),allDay,visible=c.getInt(8)!=0))
                }
            } ?: error("Event list unavailable")
        }
        // HAS_ALARM may be stale. Require a real local reminder row for this event.
        val reminders = mutableMapOf<String,MutableList<Int>>()
        for(ids in device.map { it.id.substringAfter(':') }.distinct().chunked(400)) {
            cr.query(Reminders.CONTENT_URI,arrayOf(Reminders.EVENT_ID,Reminders.MINUTES),
                "event_id IN (${ids.joinToString { "?" }}) AND method IN (0,1)",ids.toTypedArray(),null)?.use { c ->
                while(c.moveToNext()) reminders.getOrPut("device:"+c.getString(0)) { mutableListOf() }
                    .add(c.getInt(1).coerceAtLeast(0))
            } ?: error("Reminder list unavailable")
        }
        for(e in device) events[e.key] = e.copy(offsets=reminders[e.id].orEmpty().distinct())
    }
    return Feed(events.values.sortedBy { it.start },calendars,colors,sources)
}
