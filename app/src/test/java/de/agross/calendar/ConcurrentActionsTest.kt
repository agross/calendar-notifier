package de.agross.calendar

import org.junit.Assert.assertEquals
import org.junit.Test

class ConcurrentActionsTest {
    private val event = Event("id", "cal", "Calendar", "Meeting", 5 * MIN, 7 * MIN, offsets = listOf(3, 2))
    private val initial = State(backup = Backup(Config(combine = false)), checked = MIN)
        .schedule(listOf(event), 3 * MIN, false).state
    private val alerts = initial.alerts.sortedBy { it.original }

    private fun decode(row: List<Int>): State {
        val dismissed = alerts.filterIndexed { i, _ -> row[6 + i] == 2 }
        val live = initial.alerts.filterNot { it in dismissed }.map {
            if (it == alerts.first() && row[6] == 1) it.copy(next = 5 * MIN, count = -1, delayed = true) else it
        }
        return initial.copy(alerts = live, dismissed = dismissed.associate { it.key to it.original })
    }

    // Like Notifier.action, resolve the submitted key against current state on the worker.
    private fun execute(command: Int, state: State): State {
        val key = if (command == 4) alerts.last().key else alerts.first().key
        val alert = state.alerts.find { it.key == key }
        val edit = when {
            command == 1 || alert == null -> state
            command == 2 -> state.copy(alerts = state.alerts.map { if (it == alert) it.snooze(5 * MIN) else it })
            else -> state.dismiss(alert)
        }
        val pass = edit.schedule(listOf(event), 3 * MIN, false)
        assertEquals(emptyList<Alert>(), pass.fired)
        return pass.state
    }

    @Test fun queuedEditsPreserveDismissalsAndSnoozes() {
        replayModel("ConcurrentActions", 1, 320, 577) { op, command, before, after ->
            var sent = before[0]
            val queue = ArrayDeque(before.slice(1..4).filter { it != 0 })
            var worker = before[5]
            var state = decode(before)
            when (op) {
                "submit" -> {
                    queue.addLast(command)
                    sent = sent or (1 shl (command - 1))
                }
                "start" -> {
                    assertEquals(0, worker)
                    worker = queue.removeFirst()
                    assertEquals(command, worker)
                }
                "finish" -> {
                    assertEquals(command, worker)
                    state = execute(worker, state)
                    worker = 0
                }
                "idle" -> assertEquals(15, sent)
                else -> error(op)
            }
            assertEquals(after[0], sent)
            assertEquals(after.slice(1..4).filter { it != 0 }, queue.toList())
            assertEquals(after[5], worker)
            assertEquals(decode(after), state)
        }
    }
}
