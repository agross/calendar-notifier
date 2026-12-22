package de.agross.calendar

import java.time.LocalDateTime
import kotlinx.serialization.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class ScheduleTest {
    private val t = LocalDateTime.of(2026, 9, 15, 10, 0).ms()
    private val event = Event("device:1", "work", "Work", "Review", t, t + 60 * MIN, offsets = listOf(0))
    private val p = Profile()
    private fun schedule(s: State = State(), now: Long = t, e: Event = event) = s.schedule(listOf(e), now, false)

    @Test fun noConfiguredReminderNeverAlerts() {
        for (day in listOf(false, true)) for (skip in listOf(false, true)) {
            val entry = event.copy(allDay = day, offsets = emptyList())
            val custom = p.copy(custom = true, skipStock = skip, at = 600)
            assertTrue(entry.targets(custom).isEmpty())
            val state = State(Backup(Config(defaults = custom)), alerts = listOf(Alert(event,t)))
            assertTrue(schedule(state,e=entry).state.alerts.isEmpty())
        }
    }

    @Test fun originalAndCustomAreIndependent() {
        val all = event.copy(allDay = true)
        val custom = p.copy(custom = true, daysBefore = 1)
        assertEquals(listOf(t, t - DAY - 60 * MIN), all.targets(custom))
        assertEquals(listOf(t - DAY - 60 * MIN), all.targets(custom.copy(skipStock = true)))
        assertEquals(listOf(t),event.targets(custom.copy(skipStock = true)))
        assertTrue(all.targets(custom.copy(enabled = false)).isEmpty())
    }

    @Test fun missedTicksAndRounding() {
        val active = schedule().state
        assertTrue(schedule(active,t+MIN).fired.isEmpty())
        assertEquals(t+15*MIN,schedule(active,t+12*MIN).fired.single().next)
        assertEquals(t+6*MIN, Alert(event,t+30000).fire(t+MIN,p).next)
    }

    @Test fun startIsInclusiveAndEndIsExclusive() {
        assertFalse(p.copy(stop="Start").ended(event,t-1))
        assertTrue(p.copy(stop="Start").ended(event,t))
        assertTrue(p.copy(stop="Start").ended(event,t+1))
        assertFalse(p.copy(stop="End").ended(event,event.end))
        assertTrue(p.copy(stop="End").ended(event,event.end+1))
        assertFalse(p.ended(event,event.end+1))
    }

    @Test fun repeatsStopAtStartEvenIfTheNextRepeatIsLater() {
        val state = State(backup = Backup(Config(defaults = p.copy(stop="Start"))))
        for (minutes in listOf(3, 5)) {
            val early = event.copy(offsets = listOf(minutes))
            val before = schedule(state, t - minutes * MIN, early)
            assertEquals(1, before.fired.size)
            assertEquals(t, before.wake)
            for (now in listOf(t, t + MIN)) {
                val result = schedule(before.state, now, early)
                assertTrue(result.fired.isEmpty())
                assertTrue(result.state.alerts.isEmpty())
            }
        }
    }

    @Test fun explicitStartReminderPlaysOnceWithStartCutoff() {
        val state = State(backup = Backup(Config(defaults = p.copy(stop="Start"))))
        val first = schedule(state, t + 500)
        assertEquals(1, first.fired.size)
        val next = schedule(first.state, first.wake)
        assertTrue(next.fired.isEmpty())
        assertTrue(next.state.alerts.isEmpty())
    }

    @Test fun callDefersAndSnoozeRestarts() {
        val pass = State().schedule(listOf(event),t,true)
        assertTrue(pass.fired.isEmpty())
        assertEquals(t+MIN,pass.wake)
        val delayed = schedule(pass.state,t+MIN).fired.single().snooze(t+5*MIN+45000)
        val s = pass.state.copy(alerts = listOf(delayed))
        assertTrue(schedule(s,t+4*MIN).fired.isEmpty())
        assertEquals(0,schedule(s,t+5*MIN).fired.single().count)
    }

    @Test fun completionAndDismissalHaveDifferentScopes() {
        val e = event.copy(offsets = listOf(0,10))
        val s = State(Backup(Config(combine=false)),checked=t-11*MIN)
        val active = schedule(s,e=e).state
        assertEquals(2,active.alerts.size)
        assertEquals(1,schedule(active.dismiss(active.alerts.first()),e=e).state.alerts.size)
        val done = active.complete(e)
        assertTrue(schedule(done,e=e).state.alerts.isEmpty())
        assertEquals(1,schedule(done,t+DAY,event.copy(start=t+DAY,end=event.end+DAY)).fired.size)
        assertTrue(active.schedule(emptyList(),t,false).state.alerts.isEmpty())
    }

    @Test fun undoRestoresActiveAlertAfterSchedulerAdvanced() {
        val active = schedule().state
        val done = schedule(active.complete(event), t + MIN).state
        val reopened = done.undoCompletion(event.key, t + 2 * MIN)
        val restored = schedule(reopened, t + 2 * MIN)
        assertEquals(active.alerts, restored.state.alerts)
        assertTrue(restored.fired.isEmpty())
        assertEquals(t + 5 * MIN, restored.wake)
        assertEquals(1, schedule(restored.state, restored.wake).fired.single().count)
    }

    @Test fun undoPreservesSnoozeAndSilenceAcrossRestart() {
        val e = event.copy(offsets = listOf(0, 10, 15))
        val active = schedule(State(Backup(Config(combine=false)),checked=t-16*MIN), e=e).state
        val saved = listOf(active.alerts[0].copy(silent=true), active.alerts[1].snooze(t+20*MIN))
        val done = active.dismiss(active.alerts[2]).copy(alerts=saved).complete(e)
        val json = kotlinx.serialization.json.Json
        val loaded = json.decodeFromString(State.serializer(), json.encodeToString(State.serializer(), done))
        val reopened = loaded.undoCompletion(e.key, t+MIN)
        assertTrue(reopened.completedAlerts.isEmpty())
        assertEquals(saved, schedule(reopened, t+MIN, e).state.alerts)
        assertEquals(reopened, reopened.undoCompletion(e.key, t+MIN))
    }

    @Test fun undoRechecksCalendarAndDoesNotInventOrReviveDismissedAlerts() {
        val active = schedule().state
        val done = active.complete(event)
        val reopened = done.undoCompletion(event.key, t+MIN)
        assertTrue(reopened.schedule(emptyList(), t+MIN, false).state.alerts.isEmpty())
        assertTrue(schedule(reopened, t+MIN, event.copy(offsets=emptyList())).state.alerts.isEmpty())
        val dismissed = active.dismiss(active.alerts.single()).complete(event)
        assertTrue(dismissed.undoCompletion(event.key, t+MIN).alerts.isEmpty())
        val legacy = State(completed=mapOf(event.key to event), checked=t+MIN)
        assertEquals(1, schedule(legacy.undoCompletion(event.key, t+MIN), t+MIN).state.alerts.size)
        assertTrue(legacy.undoCompletion(event.key, t-MIN).alerts.isEmpty())
    }

    @Test fun duplicatesUseSourceAndEvent() {
        val series = listOf(event,event.copy(end=t+MIN),event.copy(id="device:2"))
        assertEquals(2,State().schedule(series,t,false).fired.size)
        assertEquals(3,State(Backup(Config(combine=false))).schedule(series,t,false).fired.size)
    }

    @Test fun legacyBackupKeepsDeviceProfilesAndDiscardsPrivateEntries() {
        val old = """{"entries":[{"title":"Old reminder"}],"config":{"profiles":{"local":{},"42":{"interval":10}}}}"""
        val restored = Json { ignoreUnknownKeys = true }.decodeFromString<Backup>(old).validate()
        assertEquals(setOf("42"), restored.config.profiles.keys)
        assertEquals(10, restored.config.profile("42").interval)
        assertFalse(Json.encodeToString(restored).contains("entries"))
    }

    @Test fun agendaBoundsAndInheritedSettings() {
        val c = Config(profiles=mapOf("work" to p)).copy(defaults=p.copy(interval=10),snoozeDays=0)
        assertEquals(5,c.profile("work").interval)
        assertEquals(10,c.profile("other").interval)
        assertEquals(t,c.window(t,false).first)
        assertEquals(t-600*MIN,c.copy(earlier=true).window(t,true).first)
        assertTrue(t+300*DAY in c.window(t,true))
        assertFalse(t+7*DAY in c.window(t,false))
    }

    @Test fun markersRespectVisibilityAndEnd() {
        val e = event.copy(description="Lunch +SILENT")
        assertTrue(e.matches("+silent",t))
        assertFalse(e.matches("+silent",e.end))
        assertFalse(e.copy(visible=false).matches("+silent",t))
        assertFalse(e.matches("",t))
    }

    @Test fun unchangedCalendarProfileKeepsFollowingDefaults() {
        val config = Config()
        val viewed = config.profile("work")
        val unchanged = config.withCalendarProfile("work", viewed.copy())
        assertFalse("work" in unchanged.profiles)
        val changedDefaults = viewed.copy(interval = viewed.interval + 1)
        assertEquals(changedDefaults, unchanged.copy(defaults = changedDefaults).profile("work"))

        val muted = viewed.copy(enabled = false)
        val custom = unchanged.withCalendarProfile("work", muted)
        assertEquals(muted, custom.copy(defaults = changedDefaults).profile("work"))
        assertEquals(muted, custom.withCalendarProfile("work", muted).profiles["work"])
    }

    @Test fun presentationAndQuietHours() {
        val quiet = Quiet(days=setOf(2))
        assertTrue(quiet.contains(t+15*60*MIN))
        assertFalse(quiet.contains(t+21*60*MIN))
        assertTrue(Config().fullScreen(true))
        assertFalse(Config(avoid=true).fullScreen(true))
        assertTrue(Config(avoid=true).fullScreen(false))
        assertFalse(Config(lock=false).fullScreen(false))
        assertTrue(Config(lock=false).fullScreen(true))
        assertFalse(Config(full=false).fullScreen(true))
        assertTrue(Config().fullScreen(false))
        assertFalse(Config(full=false).fullScreen(false))
        assertFalse(Alert(event,t,count=3).audible(p.copy(limit=3)))
        assertFalse(Alert(event,t,silent=true).audible(p))
        assertTrue(p.speak(event,1,t+40*MIN).contains("ends at"))
        assertEquals("Review",p.copy(first="{Title}").speak(event,0,t))
    }

    @Test fun backupRoundTripExcludesAlertState() {
        val s = schedule().state.copy(backup=Backup(Config(days=3)))
        val json = Json.encodeToString(s.backup)
        assertFalse(json.contains("Review"))
        assertEquals(s.backup,Json.decodeFromString<Backup>(json).validate())
        assertThrows(IllegalArgumentException::class.java) { Backup(Config(defaults=p.copy(interval=0))).validate() }
    }
}
