package de.agross.calendar

import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderTransitionsTest {
    private val backup = Backup(Config(defaults = Profile(interval = 1, stop = "End"), combine = false))
    private val occurrence = Event("id", "cal", "Calendar", "Meeting", 4 * MIN, 5 * MIN)
    private val minutes = listOf(2, 3)

    private data class Snapshot(val now: Long, val calendar: List<Int>, val state: State, val fired: List<Long>)

    private fun keys(mask: Int) = minutes.filterIndexed { i, _ -> mask and (1 shl i) != 0 }

    // Row and AlertRow in ReminderTransitions.tla. One concrete representative per abstract state.
    private fun decode(row: String): Snapshot {
        val fields = row.replace("<", "").replace(">", "").split(", ").map(String::toInt)
        require(fields.size == 18)
        fun alerts(start: Int) = minutes.mapIndexedNotNull { i, minute ->
            val pos = start + 3 * i
            if (fields[pos] == 0) null else Alert(occurrence, minute * MIN, fields[pos] * MIN,
                delayed = fields[pos + 1] == 1, silent = fields[pos + 2] == 1)
        }
        val completed = fields[3] == 1
        val saved = alerts(12)
        require(completed || saved.isEmpty())
        val state = State(backup = backup, checked = fields[1] * MIN, alerts = alerts(6),
            dismissed = keys(fields[4]).associate { Alert(occurrence, it * MIN).key to it * MIN },
            completed = if (completed) mapOf(occurrence.key to occurrence) else emptyMap(),
            completedAlerts = if (completed) mapOf(occurrence.key to saved) else emptyMap())
        return Snapshot(fields[0] * MIN, keys(fields[2]), state, keys(fields[5]).map { it * MIN })
    }

    // The model omits repeat count, calendar metadata and list order. Preserve identity and duplicates.
    private fun normalize(alerts: List<Alert>) = alerts.map {
        require(it.event.key == occurrence.key)
        it.copy(event = occurrence, count = -1)
    }.sortedBy { it.original }

    private fun replay(before: Snapshot, op: String, key: Int, arg: Int): Snapshot {
        val (now, calendar, state) = before
        val event = occurrence.copy(offsets = calendar.map { 4 - it })
        fun selected() = state.alerts.single { it.original == key * MIN }
        var fired = emptyList<Long>()
        val next = when (op) {
            "scan" -> {
                val pass = state.schedule(listOf(event), now, inCall = arg == 1)
                fired = normalize(pass.fired).map { it.original }
                pass.state
            }
            "complete" -> state.complete(occurrence)
            "undo" -> state.undoCompletion(occurrence.key, now)
            "dismiss" -> state.dismiss(selected())
            "silence", "snooze" -> {
                val alert = selected()
                val updated = if (op == "silence") alert.copy(silent = true) else alert.snooze(arg * MIN)
                state.copy(alerts = state.alerts.map { if (it == alert) updated else it })
            }
            "tick", "calendar" -> state
            else -> error("Unknown action $op")
        }
        return Snapshot(if (op == "tick") now + MIN else now,
            if (op == "calendar") keys(arg) else calendar, next, fired)
    }

    private fun Snapshot.project() = copy(state = state.copy(alerts = normalize(state.alerts),
        completedAlerts = state.completedAlerts.mapValues { normalize(it.value) }))

    private data class Action(val op: String, val key: Int = 0, val arg: Int = 0)
    private val initial = Snapshot(MIN, minutes, State(backup = backup, checked = MIN), emptyList())

    private fun graph(): Map<Snapshot, Map<Action, Snapshot>> {
        val rows = mutableMapOf<String, Snapshot>()
        val edges = mutableMapOf<Snapshot, MutableMap<Action, Snapshot>>()
        File(requireNotNull(System.getProperty("reminder.transitions"))).forEachLine { line ->
            if (!line.startsWith("\"STEP|")) return@forEachLine
            val f = line.removeSurrounding("\"").split('|')
            val source = rows.getOrPut(f[4]) { decode(f[4]) }
            val target = rows.getOrPut(f[5]) { decode(f[5]) }
            // Tick exports the unchanged calendar mask, which is not an input to Kotlin.
            val action = Action(f[1], f[2].toInt(), if (f[1] == "tick") 0 else f[3].toInt())
            check(edges.getOrPut(source) { mutableMapOf() }.put(action, target) == null)
        }
        return edges
    }

    @Test fun carryConcreteStateAlongEveryShortestPrefixAndOneMoreStep() {
        val graph = graph()
        val queue = ArrayDeque(listOf(initial))
        val reached = mutableSetOf(initial)
        var steps = 0
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for ((action, expected) in graph.getValue(current.project())) {
                val actual = replay(current, action.op, action.key, action.arg)
                assertEquals(action.toString(), expected, actual.project())
                steps++
                // Branch from the first concrete prefix to each node. Never rebuild it from TLC.
                if (reached.add(expected)) {
                    val json = Json.encodeToString(State.serializer(), actual.state)
                    val restored = Json.decodeFromString(State.serializer(), json)
                    assertEquals(actual.state, restored)
                    queue.addLast(actual.copy(state = restored))
                }
            }
        }
        assertEquals(7680, reached.size)
        assertEquals(71378, steps)
    }

    // Enumerate inputs from Kotlin alone. TLC supplies only the membership oracle.
    private fun Snapshot.inputs() = buildList {
        if (now < 6 * MIN) add(Action("tick"))
        for (mask in 0..3) add(Action("calendar", arg = mask))
        for (call in 0..1) add(Action("scan", arg = call))
        add(Action(if (occurrence.key in state.completed) "undo" else "complete"))
        for (alert in state.alerts) {
            val key = (alert.original / MIN).toInt()
            add(Action("dismiss", key))
            add(Action("silence", key))
            for (target in (now / MIN).toInt() + 1..5) add(Action("snooze", key, target))
        }
    }

    @Test fun kotlinGeneratedPathsStayInsideTheModel() {
        val allowed = graph()
        val queue = ArrayDeque(listOf(initial))
        val reached = mutableSetOf(initial)
        var steps = 0
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val source = current.project()
            for (action in current.inputs()) {
                val result = replay(current, action.op, action.key, action.arg)
                val target = result.project()
                val expected = allowed[source]?.get(action)
                    ?: error("Unmodeled input $action from $source")
                assertEquals(action.toString(), expected, target)
                if (reached.add(target)) queue.addLast(result)
                steps++
            }
        }
        assertEquals(allowed.keys, reached)
        assertEquals(71378, steps)
    }

    @Test fun everyReachableTransitionMatchesKotlin() {
        val rows = mutableMapOf<String, Snapshot>()
        val inputs = mutableSetOf<String>()
        val sources = mutableSetOf<String>()
        var generated = 0
        val trace = File(requireNotNull(System.getProperty("reminder.transitions")))
        trace.forEachLine { line ->
            if (line.firstOrNull()?.isDigit() == true && " states generated, " in line)
                generated = line.substringBefore(' ').toInt()
            if (!line.startsWith("\"STEP|")) return@forEachLine
            val fields = line.removeSurrounding("\"").split('|')
            require(fields.size == 6)
            val input = line.substringBeforeLast('|')
            check(inputs.add(input)) { "Duplicate transition $input" }
            val before = rows.getOrPut(fields[4]) { decode(fields[4]) }
            if (sources.add(fields[4])) {
                // ReminderProgress assumes that a process restart preserves the scheduler state.
                val json = Json.encodeToString(State.serializer(), before.state)
                assertEquals(input, before.state, Json.decodeFromString(State.serializer(), json))
            }
            val expected = rows.getOrPut(fields[5]) { decode(fields[5]) }
            val actual = replay(before, fields[1], fields[2].toInt(), fields[3].toInt())
            assertEquals(input, expected, actual.project())
        }
        // TLC generates one initial state plus one successor per enabled action, including self-loops.
        assertEquals(7680, sources.size)
        assertEquals(sources, rows.keys)
        assertEquals(generated - 1, inputs.size)
        assertEquals(71378, inputs.size)
    }
}
