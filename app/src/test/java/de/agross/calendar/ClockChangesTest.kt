package de.agross.calendar

import java.time.Instant
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class ClockChangesTest {
    private val config = Config(Profile(interval = 2), alertActions = emptyList())

    @Test fun skippedAndRepeatedMinutesAcrossBothBerlinClockChanges() {
        val previous = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
            for (date in listOf("2026-03-29", "2026-10-25")) {
                val origin = Instant.parse("${date}T00:56:00Z").toEpochMilli()
                fun time(minute: Int) = origin + minute * MIN
                val event = Event("id", "cal", "Calendar", "Timed", time(10), time(20), offsets = listOf(7))
                replayModel("ClockChanges", 1, 26, 208) { op, sample, before, after ->
                    assertEquals("sample", op)
                    val alerts = if (before[1] == 3) emptyList() else
                        listOf(Alert(event, time(3), next = time(before[1]), count = 0))
                    val state = State(backup = Backup(config), checked = time(before[0]), alerts = alerts)
                    val pass = state.schedule(listOf(event), time(sample), false)
                    assertEquals(time(after[0]), pass.state.checked)
                    assertEquals(if (after[1] == 3) emptyList() else listOf(time(after[1])),
                        pass.state.alerts.map { it.next })
                    assertEquals(after[2], pass.fired.size)
                    assertEquals(time(after[3]), pass.wake)
                }
            }
        } finally {
            TimeZone.setDefault(previous)
        }
    }

    @Test fun zoneChangeWhileAsleepDoesNotMoveAnAbsoluteReminder() {
        val previous = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
            val now = Instant.parse("2026-10-25T00:59:00Z").toEpochMilli()
            val event = Event("id", "cal", "Calendar", "Timed", now + 60 * MIN, now + 90 * MIN, offsets = listOf(60))
            val pass = State(backup = Backup(config), checked = now - MIN).schedule(listOf(event), now, false)
            val snoozed = pass.state.applyCommand("Snooze", pass.fired.single().key, now + 5 * MIN)
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            val early = snoozed.schedule(listOf(event), now + 4 * MIN, false)
            assertEquals(now + 5 * MIN, early.wake)
            assertEquals(0, early.fired.size)
            val late = early.state.schedule(listOf(event), now + 30 * MIN, false, early.wake)
            assertEquals(now, late.fired.single().original)
            assertEquals(now + 31 * MIN, late.wake)
        } finally {
            TimeZone.setDefault(previous)
        }
    }
}
