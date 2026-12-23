package de.agross.calendar

import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarSectionsTest {
    @Test fun sortsSourcesAndNamesWithoutLosingDuplicateCalendars() {
        val first = calendarSource("com.google", "a@example.org")
        val last = calendarSource("com.google", "z@example.org")
        val local = calendarSource("LOCAL", "phone")
        val feed = Feed(emptyList(),
            mapOf("1" to "Work", "2" to "Zoo", "3" to "Work", "4" to "birthdays", "5" to "Work"),
            sources = mapOf("1" to last, "2" to local, "3" to first, "4" to local, "5" to first))

        assertEquals(listOf("Device", "Google Calendar a@example.org", "Google Calendar z@example.org"),
            feed.calendarSections.map { it.key })
        assertEquals(listOf(listOf("4", "2"), listOf("3", "5"), listOf("1")),
            feed.calendarSections.map { section -> section.value.map { it.key } })
    }
}
