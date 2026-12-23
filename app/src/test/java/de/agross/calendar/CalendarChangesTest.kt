package de.agross.calendar

import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarChangesTest {
    private val original = Event("id", "cal", "Calendar", "Meeting", 5 * MIN, 6 * MIN, offsets = listOf(3))
    private val versions = mapOf(1 to original, 2 to original.copy(offsets = listOf(2)),
        3 to original.copy(start = 6 * MIN, end = 7 * MIN, offsets = listOf(4)))
    private fun alert(v: Int) = versions.getValue(v).let { e ->
        Alert(e, e.start - e.offsets.single() * MIN, next = 12 * MIN, count = 0)
    }
    private fun alerts(v: Int) = if (v == 0) emptyList() else listOf(alert(v))
    private fun decode(row: List<Int>) = State(backup = Backup(Config(Profile(interval = 10))),
        checked = row[1] * MIN, alerts = alerts(row[3]), dismissed = versions.keys
            .filter { row[4] and (1 shl (it - 1)) != 0 }.associate { alert(it).key to alert(it).original })

    @Test fun providerEditsRespectOccurrenceAndReminderIdentity() {
        replayModel("CalendarChanges", 1, 324, 1936) { op, arg, before, after ->
            val state = decode(before)
            var fired = emptyList<Alert>()
            val next = when (op) {
                "scan" -> state.schedule(listOfNotNull(versions[before[2]]), before[0] * MIN, false)
                    .also { fired = it.fired }.state
                "dismiss" -> state.dismiss(alert(arg))
                "tick", "edit" -> state
                else -> error(op)
            }
            fun normalize(list: List<Alert>) = list.map { if (it.next > 4 * MIN) it.copy(next = 12 * MIN) else it }
            assertEquals(after[0], before[0] + if (op == "tick") 1 else 0)
            assertEquals(after[2], if (op == "edit") arg else before[2])
            assertEquals(decode(after), next.copy(alerts = normalize(next.alerts)))
            assertEquals(alerts(after[5]), normalize(fired))
        }
    }
}
