package de.agross.calendar

import java.time.*
import java.time.format.DateTimeFormatter
import kotlinx.serialization.Serializable

const val MIN = 60000L
const val DAY = 1440 * MIN
fun Long.local(): LocalDateTime = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()
fun LocalDateTime.ms() = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
fun Long.fmt(pattern: String = "HH:mm"): String = local().format(DateTimeFormatter.ofPattern(pattern))
fun Int.timeText() = "%02d:%02d".format(this / 60, this % 60)

@Serializable
data class Quiet(
    val days: Set<Int> = (1..5).toSet(), val from: Int = 1320, val to: Int = 420,
    val once: Boolean = false, val start: Long = 0, val end: Long = 0,
    val sound: Boolean = true, val vibration: Boolean = false, val led: Boolean = false
) {
    fun contains(now: Long): Boolean {
        if (once) return now in start until end
        val here = now.local()
        val minute = here.hour * 60 + here.minute
        val day = if (from >= to && minute < to) here.minusDays(1) else here
        return day.dayOfWeek.value in days && if (from < to) minute in from until to
            else minute >= from || minute < to
    }
}

@Serializable
data class Profile(
    val enabled: Boolean = true, val interval: Int = 5, val stop: String = "Manual",
    val custom: Boolean = false, val skipStock: Boolean = false, val daysBefore: Int = 0,
    val at: Int = 540, val limit: Int = 0, val speech: Boolean = false,
    val first: String = "{Title} {Relevant moment}", val repeat: String = "{Title} {Relevant moment}",
    val tone: String = "default", val volume: Int = 65, val plays: Int = 1, val pause: Int = 1,
    val vibration: String = "Short", val led: String = "Violet", val quiet: List<Quiet> = emptyList(),
    val increasingVolume: Boolean = false
) {
    fun ended(e: Event, now: Long) = when(stop) {
        "Start" -> now >= e.start
        "End" -> now > e.end
        else -> false
    }
    fun speak(e: Event, count: Int, now: Long): String {
        val relevant = when {
            now <= e.start -> "starts at ${e.start.fmt()}"
            now > e.end -> "ended at ${e.end.fmt()}"
            now - e.start < e.end - now -> "started at ${e.start.fmt()}"
            else -> "ends at ${e.end.fmt()}"
        }
        return (if (count == 0) first else repeat).replace("{Relevant moment}", relevant)
            .replace("{Start}",e.start.fmt()).replace("{End}",e.end.fmt())
            .replace("{Calendar}",e.calendar).replace("{Title}",e.title)
    }
}

@Serializable
data class Config(
    val defaults: Profile = Profile(), val profiles: Map<String, Profile> = emptyMap(),
    val upcoming: Boolean = true, val snoozed: Boolean = true, val days: Int = 7,
    val snoozeDays: Int = 7, val earlier: Boolean = false, val muted: Boolean = false,
    val unalarmed: Boolean = true, val combine: Boolean = true, val calls: Boolean = true,
    val grouped: Boolean = true, val full: Boolean = true, val avoid: Boolean = false,
    val lock: Boolean = true, val rules: Boolean = false, val silent: String = "+silent",
    val priority: String = "+priority", val alarms: String = "+alarms", val plane: String = "+airplane",
    val skipConfirm: Boolean = false, val recent: List<Int> = emptyList(),
    val alertActions: List<AlertChoice> = defaultAlertActions
) {
    fun profile(id: String) = profiles[id] ?: defaults
    fun withCalendarProfile(id: String, edited: Profile) =
        if (edited == profile(id)) this else copy(profiles = profiles + (id to edited))
    fun fullScreen(interactive: Boolean) = full && if(interactive) !avoid else lock
    fun window(now: Long, delayed: Boolean): LongRange {
        val today = now.local().toLocalDate()
        val span = if(delayed) snoozeDays else days
        val start = if(earlier) today.atStartOfDay().ms() else now
        return start until if(span <= 0) Long.MAX_VALUE else today.plusDays(span.toLong()).atStartOfDay().ms()
    }
}

@Serializable
data class Backup(val config: Config = Config(), val version: Int = 1) {
    fun validate(): Backup {
        require(version == 1 && config.days in 1..30 && config.snoozeDays in 0..30)
        require(config.alertActions.all { (it.kind == AlertKind.TIME) == (it.minutes != 0) })
        require(config.alertActions.distinctBy { it.identity }.size == config.alertActions.size)
        (config.profiles.values + config.defaults).forEach {
            require(it.interval in 1..1440 && it.volume in 0..100 && it.plays in 1..5 && it.pause in 0..30)
            require(it.at in 0..1439 && it.daysBefore in 0..30 && it.limit in 0..100)
            require(it.tone in listOf("default","") || it.tone.startsWith("content://media/"))
            require(it.stop in listOf("Manual","Start","End"))
        }
        // Earlier backups could include a non-provider profile.
        return copy(config = config.copy(profiles = config.profiles - "local"))
    }
}

