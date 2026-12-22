package de.agross.calendar

import android.Manifest.permission.READ_PHONE_STATE
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.*
import kotlinx.serialization.*

@Composable private fun RepeatEnd(profile: Profile, update: (Profile) -> Unit) {
    Choice("Stop repeating",profile.stop,listOf("Manual","Start","End"),{
        when(it){"Start"->"At event start";"End"->"After event end";else->"On dismissal"}
    }){update(profile.copy(stop=it))}
}

@Composable fun ProfileEditor(page:String,initial:Config,id:String,save:(Config)->Unit) {
    var c by remember { mutableStateOf(initial) }
    var p by remember { mutableStateOf(initial.profile(id)) }
    when(page) {
        "Repeat schedule" -> {
            Group {
                Choice("Repeat every",p.interval,listOf(1,2,3,5,10,15,20,30,60,120),{"$it min"}){p=p.copy(interval=it)}
                RepeatEnd(p) { p = it }
            }
            Caption("All calendars")
            Group {
                Toggle("Delay during calls",c.calls,"Check again after one minute. Requires phone state access."){c=c.copy(calls=it)}
                Toggle("Combine similar alerts",c.combine,"Keep one per event and source across occurrences"){c=c.copy(combine=it)}
            }
        }
        "All-day alerts" -> {
            Group {
                Toggle("Custom alert time",p.custom){p=p.copy(custom=it)}
                if(p.custom) {
                    Choice("Days before",p.daysBefore,(0..30).toList()){p=p.copy(daysBefore=it)}
                    ClockLine("Time",p.at){p=p.copy(at=it)}
                }
                Toggle("Skip original reminders",p.skipStock){p=p.copy(skipStock=it)}
            }
            Hint("Only entries with a configured reminder qualify. With both times enabled, the original and custom times can each trigger an alert.")
        }
        "Sound & haptics" -> {
            val picker=rememberLauncherForActivityResult(StartActivityForResult()) { result ->
                if(result.resultCode==android.app.Activity.RESULT_OK) {
                    val uri=result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI,Uri::class.java)
                    p=p.copy(tone=when {uri==null->""; uri.authority=="media"->uri.toString();else->"default"})
                }
            }
            Tabs(listOf("Ringtone","Speech"),if(p.speech)1 else 0){p=p.copy(speech=it==1)}
            if(p.speech) {
                Field("First alert",p.first){p=p.copy(first=it)}
                Field("Repeat alert",p.repeat){p=p.copy(repeat=it)}
                Hint("Fields: {Title}, {Calendar}, {Start}, {End}, {Relevant moment}")
                SpeechPreview(p)
            } else Group {
                Line("Ringtone",when(p.tone) {""->"None";"default"->"Default";else->"Custom"}) {
                    picker.launch(Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,RingtoneManager.TYPE_NOTIFICATION)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,true))
                }
                Toggle("Increasing volume",p.increasingVolume,if (p.plays == 1) "Choose at least 2 plays per alert to increase volume." else "Start at 20% of the maximum and get louder with each play."){p=p.copy(increasingVolume=it)}
                Choice("Plays per alert",p.plays,(1..5).toList()){p=p.copy(plays=it)}
                Choice("Pause",p.pause,(0..10).toList(),{if(it==1) "1 second" else "$it seconds"}){p=p.copy(pause=it)}
                TonePreview(p)
            }
            Group {
                Line(if(!p.speech && p.increasingVolume) "Maximum volume" else "Volume","${p.volume}%")
                Slider(p.volume.toFloat(),{p=p.copy(volume=it.toInt())},valueRange=0f..100f)
                Choice("Vibration",p.vibration,listOf("Off","Short","Double")){p=p.copy(vibration=it)}
                Choice("LED",p.led,listOf("Off","Violet","Green")){p=p.copy(led=it)}
                Choice("Repeat limit",p.limit,(0..20).toList(),{if(it==0)"Unlimited" else "$it"}){p=p.copy(limit=it)}
                RepeatEnd(p) { p = it }
            }
            Hint("Repeat limit caps ringtone and vibration. Stop repeating ends the whole reminder. LED availability depends on the device.")
        }
        "Quiet hours" -> {
            var editing by remember { mutableIntStateOf(-1) }
            p.quiet.forEachIndexed { index,q ->
                Group {
                    Line(if(q.once) q.start.fmt("dd MMM HH:mm")+" – "+q.end.fmt("dd MMM HH:mm")
                        else q.from.timeText()+" – "+q.to.timeText(),"Edit",
                        if(q.once)"One time" else "Repeating"){editing=index}
                    if(index==editing) {
                        fun update(v:Quiet){p=p.copy(quiet=p.quiet.toMutableList().apply { set(index,v) })}
                        Tabs(listOf("Weekly","One time"),if(q.once)1 else 0){update(q.copy(once=it==1))}
                        if(q.once) {
                            WhenEditor("Start",q.start){update(q.copy(start=it))}
                            WhenEditor("End",q.end){update(q.copy(end=it))}
                            if(q.start>=q.end) Text("End must follow start")
                        } else {
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
                                (1..7).forEach { day ->
                                    FilterChip(day in q.days,{update(q.copy(days=if(day in q.days) q.days-day else q.days+day))},
                                        label={Text("MTWTFSS"[day-1].toString())},modifier=Modifier.weight(1f))
                                }
                            }
                            ClockLine("Start",q.from){update(q.copy(from=it))}
                            ClockLine("End",q.to){update(q.copy(to=it))}
                        }
                        Toggle("Suppress sound",q.sound){update(q.copy(sound=it))}
                        Toggle("Suppress vibration",q.vibration){update(q.copy(vibration=it))}
                        Toggle("Suppress LED",q.led){update(q.copy(led=it))}
                        TextButton({p=p.copy(quiet=p.quiet.filterIndexed { i,_->i!=index });editing=-1}){Text("Delete period")}
                    }
                }
            }
            if(p.quiet.isEmpty()) Hint("Quiet hours are off. Add a one-time block or a weekly schedule.")
            OutlinedButton({
                val t=System.currentTimeMillis()/MIN*MIN
                editing=p.quiet.size
                p=p.copy(quiet=p.quiet+Quiet(start=t,end=t+60*MIN))
            }){Text("Add period")}
        }
    }
    Action("Save changes",p.quiet.all { if(it.once) it.start<it.end else it.days.isNotEmpty() }){
        save(if(id.isBlank()) c.copy(defaults=p) else c.copy(profiles=c.profiles+(id to p)))
    }
}

