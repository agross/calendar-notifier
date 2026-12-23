package de.agross.calendar

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.*
import java.time.format.TextStyle
import java.util.*

@Composable fun Agenda(snapshot:Snapshot, filter:String,select:(String)->Unit,page:(String)->Unit,open:(Event)->Unit) {
    val now=snapshot.now
    val state=snapshot.state
    val c=state.config
    val feed=snapshot.feed
    var snoozed by remember(c.snoozed,c.upcoming) { mutableStateOf(!c.upcoming && c.snoozed) }
    var day by remember { mutableStateOf<LocalDate?>(null) }
    val today=now.local().toLocalDate()
    var menu by remember { mutableStateOf(false) }
    val window=c.window(now,snoozed)
    fun include(e:Event) = e.visible && if(filter.isNotEmpty()) e.cal==filter else c.muted || c.profile(e.cal).enabled
    val entries=if(snoozed) state.alerts.filter { it.delayed && it.next in window && include(it.event) }
        .sortedBy { it.next }.map { it.next to it.event }
    else if(c.upcoming) feed.events.filter { e ->
        include(e) && (c.unalarmed || e.offsets.isNotEmpty()) && e.start<=window.last && e.end>=window.first
    }.map { it.start to it } else emptyList()
    Row(verticalAlignment=Alignment.CenterVertically) {
        Text(now.fmt("MMMM yyyy"),fontWeight=FontWeight.Bold,fontSize=23.sp,modifier=Modifier.weight(1f))
        Box {
            IconButton({menu=true}){Icon(Icons.Default.FilterList,"Choose calendar")}
            DropdownMenu(menu,{menu=false}) {
                DropdownMenuItem(text={Text("All calendars")}, onClick={select("");menu=false})
                feed.calendarSections.forEach { (source, calendars) ->
                    Caption(source)
                    calendars.forEach { (id,name)->
                        DropdownMenuItem(text={Text(name+if(!c.profile(id).enabled)" · Muted" else "")},
                            leadingIcon={ CalendarMark(feed.calendarColor(id)) },
                            onClick={select(id);menu=false})
                    }
                }
            }
        }
        IconButton({page("Agenda options")}) {Icon(Icons.Default.Tune,"Agenda options")}
    }
    if(filter.isNotEmpty()) Line(feed.calendars[filter].orEmpty(),"Show all",if(!c.profile(filter).enabled)"Alerts muted" else "",calendarColor=feed.calendarColor(filter)){select("")}
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
        for(i in 0..6) {
            val d=today.plusDays(i.toLong())
            val chosen=d==(day?:today)
            Column(Modifier.clipDay(chosen).clickable {day=if(d==day)null else d}.padding(vertical=10.dp).width(40.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                val color=if(chosen) Color.White else MaterialTheme.colorScheme.onSurface
                Text(d.dayOfWeek.getDisplayName(TextStyle.NARROW,LocalConfiguration.current.locales[0]),color=color,fontSize=12.sp)
                Text(d.dayOfMonth.toString(),color=color,fontWeight=FontWeight.Bold)
                Row(Modifier.height(6.dp),horizontalArrangement=Arrangement.spacedBy(2.dp)) {
                    entries.asSequence().filter { it.first.local().toLocalDate()==d }
                        .map { it.second.cal }.distinct().take(4).forEach { id ->
                            CalendarMark(feed.calendarColor(id), Modifier.size(6.dp))
                        }
                }
            }
        }
    }
    if(day!=null) TextButton({day=null}){Text("Show all dates")}
    if(!snoozed) entries.firstOrNull { it.first>=now && !it.second.allDay && (day==null || it.first.local().toLocalDate()==day) }?.second?.let {
        Hero("Up next",it.title,it.start.fmt("EEE HH:mm")+" · "+it.calendar,Icons.Default.Event,feed.calendarColor(it.cal)){open(it)}
    }
    if(c.upcoming && c.snoozed) Tabs(listOf("Upcoming","Snoozed"),if(snoozed)1 else 0){snoozed=it==1}
    else Caption(if(snoozed)"Snoozed" else "Upcoming")
    val rows=entries.filter { day==null || it.first.local().toLocalDate()==day }
    if(rows.isEmpty()) Hint("No entries in this view. Set reminders in your calendar app.")
    var count by remember(day,snoozed,filter) { mutableIntStateOf(60) }
    rows.take(count).groupBy { it.first.local().toLocalDate() }.forEach { (date,list) ->
        Caption(date.atStartOfDay().ms().fmt("EEEE · dd MMM"))
        Group {
            for((t,e) in list) {
                val detail=when {
                    e.key in state.completed -> "Completed"
                    snoozed -> "Snoozed"
                    e.offsets.isEmpty() -> "No reminder"
                    !c.profile(e.cal).enabled -> "Muted"
                    else -> e.targets(c.profile(e.cal)).minOrNull()?.fmt("'Alert' HH:mm") ?: "No alert"
                }
                Row(Modifier.fillMaxWidth().clickable { open(e) },verticalAlignment=Alignment.CenterVertically) {
                    Text(if(!snoozed && e.allDay)"All day" else t.fmt(),fontSize=13.sp,modifier=Modifier.width(54.dp))
                    CalendarMark(feed.calendarColor(e.cal), Modifier.width(6.dp).height(36.dp))
                    Column(Modifier.weight(1f).padding(12.dp)) {
                        Text(e.title,fontWeight=FontWeight.Bold)
                        Text("${e.calendar} · $detail",color=muted,fontSize=12.sp,lineHeight=16.sp)
                    }
                    Icon(if(e.targets(c.profile(e.cal)).isEmpty()) Icons.Default.NotificationsOff else Icons.Default.Notifications,null,tint=muted)
                }
            }
        }
    }
    if(count<rows.size) TextButton({count+=60}) {Text("Show more")}
}
private fun Modifier.clipDay(chosen:Boolean) = background(if(chosen)ink else Color.Transparent,RoundedCornerShape(18.dp))

