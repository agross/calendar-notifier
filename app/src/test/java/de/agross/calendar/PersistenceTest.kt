package de.agross.calendar

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class PersistenceTest {
    private val event = Event("id", "cal", "Calendar", "Meeting", 4 * MIN, 6 * MIN, offsets = listOf(2))
    private val active = State(checked = MIN).schedule(listOf(event), 2 * MIN, false).state
    private val alert = active.alerts.single()
    private fun snapshot(code: Int): State? = when (code) {
        0 -> null
        1 -> active
        2 -> active.copy(alerts = listOf(alert.copy(next = 5 * MIN, delayed = true, count = -1)))
        3 -> active.copy(alerts = emptyList(), dismissed = mapOf(alert.key to alert.original))
        else -> error("Unknown snapshot $code")
    }

    @Test fun interruptedWritesRecoverTheLastCommittedSnapshot() {
        replayModel("Persistence", 1, 14, 33) { op, arg, before, after ->
            var live = snapshot(before[0])
            var draft = snapshot(before[1])
            var disk = Json.encodeToString(State.serializer(), snapshot(before[2])!!)
            var committed = before[3]
            // Simulate atomic storage and process loss. Exercise actual State serialization and rescan.
            when (op) {
                "prepare" -> {
                    val state = requireNotNull(live)
                    val a = state.alerts.single()
                    val edit = if (arg == 3) state.dismiss(a) else state.copy(alerts = listOf(a.snooze(5 * MIN)))
                    draft = edit.schedule(listOf(event), 2 * MIN, false).state
                }
                "commit" -> {
                    disk = Json.encodeToString(State.serializer(), requireNotNull(draft))
                    committed = 1
                }
                "failedWrite" -> draft = null
                "publish" -> {
                    live = draft
                    draft = null
                    committed = 0
                }
                "crash" -> {
                    live = null
                    draft = null
                    committed = 0
                }
                "reload" -> live = Json.decodeFromString(State.serializer(), disk)
                "refresh" -> {
                    val pass = requireNotNull(live).schedule(listOf(event), 2 * MIN, false)
                    assertEquals(emptyList<Alert>(), pass.fired)
                    live = pass.state
                }
                else -> error(op)
            }
            assertEquals(snapshot(after[0]), live)
            assertEquals(snapshot(after[1]), draft)
            assertEquals(snapshot(after[2]), Json.decodeFromString(State.serializer(), disk))
            assertEquals(after[3], committed)
        }
    }
}