@Composable fun GlobalEditor(page:String,config:Config,save:(Config)->Unit) {
    var c by remember { mutableStateOf(config) }
    if(page=="Notifications") {
        Group {
            Toggle("Group notifications",c.grouped){c=c.copy(grouped=it)}
            Toggle("Full-screen alerts",c.full){c=c.copy(full=it)}
            if(c.full) {
                Toggle("Show while unlocked",!c.avoid,"Open alerts over other apps"){c=c.copy(avoid=!it)}
                Toggle("Show over lock screen",c.lock){c=c.copy(lock=it)}
            }
        }
        if(c.full) Hint("In Permissions, allow Full-screen alerts for the lock screen and Display over other apps for unlocked alerts. Otherwise Android may show a banner.")
    } else {
        Group {Toggle("Enable rules",c.rules){c=c.copy(rules=it)}}
        Hint("Match text anywhere in the title or description of visible active events. Leave a field empty to disable it.")
        Field("Silent",c.silent){c=c.copy(silent=it)}
        Field("Alarms only",c.alarms){c=c.copy(alarms=it)}
        Field("Priority only",c.priority){c=c.copy(priority=it)}
        Field("Airplane mode prompt",c.plane){c=c.copy(plane=it)}
        Hint("Silent takes priority over alarms, then priority only. Grant Do Not Disturb access in Permissions. Android requires you to change airplane mode yourself.")
    }
    Action("Save changes"){save(c)}
}

@Composable private fun fullScreenSettings(): () -> Unit {
    val context = LocalContext.current
    val uri = Uri.parse("package:${context.packageName}")
    return {
        runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, uri)) }
            .onFailure { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)) }
    }
}

@Composable fun FullScreenRequest(app: Notifier) {
    val prefs = remember { app.getSharedPreferences("permission_prompts", 0) }
    var show by remember { mutableStateOf(!prefs.getBoolean("full_screen", false) &&
        !app.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()) }
    if (!show) return
    val openSettings = fullScreenSettings()
    fun dismiss() {
        prefs.edit().putBoolean("full_screen", true).apply()
        show = false
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { dismiss() },
        title = { Text("Allow full-screen alerts?") },
        text = { Text("Show reminders with snooze and dismiss controls when your phone is locked or the screen is off. You can skip this and still receive notifications.") },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { dismiss(); openSettings() }) { Text("Open settings") } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { dismiss() }) { Text("Not now") } }
    )
}

