package de.agross.calendar

import org.junit.Assert.assertEquals
import org.junit.Test

class WakeupsTest {
    @Test fun earliestRequiredWakeMatchesTlc() {
        replayModel("Wakeups", 720, 1440, 1440) { op, _, row, after ->
            assertEquals("scan", op)
            val event = Event("id", "cal", "Calendar", "Meeting", 5 * MIN, 7 * MIN,
                offsets = if (row[3] == 1) listOf(3, 1) else listOf(3))
            val profile = Profile(interval = 4, stop = listOf("Manual", "Start", "End")[row[2]])
            // Exclude button expiry so the oracle isolates scheduler and rule deadlines.
            val config = Config(profile, rules = row[4] == 1, combine = false, alertActions = emptyList())
            val base = State(backup = Backup(config), checked = MIN)
            val alert = Alert(event, 2 * MIN, next = 6 * MIN, count = 0)
            val state = when (row[1]) {
                0 -> base
                1 -> base.copy(alerts = listOf(alert))
                2 -> base.copy(alerts = listOf(alert.snooze(6 * MIN)))
                3 -> base.complete(event)
                else -> error("Unknown mode")
            }
            val pass = state.schedule(listOf(event), row[0] * MIN, inCall = row[5] == 1)
            assertEquals(after.last().toLong(), pass.wake)
        }
    }
}