@Serializable
data class Event(
    val id: String, val cal: String, val calendar: String, val title: String,
    val start: Long, val end: Long, val description: String = "", val location: String = "",
    val allDay: Boolean = false, val offsets: List<Int> = emptyList(), val visible: Boolean = true
) {
    val key get() = "$id:$start:$end"
    fun targets(p: Profile): List<Long> = buildList {
        if(!p.enabled || !visible || offsets.isEmpty()) return@buildList
        if(!allDay || !p.skipStock) offsets.forEach { add(start - it * MIN) }
        if(allDay && p.custom) add(start.local().toLocalDate().minusDays(p.daysBefore.toLong())
            .atStartOfDay().plusMinutes(p.at.toLong()).ms())
    }.distinct()
    fun matches(marker: String, now: Long) = visible && now in start until end && marker.isNotBlank() &&
        (title.contains(marker,true) || description.contains(marker,true))
}

@Serializable
data class Alert(val event: Event, val original: Long, val next: Long = original,
    val count: Int = -1, val silent: Boolean = false, val delayed: Boolean = false) {
    val key get() = "${event.key}:$original"
    fun snooze(time: Long) = copy(next = time / MIN * MIN, count = -1, delayed = true)
    fun fire(now: Long, p: Profile): Alert {
        val step = p.interval * MIN
        val anchor = (next + MIN/2) / MIN * MIN
        val target = anchor + (Math.floorDiv(now - anchor, step) + 1) * step
        return copy(count = count + 1, delayed = false, next = target)
    }
    fun audible(p: Profile) = !silent && (p.limit == 0 || count < p.limit)
}

@Serializable
data class State(
    val backup: Backup = Backup(), val alerts: List<Alert> = emptyList(),
    val completed: Map<String,Event> = emptyMap(), val dismissed: Map<String,Long> = emptyMap(),
    val checked: Long = 0, val log: List<String> = emptyList(),
    val completedAlerts: Map<String,List<Alert>> = emptyMap()
) {
    val config get() = backup.config
    fun dismiss(a: Alert) = copy(alerts = alerts - a, dismissed = dismissed + (a.key to a.original))
    fun complete(e: Event): State {
        if (e.key in completed) return this
        val (removed, remaining) = alerts.partition { it.event.key == e.key }
        return copy(completed = completed + (e.key to e), alerts = remaining,
            completedAlerts = completedAlerts + (e.key to removed))
    }

    fun undoCompletion(key: String, now: Long): State {
        val event = completed[key] ?: return this
        // Older versions saved only the event. Reconstruct due reminders for those records.
        val restored = completedAlerts[key] ?: event.targets(config.profile(event.cal))
            .filter { it <= now }.map { Alert(event, it) }.filterNot { it.key in dismissed }
        // The next scheduling pass checks the current calendar, reminder rows and stop policy.
        return copy(completed = completed - key, completedAlerts = completedAlerts - key,
            alerts = alerts + restored)
    }
}

data class Pass(val state: State, val fired: List<Alert>, val wake: Long)

fun State.schedule(events: List<Event>, now: Long, inCall: Boolean, alarmTime: Long? = null): Pass {
    val byKey = events.associateBy { it.key }
    val start = minOf(checked.takeIf { it > 0 } ?: (now - MIN), alarmTime ?: now)
    val pending = linkedMapOf<String,Alert>()
    val fired = mutableListOf<Alert>()
    var wake = now + 6 * 60 * MIN
    val ignored = dismissed.filterValues { it >= now - 35 * DAY }.toMutableMap()
    fun consider(t: Long) { if(t > now) wake = minOf(wake,t) }
    for(a in alerts) {
        val e = byKey[a.event.key] ?: continue
        if(a.original in e.targets(config.profile(e.cal)) && e.key !in completed) pending[a.key] = a.copy(event=e)
    }
    for(e in events) {
        if(config.rules) { consider(e.start); consider(e.end) }
        if(e.key in completed) continue
        for(t in e.targets(config.profile(e.cal))) {
            consider(t)
            if(t in start..now) {
                val a = Alert(e,t)
                if(a.key !in ignored) pending.putIfAbsent(a.key,a)
            }
        }
    }
    val active = mutableListOf<Alert>()
    val seen = mutableSetOf<String>()
    for(a in pending.values.sortedByDescending { it.original }) {
        val e = a.event
        val p = config.profile(e.cal)
        val waiting = a.delayed && a.next > now
        // A calendar reminder set for the start itself gets one delivery, even if Android wakes late.
        val firstAtStart = p.stop == "Start" && a.original == e.start && !a.delayed &&
            (a.count < 0 || (a.count == 0 && now < a.next))
        if((p.ended(e,now) && !firstAtStart) || (!waiting && config.combine && !seen.add(e.id))) {
            ignored[a.key] = a.original
            continue
        }
        when(p.stop) {
            "Start" -> consider(e.start)
            "End" -> consider(e.end + 1)
        }
        val updated = when {
            a.next > now -> a
            config.calls && inCall -> a.copy(next = now + MIN)
            else -> a.fire(now,p).also { fired.add(it) }
        }
        active.add(updated)
        if (!updated.delayed && updated.count >= 0) {
            for (choice in config.notificationActions(e, now)) choice.expiresAt(e, p)?.let(::consider)
        }
        consider(updated.next)
    }
    return Pass(copy(alerts=active, checked=now, dismissed=ignored), fired, wake)
}
