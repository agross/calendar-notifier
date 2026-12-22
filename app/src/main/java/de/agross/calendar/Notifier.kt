package de.agross.calendar

import android.Manifest.permission.READ_PHONE_STATE
import android.app.*
import android.content.*
import android.net.Uri
import android.os.*
import android.telecom.TelecomManager
import android.util.Log
import kotlinx.serialization.*
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.Executors

data class Snapshot(val state: State = State(), val feed: Feed = Feed(emptyList(),emptyMap()),
                    val now: Long = System.currentTimeMillis(), val error: String? = null)
val codec = Json { encodeDefaults = true; ignoreUnknownKeys = true }

class Notifier : Application() {
    val live = MutableStateFlow(Snapshot())
    private val worker = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("calendar", MODE_PRIVATE) }
    private val output by lazy { Output(this) }
    private val alarms by lazy { getSystemService(AlarmManager::class.java) }
    private val tick by lazy { command("tick","") }

    override fun onCreate() {
        super.onCreate()
        worker.execute {
            runCatching {
                val state = prefs.getString("state",null)?.let { codec.decodeFromString<State>(it) } ?: State()
                live.value = Snapshot(state.copy(
                    backup = state.backup.validate(),
                    completed = state.completed.filterValues { it.cal != "local" },
                    alerts = state.alerts.filterNot { it.event.cal == "local" },
                    dismissed = state.dismissed.filterKeys { !it.startsWith("local:") }
                ))
            }.onFailure { Log.e("Calendar","Loading saved state",it)
                live.value = Snapshot(error="Cannot load saved settings") }
        }
    }

    fun command(op: String,key: String): PendingIntent = PendingIntent.getBroadcast(this,0,
        Intent(this,Command::class.java).setAction(op).setData(Uri.fromParts("alert",key.ifEmpty { "tick" },null)),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    private fun wake(at: Long) {
        if(alarms.canScheduleExactAlarms()) {
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,tick)
                return
            } catch(e: SecurityException) { Log.w("Calendar","Exact access changed",e) }
        }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,tick)
    }

    fun refresh(reason: String = "Refresh", alarmTime: Long? = null,
                done: (() -> Unit)? = null, edit: (State) -> State = { it }) {
        worker.execute {
            try {
                val before = live.value.state
                val state = edit(before)
                val now = System.currentTimeMillis()
                CalendarWatch.register(this)
                val feed = loadEvents(state,now)
                val call = state.config.calls && allowed(READ_PHONE_STATE) &&
                    try {
                        getSystemService(TelecomManager::class.java).isInCall
                    } catch (e: SecurityException) {
                        Log.w("Calendar", "Phone state unavailable", e)
                        false
                    }
                val pass = state.schedule(feed.events,now,call,alarmTime)
                val message = when {
                    call && pass.wake == now+MIN -> "Call in progress · retry in 1 min"
                    pass.fired.isNotEmpty() -> "Delivered ${pass.fired.size} · next check ${pass.wake.fmt()}"
                    else -> reason
                }
                val result = pass.state.copy(log=(listOf("${now.fmt("dd MMM HH:mm")}  $message") + state.log).take(30))
                wake(pass.wake)
                check(prefs.edit().putString("state",codec.encodeToString(result)).commit())
                live.value = Snapshot(result,feed,now)
                output.sync(before,result,pass.fired,feed.events,now)
            } catch(e: Exception) {
                Log.e("Calendar","Refreshing reminders",e)
                live.value = live.value.copy(error="Refresh failed · ${e.javaClass.simpleName}")
                wake(System.currentTimeMillis()+MIN)
            } finally { done?.invoke() }
        }
    }

    fun action(op: String, key: String, at: Long = 0, minutes: Int = 0, done: (() -> Unit)? = null) {
        refresh(op,done=done) { s ->
            val a = s.alerts.find { it.key == key } ?: return@refresh s
            if (op.startsWith("snooze:")) {
                val minutes = op.substringAfter(':').toIntOrNull() ?: return@refresh s
                val target = SnoozePreset(minutes).target(a.event, System.currentTimeMillis(), s.config.profile(a.event.cal))
                    ?: return@refresh s
                return@refresh s.copy(alerts = s.alerts.map { if (it == a) a.snooze(target) else it })
            }
            when(op) {
                "Dismiss" -> s.dismiss(a)
                "Complete" -> s.complete(a.event)
                "Snooze" -> {
                    val recent = if(minutes == 0) s.config.recent else (listOf(minutes)+s.config.recent).distinct().take(6)
                    s.copy(alerts=s.alerts.map { if(it == a) a.snooze(at) else it },
                        backup=s.backup.copy(config=s.config.copy(recent=recent)))
                }
                "Silence","Unsilence" -> s.copy(alerts=s.alerts.map {
                    if(it == a) it.copy(silent=op=="Silence") else it })
                else -> s
            }
        }
    }
}

class Command : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as Notifier
        val pending = goAsync()
        if(intent.action == "tick") app.refresh("Scheduled check",done=pending::finish)
        else app.action(intent.action.orEmpty(),intent.data?.schemeSpecificPart.orEmpty(),done=pending::finish)
    }
}

class Changes : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if(action == Intent.ACTION_PROVIDER_CHANGED && intent.data?.authority != "com.android.calendar") return
        val now = System.currentTimeMillis()
        val time = if(action == "android.intent.action.EVENT_REMINDER")
            intent.getLongExtra("alarmTime",now).coerceIn(now-DAY,now) else null
        val pending = goAsync()
        (context.applicationContext as Notifier).refresh(action.substringAfterLast('.'),time,pending::finish)
    }
}