@Composable fun AgendaOptions(config:Config,save:(Config)->Unit) {
    var c by remember { mutableStateOf(config) }
    Group {
        Toggle("Upcoming events",c.upcoming){c=c.copy(upcoming=it)}
        Choice("Show ahead",c.days,listOf(1,3,7,14,30),{"$it days"}){c=c.copy(days=it)}
        Toggle("Snoozed events",c.snoozed){c=c.copy(snoozed=it)}
        Choice("Snoozed window",c.snoozeDays,listOf(0,1,3,7,14,30),{if(it==0)"No limit" else "$it days"}){c=c.copy(snoozeDays=it)}
    }
    Group {
        Toggle("Earlier today",c.earlier){c=c.copy(earlier=it)}
        Toggle("Events without reminders",c.unalarmed,"Agenda only"){c=c.copy(unalarmed=it)}
        Toggle("Muted calendars",c.muted){c=c.copy(muted=it)}
    }
    Action("Apply changes",c.upcoming||c.snoozed){save(c)}
}

internal const val DISMISS_OCCURRENCE_LABEL = "Dismiss all reminders for this occurrence"

@Composable fun Alerts(app:Notifier,s:State,snooze:(String, Boolean)->Unit) {
    var done by remember { mutableStateOf(false) }
    val active=s.alerts.filter { !it.delayed && it.count>=0 }
    var reopening by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(reopening, s) {
        val key = reopening ?: return@LaunchedEffect
        if (key !in s.completed) {
            if (active.any { it.event.key == key }) done = false
            reopening = null
        }
    }
    Tabs(listOf("Active · ${active.size}","Completed"),if(done)1 else 0){done=it==1}
    if(done) {
        if(s.completed.isEmpty()) Hint("No completed occurrences")
        for(e in s.completed.values.toList().asReversed()) Group {
            Line(e.title,"Undo",e.start.fmt("dd MMM · HH:mm")) {
                reopening = e.key
                app.refresh("Reopened occurrence"){it.undoCompletion(e.key, System.currentTimeMillis())}
            }
        }
    } else {
        if(active.isEmpty()) Hero("All clear","No active alerts","Snoozed entries appear in Agenda",Icons.Default.Done)
        for(a in active) Group {
            Line(a.event.title,a.event.start.fmt(),if(a.silent)"Silenced" else "Next repeat · ${a.next.fmt()}")
            AlertChoices(app, s.config, a, pick = { custom -> snooze(a.key, custom) })
        }
    }
}

@Composable fun Snooze(app:Notifier,key:String,s:State,customOnly:Boolean,back:()->Unit) {
    val alert=s.alerts.find { it.key==key }
    if(alert==null) {Hint("No active reminder");return}
    var target by remember { mutableLongStateOf((System.currentTimeMillis()/MIN+15)*MIN) }
    var delay by remember { mutableStateOf("") }
    val profile = s.config.profile(alert.event.cal)
    val now = currentMinute()
    fun snooze(t:Long,minutes:Int=0) {
        if (t / MIN * MIN <= System.currentTimeMillis() || profile.ended(alert.event, t)) return
        app.action("Snooze",key,t,minutes)
        back()
    }
    Heading(alert.event.title)
    Caption("Starts ${alert.event.start.fmt("EEE HH:mm")}")
    val presets = if (customOnly) emptyList() else s.config.alertActions.filter { it.kind == AlertKind.TIME }.map { SnoozePreset(it.minutes) }
    val recent = s.config.recent.distinct().map { SnoozePreset(it) }.filterNot { it in presets }
    for ((title, choices) in listOf("Snooze times" to presets, "Recent custom times" to recent)) {
        val available = choices.mapNotNull { preset ->
            preset.target(alert.event, now, profile)?.let { preset to it }
        }
        if (available.isEmpty()) continue
        Caption(title)
        Group {
            for ((preset, time) in available) {
                Line(preset.label, time.fmt("EEE HH:mm")) {
                    preset.target(alert.event, System.currentTimeMillis(), profile)?.let { snooze(it) }
                }
            }
        }
    }
    Caption("Custom time")
    MinuteField(delay) { delay = it }
    val minutes = delay.toIntOrNull() ?: 0
    if (minutes != 0) {
        val preset = SnoozePreset(minutes)
        val time = preset.target(alert.event, now, profile)
        if (time == null) Hint("Choose a future time before reminders stop.")
        else Action("Snooze until ${time.fmt("dd MMM HH:mm")}") {
            preset.target(alert.event, System.currentTimeMillis(), profile)?.let { snooze(it, minutes) }
        }
    }
    Group { WhenEditor("Return",target){target=it} }
    Action("Snooze until ${target.fmt("dd MMM HH:mm")}",target>now && !profile.ended(alert.event,target)){snooze(target)}
    if (profile.stop != "Manual") Hint(if (profile.stop == "Start") "Reminders stop at event start." else "Reminders stop after event end.")
    Hint("Edit your choices in Settings → Alert actions.")
}
