package de.agross.calendar

import android.content.Intent
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var request by mutableStateOf<Intent?>(null)
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        request=intent
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if(savedInstanceState==null) request=intent
        val app = application as Notifier
        setContent {
            CalendarTheme {
                val snapshot by app.live.collectAsState()
                val checks = rememberChecks(app)
                var page by rememberSaveable { mutableStateOf(if(mandatory.all(app::allowed)) "Agenda" else "Permissions") }
                var cal by rememberSaveable { mutableStateOf("") }
                var filter by rememberSaveable { mutableStateOf("") }
                var selected by rememberSaveable { mutableStateOf("") }
                val state=snapshot.state
                val config=state.config
                val main=listOf("Agenda","Alerts","Calendars","Settings")
                val icons=listOf(Icons.Default.CalendarToday,Icons.Default.Notifications,Icons.Default.DateRange,Icons.Default.Settings)
                val profilePages=listOf("Repeat schedule","All-day alerts","Sound & haptics","Quiet hours")
                fun back() {
                    page=when(page) {
                        "Profile" -> "Calendars"
                        in profilePages -> if(cal.isBlank()) "Settings" else "Profile"
                        "Alert actions","Notifications","Event automation","Backup & restore","Scheduling activity","Permissions" -> "Settings"
                        "Custom snooze" -> "Alerts"
                        else -> "Agenda"
                    }
                }
                fun save(c:Config) {
                    app.refresh("Settings updated") { it.copy(backup=it.backup.copy(config=c)) }
                }
                LaunchedEffect(request) {
                    when(request?.action) {
                        "snooze", "custom" -> {
                            selected=request?.data?.schemeSpecificPart.orEmpty()
                            page="Custom snooze"
                        }
                        "alerts" -> page="Alerts"
                    }
                }
                if(page == "Agenda" && state.checked > 0 && config.full && config.lock && mandatory.all(app::allowed)) {
                    FullScreenRequest(app)
                }
                BackHandler(page!="Agenda" && (page!="Permissions" || mandatory.all(app::allowed))) { back() }
                Scaffold(containerColor=paper,bottomBar={
                    if(page in main) NavigationBar(containerColor=MaterialTheme.colorScheme.surfaceContainer) {
                        main.forEachIndexed { index,name ->
                            NavigationBarItem(page==name,{page=name;cal=""},icon={Icon(icons[index],name)},label={Text(name)})
                        }
                    }
                }) { padding ->
                    key(page) {
                        Column(Modifier.fillMaxSize().padding(padding).imePadding()
                            .verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                            if(page!="Agenda") Row(verticalAlignment=Alignment.CenterVertically) {
                                if(page !in main && (page != "Permissions" || mandatory.all(app::allowed))) IconButton({back()}){ Icon(Icons.AutoMirrored.Filled.ArrowBack,"Back") }
                                Heading(page)
                            }
                            snapshot.error?.let { Hint(it) }
                            if (checks != null && page in listOf("Agenda", "Settings", "Permissions")) {
                                UpdatePanel(app.updates, checks, page != "Agenda")
                            }
                            when(page) {
                                "Agenda" -> Agenda(snapshot,filter,{filter=it},{page=it}) { e ->
                                    selected=e.key;page="Event"
                                }
                                "Agenda options" -> AgendaOptions(config) {save(it);back()}
                                "Event" -> {
                                    val e=snapshot.feed.events.find { it.key==selected }
                                    if(e==null) Hint("Entry no longer available")
                                    else {
                                        Hero(e.calendar,e.title,e.start.fmt("EEE, dd MMM · HH:mm"),Icons.Default.Event,snapshot.feed.calendarColor(e.cal))
                                        Group {
                                            Line(if(e.allDay) "All day" else "Ends",if(e.allDay) "" else e.end.fmt("dd MMM HH:mm"))
                                            if(e.location.isNotBlank()) Line("Location",detail=e.location)
                                            if(e.description.isNotBlank()) Line("Notes",detail=e.description)
                                            val targets=e.targets(config.profile(e.cal))
                                            Line("Reminders",detail=targets.joinToString { it.fmt("dd MMM HH:mm") }.ifEmpty {"No alert scheduled"})
                                        }
                                        if(e.offsets.isEmpty()) Hint("Agenda only. No configured reminder means no notification or full-screen alert.")
                                        if(e.key !in state.completed) Action(DISMISS_OCCURRENCE_LABEL) {
                                            app.refresh("Completed occurrence"){it.complete(e)};back()
                                        } else Hint("Completed · Undo in Alerts")
                                    }
                                }
                                "Alerts" -> Alerts(app,state) { key ->
                                    selected=key
                                    page="Custom snooze"
                                }
                                "Custom snooze" -> key(selected) { Snooze(app,selected,state){back()} }
                                "Alert actions" -> AlertActionEditor(config.alertActions) { actions ->
                                    app.refresh("Updated alert actions") { current ->
                                        current.copy(backup=current.backup.copy(config=current.config.copy(alertActions=actions)))
                                    }
                                    back()
                                }
                                "Calendars" -> {
                                    Hero("Default profile","Every ${config.defaults.interval} min","Edit default settings",Icons.Default.Tune) {cal="";page="Settings"}
                                    snapshot.feed.calendarSections.forEach { (source, calendars) ->
                                        Caption(source)
                                        Group {
                                            calendars.forEach { (id,name) ->
                                                val p=config.profile(id)
                                                Line(name,if(!p.enabled)"Muted" else if(id in config.profiles)"Custom" else "Default",
                                                    "Every ${p.interval} min",calendarColor=snapshot.feed.calendarColor(id)) {
                                                    cal=id
                                                    page="Profile"
                                                }
                                            }
                                        }
                                    }
                                }
                                "Settings","Profile" -> {
                                    val custom=page=="Profile"
                                    val p=if(custom) config.profile(cal) else config.defaults
                                    fun update(profile:Profile) = save(if(custom) config.withCalendarProfile(cal,profile) else config.copy(defaults=profile))
                                    Caption(if(custom) snapshot.feed.calendars[cal].orEmpty() else "Default profile")
                                    Group {
                                        Toggle("Allow alerts",p.enabled){update(p.copy(enabled=it))}
                                        profilePages.forEachIndexed { i,name ->
                                            Line(name,listOf("${p.interval} min",if(p.custom)"Custom" else "Default",if(p.speech)"Speech" else "Ringtone",
                                                if(p.quiet.isEmpty())"Off" else "${p.quiet.size} periods")[i]) {
                                                if(!custom) cal=""
                                                page=name
                                            }
                                        }
                                    }
                                    if(custom && cal !in config.profiles) {
                                        Hint("This calendar follows the default profile until you change a setting.")
                                    } else if(custom) {
                                        var reset by remember { mutableStateOf(false) }
                                        Hint("This calendar has its own copy. Changes to defaults won’t affect it.")
                                        Action("Use defaults again"){reset=true}
                                        if(reset) Confirm("Remove custom profile?","This calendar will follow future default changes.",{reset=false}){
                                            save(config.copy(profiles=config.profiles-cal));back()
                                        }
                                    } else {
                                        Caption("App")
                                        Group {
                                            listOf("Alert actions","Notifications","Event automation","Permissions","Backup & restore","Scheduling activity").forEach {
                                                Line(it){page=it}
                                            }
                                        }
                                    }
                                }
                                in profilePages -> ProfileEditor(page,config,cal) { edited ->
                                    val next = if(cal.isBlank()) edited else config.withCalendarProfile(cal,edited.profile(cal))
                                    if(next != config) save(next)
                                    back()
                                }
                                "Permissions" -> Permissions(app,config){ page="Agenda" }
                                "Backup & restore" -> BackupScreen(app,state.backup)
                                "Scheduling activity" -> {
                                    state.alerts.minOfOrNull { it.next }?.let { Hero("Next repeat",it.fmt("dd MMM HH:mm"),"Active and snoozed reminders",Icons.Default.Schedule) }
                                    Group { state.log.forEach { Line(it) } }
                                }
                                else -> GlobalEditor(page,config){save(it);back()}
                            }
                            Spacer(Modifier.height(72.dp))
                        }
                    }
                }
            }
        }
    }
    override fun onResume() {
        super.onResume()
        (application as Notifier).refresh()
    }
}

