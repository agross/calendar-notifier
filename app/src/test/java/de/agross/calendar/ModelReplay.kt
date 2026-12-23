package de.agross.calendar

import java.io.File
import org.junit.Assert.assertEquals

internal fun replayModel(model: String, initial: Int, states: Int, edges: Int,
    replay: (String, Int, List<Int>, List<Int>) -> Unit) {
    val inputs = mutableMapOf<String, String>()
    val sources = mutableSetOf<String>()
    val targets = mutableSetOf<String>()
    fun row(text: String) = text.removeSurrounding("<<", ">>").split(", ").map(String::toInt)
    var generated = 0
    File(requireNotNull(System.getProperty("reminder.$model"))).forEachLine { line ->
        if (line.firstOrNull()?.isDigit() == true && " states generated, " in line)
            generated = line.substringBefore(' ').toInt()
        if (!line.startsWith("\"STEP|")) return@forEachLine
        val fields = line.removeSurrounding("\"").split('|')
        check(fields.size == 5) { line }
        // Temporal checking can evaluate the same action again. Reject conflicting successors.
        val prior = inputs.putIfAbsent(line.substringBeforeLast('|'), fields[4])
        if (prior != null) {
            assertEquals(line, prior, fields[4])
            return@forEachLine
        }
        sources.add(fields[3])
        targets.add(fields[4])
        try {
            replay(fields[1], fields[2].toInt(), row(fields[3]), row(fields[4]))
        } catch (failure: AssertionError) {
            throw AssertionError("$model $line", failure)
        }
    }
    assertEquals(states, sources.size)
    check(sources.containsAll(targets))
    assertEquals(edges, inputs.size)
    assertEquals(generated, initial + inputs.size)
}
