package de.agross.calendar

import org.junit.Assert.assertEquals
import org.junit.Test

class OccurrencesTest {
    private val events = listOf(6, 7).map { start ->
        Event("series", "cal", "Calendar", "Daily", start * MIN, (start + 1) * MIN, offsets = listOf(4, 2))
    }
    private fun keys(mask: Int) = (2..5).filter { mask and (1 shl (it - 2)) != 0 }
    private fun alert(k: Int) = Alert(events[k % 2], k * MIN, next = 12 * MIN, count = 0)
    private fun decode(row: List<Int>): State {
        val done = events.filterIndexed { i, _ -> row[3] and (1 shl i) != 0 }
        val alerts = keys(row[4]).map { if (it in keys(row[5])) alert(it).snooze(5 * MIN) else alert(it) }
        return State(backup = Backup(Config(Profile(interval = 10), combine = row[0] == 1)),
            checked = row[2] * MIN, dismissed = keys(row[6]).associate { alert(it).key to it * MIN },
            alerts = alerts.filter { it.event !in done }, completed = done.associateBy { it.key },
            completedAlerts = done.associate { e -> e.key to alerts.filter { it.event == e } })
    }

    @Test fun bothCombinationPolicies() {
        replayModel("Occurrences", 2, 6176, 27258) { op, key, before, after ->
            val state = decode(before)
            val now = before[1] * MIN
            var fired = emptyList<Alert>()
            val next = when (op) {
                "scan" -> state.schedule(events, now, false).also { fired = it.fired }.state
                "complete" -> state.complete(events[key - 1])
                "undo" -> state.undoCompletion(events[key - 1].key, now)
                "dismiss" -> state.dismiss(state.alerts.single { it.key == alert(key).key })
                "snooze" -> state.copy(alerts = state.alerts.map { if (it.key == alert(key).key) it.snooze(5 * MIN) else it })
                "tick" -> state
                else -> error(op)
            }
            // Collapse only repeats beyond the six-minute horizon.
            fun normalize(list: List<Alert>) = list.sortedBy { it.original }.map {
                if (it.next > 6 * MIN) it.copy(next = 12 * MIN) else it
            }
            assertEquals(after[1], before[1] + if (op == "tick") 1 else 0)
            assertEquals(decode(after), next.copy(alerts = normalize(next.alerts),
                completedAlerts = next.completedAlerts.mapValues { normalize(it.value) }))
            assertEquals(keys(after[7]).map(::alert), normalize(fired))
        }
    }
}
