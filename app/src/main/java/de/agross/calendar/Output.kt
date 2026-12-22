package de.agross.calendar

import android.app.*
import android.content.*
import android.graphics.Color
import android.media.*
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.service.notification.Condition
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.core.app.NotificationCompat
import java.util.concurrent.atomic.AtomicInteger

class Output(private val app: Notifier) {
    private val manager = app.getSystemService(NotificationManager::class.java)
    private val power = app.getSystemService(PowerManager::class.java)
    private val vibrator = app.getSystemService(VibratorManager::class.java).defaultVibrator
    private val handler = Handler(Looper.getMainLooper())
    private var player: TonePlayer? = null
    private var voice: TextToSpeech? = null
    private var playing: String? = null
    private val serial = AtomicInteger()

    private fun open(a: Alert, mode: String): PendingIntent {
        val target = if(mode == "ring") RingActivity::class.java else MainActivity::class.java
        return PendingIntent.getActivity(app,0,Intent(app,target).setAction(mode)
            .setData(Uri.fromParts("alert",a.key,null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun channel(color: String): String = manager.reminderChannel(color)

    fun sync(old: State, state: State, fired: List<Alert>, events: List<Event>, now: Long) {
        val c = state.config
        val active = state.alerts.filter { !it.delayed && it.count >= 0 }
        if(active.none { it.key == playing && !it.silent }) stop()
        val previous = manager.activeNotifications.filter { it.id == 1 }
        for(n in previous) if(active.none { it.key == n.tag }) manager.cancel(n.tag,1)
        runCatching { automate(c,events,now) }.onFailure { Log.w("Calendar","Applying notification policy",it) }
        if(!app.allowed(android.Manifest.permission.POST_NOTIFICATIONS)) return
        val group = c.grouped && active.size > 1
        val fresh = fired.map { it.key }.toSet()
        val ringing = fired.firstOrNull { !it.silent }
        val unlocked = power.isInteractive && !app.getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked
        for(a in active) {
            val e = a.event
            val p = c.profile(e.cal)
            val light = if(p.quiet.any { it.contains(now) && it.led }) "Off" else p.led
            val due = a.key in fresh && !a.silent
            val builder = NotificationCompat.Builder(app,channel(light))
                .setSmallIcon(R.drawable.bell).setCategory(Notification.CATEGORY_ALARM)
                .setContentTitle(e.title).setContentText("${e.calendar} · ${e.start.fmt("EEE HH:mm")}" +
                    if(a.silent) " · Silenced" else "")
                .setContentIntent(open(a,"alerts")).setDeleteIntent(app.command("Dismiss",a.key))
                .setOnlyAlertOnce(!due).setWhen(a.original)
            val choices = c.notificationActions(e, now)
            for (choice in choices) {
                val op = choice.command(a.silent)
                val intent = if (op == "snooze" || op == "custom") open(a, op) else app.command(op, a.key)
                val label = if (choice.kind == AlertKind.COMPLETE) "Dismiss all" else choice.title(a.silent)
                builder.addAction(0, label, intent)
            }
            if(group) builder.setGroup("calendar")
            if(due && a.key == ringing?.key && c.fullScreen(unlocked)) {
                // Android turns full-screen intents into heads-up banners while unlocked.
                if(!unlocked && manager.canUseFullScreenIntent()) {
                    builder.setFullScreenIntent(open(a,"ring"),true)
                } else if(unlocked && android.provider.Settings.canDrawOverlays(app) &&
                    manager.getNotificationChannel(channel(light)).importance >= NotificationManager.IMPORTANCE_HIGH &&
                    manager.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
                    runCatching {
                        app.startActivity(android.content.Intent(app,RingActivity::class.java)
                            .setAction("ring").setData(android.net.Uri.fromParts("alert",a.key,null))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP))
                    }.onFailure { Log.w("Calendar","Opening unlocked alert",it) }
                }
            }
            if(due || previous.none { it.tag == a.key } || a !in old.alerts || old.config != c ||
                choices != c.notificationActions(e, old.checked) ||
                group != (old.config.grouped && old.alerts.count { !it.delayed && it.count>=0 } > 1))
                manager.notify(a.key,1,builder.build())
        }
        if(group) manager.notify(2,NotificationCompat.Builder(app,channel("Off"))
            .setSmallIcon(R.drawable.bell).setGroup("calendar").setGroupSummary(true)
            .setContentTitle("${active.size} active alerts").setContentIntent(open(active.first(),"alerts"))
            .setOnlyAlertOnce(true).build()) else manager.cancel(2)
        ringing?.let { play(it,c.profile(it.event.cal),now) }
    }

    private fun automate(c: Config, events: List<Event>, now: Long) {
        fun match(text: String) = c.rules && events.any { it.matches(text,now) }
        if(match(c.plane) && app.allowed(android.Manifest.permission.POST_NOTIFICATIONS)) {
            val settings = PendingIntent.getActivity(app,0,Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS),
                PendingIntent.FLAG_IMMUTABLE)
            manager.notify(3,NotificationCompat.Builder(app,channel("Off")).setSmallIcon(R.drawable.bell)
                .setContentTitle("Airplane mode requested").setContentText("Open system settings to change it")
                .setOnlyAlertOnce(true).setContentIntent(settings).build())
        } else manager.cancel(3)
        if(!manager.isNotificationPolicyAccessGranted) return
        // Only change this application's own automatic rules. Never overwrite the user's filter.
        val mode = when {
            match(c.silent) -> NotificationManager.INTERRUPTION_FILTER_NONE
            match(c.alarms) -> NotificationManager.INTERRUPTION_FILTER_ALARMS
            match(c.priority) -> NotificationManager.INTERRUPTION_FILTER_PRIORITY
            else -> 0
        }
        val rules = manager.automaticZenRules
        for(filter in 2..4) {
            val uri = Uri.parse("condition://${app.packageName}/calendar/$filter")
            val existing = rules.entries.firstOrNull { it.value.conditionId == uri }
            if(existing == null && filter != mode) continue
            val id = existing?.key ?: manager.addAutomaticZenRule(AutomaticZenRule(
                "Calendar events",null,ComponentName(app,MainActivity::class.java),uri,null,filter,true))
            manager.setAutomaticZenRuleState(id,Condition(uri,"Calendar event",
                if(mode == filter) Condition.STATE_TRUE else Condition.STATE_FALSE))
        }
    }

    private fun stop() {
        serial.incrementAndGet()
        playing = null
        handler.post {
            player?.stop()
            player = null
            voice?.shutdown()
            voice = null
            vibrator.cancel()
        }
    }

    private fun play(a: Alert,p: Profile,now: Long) {
        stop()
        val quiet = p.quiet.filter { it.contains(now) }
        val generation = serial.get()
        playing = a.key
        if(manager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) return
        val ringer = app.getSystemService(AudioManager::class.java).ringerMode
        if(a.audible(p) && quiet.none { it.vibration } && p.vibration != "Off" && ringer != AudioManager.RINGER_MODE_SILENT) {
            vibrator.vibrateAlert(p.vibration)
        }
        if(quiet.any { it.sound } || p.volume == 0 || ringer != AudioManager.RINGER_MODE_NORMAL) return
        handler.post {
            if(generation != serial.get()) return@post
            if(p.speech) {
                voice = TextToSpeech(app) { status ->
                    if(status == TextToSpeech.SUCCESS && generation == serial.get()) {
                        voice?.speakAlert(p.speak(a.event,a.count,now), p.volume, a.key)
                    }
                }
            } else if(a.audible(p) && p.tone.isNotEmpty()) {
                val tone = TonePlayer(app, p, active = { generation == serial.get() })
                player = tone
                tone.play()
            }
        }
    }
}