@Composable fun Permissions(app:Notifier,c:Config,finish:()->Unit) {
    val context=LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    val request=rememberLauncherForActivityResult(RequestMultiplePermissions()){revision++;app.refresh()}
    LifecycleResumeEffect(Unit) {revision++;onPauseOrDispose {}}
    val manager=app.getSystemService(NotificationManager::class.java)
    val uri=Uri.parse("package:${app.packageName}")
    fun launch(action:String,packageUri:Boolean=true) {
        val intent=Intent(action,if(packageUri) uri else null)
        runCatching {context.startActivity(intent)}.onFailure { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,uri)) }
    }
    key(revision) {
        val required=mandatory.all(app::allowed)
        val permissions=mandatory + if(c.calls) listOf(READ_PHONE_STATE) else emptyList()
        Caption("Required")
        Group {
            Line("Read calendars",if(app.allowed(android.Manifest.permission.READ_CALENDAR))"Granted" else "Required")
            Line("Post notifications",if(app.allowed(android.Manifest.permission.POST_NOTIFICATIONS))"Granted" else "Required")
            if(c.calls) Line("Phone state",if(app.allowed(READ_PHONE_STATE))"Granted" else "Optional","Delay reminders during calls")
        }
        if(!permissions.all(app::allowed)) Action("Grant permissions"){request.launch(permissions.filterNot(app::allowed).toTypedArray())}
        Caption("Special access")
        Group {
            Line("Alarms & reminders",if(app.getSystemService(AlarmManager::class.java).canScheduleExactAlarms())"Allowed" else "Inexact"){
                launch(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
            }
            val openFullScreen = fullScreenSettings()
            Line("Full-screen alerts",if(manager.canUseFullScreenIntent())"Allowed" else "Off","When locked or the screen is off"){openFullScreen()}
            Line("Display over other apps",if(Settings.canDrawOverlays(app))"Allowed" else "Off","Open full-screen alerts while unlocked"){launch(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)}
            Line("Do Not Disturb",if(manager.isNotificationPolicyAccessGranted)"Allowed" else "Off"){launch(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS,false)}
            Line("App settings"){launch(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)}
        }
        Hint("Without exact alarm access, Android may delay reminders. Calendar Notifier stores your data on this device.")
        Action("Continue",required,finish)
    }
}

@Composable fun BackupScreen(app:Notifier,backup:Backup) {
    val scope=rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Backup?>(null) }
    var settings by remember { mutableStateOf(true) }
    var profiles by remember { mutableStateOf(true) }
    var confirm by remember { mutableStateOf(false) }
    var skip by remember { mutableStateOf(backup.config.skipConfirm) }
    val export=rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        if(uri!=null) scope.launch {
            message=runCatching {
                withContext(Dispatchers.IO) {
                    requireNotNull(app.contentResolver.openOutputStream(uri,"wt")).bufferedWriter().use {it.write(codec.encodeToString(backup))}
                }
                "Backup saved"
            }.getOrElse {"Unable to save backup"}
        }
    }
    val load=rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if(uri!=null) scope.launch {
            selected=runCatching {
                withContext(Dispatchers.IO) {
                    val bytes=requireNotNull(app.contentResolver.openInputStream(uri)).use {it.readNBytes(4_000_001)}
                    require(bytes.size<=4_000_000)
                    codec.decodeFromString<Backup>(bytes.decodeToString()).validate()
                }
            }.getOrNull()
            message=if(selected==null)"Invalid or unsupported backup" else "Choose what to restore"
        }
    }
    Group {
        Line("App & default settings","Included")
        Line("Custom profiles",backup.config.profiles.size.toString())
        Toggle("Skip restore prompt",skip){value->
            skip=value
            app.refresh("Restore preference updated"){s->s.copy(backup=s.backup.copy(config=s.config.copy(skipConfirm=value)))}
        }
    }
    Hint("Backups contain personal data. Active alerts and completion history stay here. Ringtones are references only.")
    Action("Create backup"){export.launch("calendar-notifier.json")}
    OutlinedButton({load.launch(arrayOf("application/json","text/plain"))}){Text("Restore from file")}
    if(message.isNotEmpty()) Text(message)
    selected?.let { source ->
        fun restore() {
            val next=(if(settings) source.config else Config()).copy(
                profiles=if(profiles) source.config.profiles else emptyMap(),skipConfirm=skip)
            app.refresh("Backup restored") { s ->
                s.copy(backup=Backup(next))
            }
            confirm=false;selected=null;message="Restore requested"
        }
        Group {
            Toggle("App & default settings",settings){settings=it}
            Toggle("Calendar profiles",profiles){profiles=it}
        }
        Action("Restore selection",settings||profiles){if(skip)restore() else confirm=true}
        if(confirm) Confirm("Restore settings?",
            "Settings reset before applying your selection. Calendar events stay unchanged.",
            {confirm=false},::restore)
    }
}
