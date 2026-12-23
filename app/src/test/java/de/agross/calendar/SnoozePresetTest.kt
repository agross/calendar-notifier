package de.agross.calendar

import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class SnoozePresetTest {
    private val now = 100000L * MIN
    private val event = Event("device:1", "work", "Work", "Meeting", now + 30*MIN, now + 90*MIN, offsets = listOf(30))
    private val profile = Profile()

    @Test fun relativeAndEventTimesAreDistinct() {
        assertEquals(now + 5*MIN, SnoozePreset(5).target(event, now, profile))
        assertEquals(now + 10*MIN, SnoozePreset(10).target(event, now, profile))
        val before = SnoozePreset(-10)
        assertEquals(now + 20*MIN, before.target(event, now, profile))
        assertNull(before.target(event, now + 20*MIN, profile))
        assertNull(before.target(event, event.start, profile))
        assertNull(SnoozePreset(30).target(event, now, Profile(stop="Start")))
        assertNull(SnoozePreset(91).target(event, now, Profile(stop="End")))
    }

    @Test fun allDayAlertAfterMidnightOnlyOffersPositiveDelays() {
        val allDay = event.copy(start = now - 9*60*MIN, end = now + 15*60*MIN, allDay = true)
        assertNull(SnoozePreset(-5).target(allDay, now, profile))
        assertNull(SnoozePreset(0).target(allDay, now, profile))
        assertEquals(now + 5*MIN, SnoozePreset(5).target(allDay, now, profile))
    }

    @Test fun oneChoiceReplacesRepeatsUntilTheSelectedMinute() {
        val initial = State().schedule(listOf(event), now, false)
        val at = requireNotNull(SnoozePreset(-10).target(event, now, profile))
        val delayed = initial.fired.single().snooze(at)
        val waiting = initial.state.copy(alerts=listOf(delayed)).schedule(listOf(event), now + 10*MIN, false)
        assertTrue(waiting.fired.isEmpty())
        assertEquals(at, waiting.wake)
        val returned = waiting.state.schedule(listOf(event), at, false)
        assertEquals(0, returned.fired.single().count)
        assertFalse(returned.fired.single().delayed)
        assertEquals(at + 5*MIN, returned.wake)
    }

    @Test fun snoozeUsesTenMinutesWithoutAPresetAndExpiresBeforeCustom() {
        val snooze = AlertChoice(AlertKind.SNOOZE)
        val custom = AlertChoice(AlertKind.CUSTOM)
        val config = Config(defaults = Profile(stop = "Start"), alertActions = listOf(snooze, custom, AlertChoice(5)))
        assertEquals("snooze:10", config.notificationActions(event, now).first().command(false))
        assertEquals("custom", custom.command(false))
        val expiry = event.start - 10 * MIN
        assertEquals(expiry, snooze.expiresAt(event, config.defaults))
        assertEquals(listOf(custom, AlertChoice(5)), config.availableActions(event, expiry))
    }

    @Test fun notificationRefreshesAtExpiryWithoutRepeating() {
        val config = Config(alertActions = listOf(AlertChoice(-28), AlertChoice(AlertKind.DISMISS)))
        val first = State(Backup(config)).schedule(listOf(event), now, false)
        assertEquals(now + 2*MIN, first.wake)
        val refresh = first.state.schedule(listOf(event), first.wake, false)
        assertTrue(refresh.fired.isEmpty())
        assertEquals(AlertKind.DISMISS, config.notificationActions(event, first.wake).single().kind)
        assertEquals(now + 5*MIN, refresh.wake)
    }

    @Test fun actionsKeepOrderAndExcludeExpiredTargets() {
        val choices = listOf(AlertChoice(-10), AlertChoice(AlertKind.CUSTOM), AlertChoice(5),
            AlertChoice(AlertKind.COMPLETE), AlertChoice(AlertKind.SILENCE))
        val config = Config(alertActions = choices)
        assertEquals(choices, config.availableActions(event, now))
        assertEquals(choices.drop(1), config.availableActions(event, event.start))
        assertEquals("Unsilence", choices.last().command(true))
        assertEquals("snooze:-10", choices.first().command(false))
        assertEquals(AlertKind.DISMISS, Config(alertActions = listOf(AlertChoice(-10)))
            .availableActions(event, event.start).single().kind)
    }

    @Test fun backupKeepsOrderAndDoesNotLimitListToRecentHistory() {
        val choices = (100 downTo 1).map { AlertChoice(if (it % 2 == 0) -it else it) } + AlertChoice(AlertKind.CUSTOM)
        for (list in listOf(choices, emptyList())) {
            val backup = Backup(Config(alertActions=list))
            val json = Json.encodeToString(Backup.serializer(), backup)
            assertEquals(list, Json.decodeFromString(Backup.serializer(), json).validate().config.alertActions)
        }
        val legacy = Json.decodeFromString(Backup.serializer(), "{}").validate()
        assertTrue(legacy.config.alertActions.containsAll(listOf(AlertChoice(5), AlertChoice(10), AlertChoice(-10))))
    }
}