@Composable
internal fun RingLayout(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        // Keep the viewport as a minimum inside the scroll area so only spare height goes to the bell.
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                if (maxHeight >= 48.dp) {
                    val diameter = minOf(80.dp, maxHeight - 8.dp)
                    Icon(Icons.Default.NotificationsActive, null,
                        Modifier.padding(bottom = 8.dp).size(diameter).background(MaterialTheme.colorScheme.primary, CircleShape).padding(diameter / 5),
                        tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}

class RingActivity : ComponentActivity() {
    private var key by mutableStateOf("")
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        key=intent.data?.schemeSpecificPart.orEmpty()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app=application as Notifier
        key=intent.data?.schemeSpecificPart.orEmpty()
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        setContent {
            val snapshot by app.live.collectAsState()
            val a=snapshot.state.alerts.firstOrNull { it.key==key && it.count>=0 && !it.silent && !it.delayed }
            if(a==null) {
                LaunchedEffect(key){delay(300);finish()}
            } else CalendarTheme {
                LaunchedEffect(key) {
                    if (getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked) {
                        val keepOn = android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                        window.addFlags(keepOn)
                        try {
                            delay(60_000L)
                        } finally {
                            window.clearFlags(keepOn)
                        }
                    }
                }
                var picking by remember(key) { mutableStateOf(false) }
                BackHandler(picking) { picking = false }
                Surface(Modifier.fillMaxSize()) {
                    if (picking) {
                        Column(Modifier.systemBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(16.dp)) {
                            Snooze(app,key,snapshot.state){finish()}
                        }
                    } else {
                        RingLayout(Modifier.systemBarsPadding()) {
                            Text(a.event.calendar)
                            Text(a.event.title, fontSize = 34.sp, fontWeight = FontWeight.Bold, lineHeight = 40.sp,
                                textAlign = TextAlign.Center,
                                style = LocalTextStyle.current.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph))
                            Text(a.event.start.fmt("EEE, dd MMM · HH:mm")+"  "+a.event.location)
                            Surface(shape=MaterialTheme.shapes.large, color=MaterialTheme.colorScheme.surfaceContainer) {
                                Box(Modifier.padding(16.dp)) {
                                    AlertChoices(app, snapshot.state.config, a, pick = { picking = true }, close = { finish() })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
