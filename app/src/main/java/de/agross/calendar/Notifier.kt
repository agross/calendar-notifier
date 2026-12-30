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
    internal val updates by lazy { AppUpdates(this) }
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
                live.value = Snapshot(loadReminderState(prefs.getString("state", null)))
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
                commitReminderState(result, { prefs.edit().putString("state", it).commit() }) {
                    live.value = Snapshot(it, feed, now)
                }
                output.sync(before,result,pass.fired,feed.events,now)
            } catch(e: Exception) {
                Log.e("Calendar","Refreshing reminders",e)
                live.value = live.value.copy(error="Refresh failed · ${e.javaClass.simpleName}")
                wake(System.currentTimeMillis()+MIN)
            } finally { done?.invoke() }
        }
    }

    fun action(op: String, key: String, at: Long = 0, minutes: Int = 0, done: (() -> Unit)? = null) {
        refresh(op, done = done) { it.applyCommand(op, key, at, minutes) }
    }
}

internal fun loadReminderState(encoded: String?): State {
    val state = encoded?.let { codec.decodeFromString<State>(it) } ?: State()
    return state.copy(
        backup = state.backup.validate(),
        completed = state.completed.filterValues { it.cal != "local" },
        alerts = state.alerts.filterNot { it.event.cal == "local" },
        dismissed = state.dismissed.filterKeys { !it.startsWith("local:") }
    )
}

internal fun commitReminderState(state: State, write: (String) -> Boolean, publish: (State) -> Unit) {
    check(write(codec.encodeToString(state)))
    publish(state)
}

internal fun State.applyCommand(op: String, key: String, at: Long = 0, minutes: Int = 0): State {
    val alert = alerts.find { it.key == key } ?: return this
    fun replace(updated: Alert) = copy(alerts = alerts.map { if (it == alert) updated else it })
    if (op.startsWith("snooze:")) {
        val delay = op.substringAfter(':').toIntOrNull() ?: return this
        val target = SnoozePreset(delay).target(alert.event, System.currentTimeMillis(), config.profile(alert.event.cal))
            ?: return this
        return replace(alert.snooze(target))
    }
    return when (op) {
        "Dismiss" -> dismiss(alert)
        "Complete" -> complete(alert.event)
        "Snooze" -> {
            val recent = if (minutes == 0) config.recent else (listOf(minutes) + config.recent).distinct().take(6)
            replace(alert.snooze(at)).copy(backup = backup.copy(config = config.copy(recent = recent)))
        }
        "Silence", "Unsilence" -> replace(alert.copy(silent = op == "Silence"))
        else -> this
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
