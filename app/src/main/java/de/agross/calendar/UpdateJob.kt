package de.agross.calendar

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.*
import android.content.Intent
import android.content.ComponentName
import android.content.Context
import android.util.Log
import kotlinx.coroutines.*

class UpdateJob : JobService() {
    companion object {
        private const val ID = 102

        fun schedule(context: Context) {
            try {
                val jobs = context.getSystemService(JobScheduler::class.java)
                if (jobs.getPendingJob(ID) != null) return
                val job = JobInfo.Builder(ID, ComponentName(context, UpdateJob::class.java))
                    .setPersisted(true)
                    .setPeriodic(24 * 60 * 60 * 1000L)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .build()
                check(jobs.schedule(job) == JobScheduler.RESULT_SUCCESS) { "JobScheduler rejected job $ID" }
                Log.i(UPDATE_LOG, "Scheduled daily GitHub check")
            } catch (e: RuntimeException) {
                Log.w(UPDATE_LOG, "Scheduling daily GitHub check failed", e)
            }
        }
    }

    private var running: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        running = CoroutineScope(Dispatchers.Main).launch {
            try {
                withContext(Dispatchers.IO) {
                    (application as Notifier).updates.checks.daily { offer ->
                        showUpdateNotification(offer?.version)
                    }
                }
            } catch (e: Exception) {
                ensureActive()
                Log.w(UPDATE_LOG, "Daily update job failed", e)
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        running?.cancel()
        return false
    }
}

private const val UPDATE_CHANNEL = "app-updates"
private const val UPDATE_NOTIFICATION = 102

internal fun Context.showUpdateNotification(version: String?) {
    val manager = getSystemService(NotificationManager::class.java)
    if (version == null) {
        manager.cancel(UPDATE_NOTIFICATION)
        return
    }
    if (!manager.areNotificationsEnabled()) return
    manager.createNotificationChannel(
        NotificationChannel(UPDATE_CHANNEL, "App updates", NotificationManager.IMPORTANCE_LOW)
    )
    val open = Intent(this, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    val notification = Notification.Builder(this, UPDATE_CHANNEL)
        .setSmallIcon(R.drawable.bell)
        .setContentTitle("Calendar Notifier $version available")
        .setContentText("Tap to review the update")
        .setContentIntent(PendingIntent.getActivity(this, UPDATE_NOTIFICATION, open, PendingIntent.FLAG_IMMUTABLE))
        .setOnlyAlertOnce(true)
        .setAutoCancel(true)
        .build()
    manager.notify(UPDATE_NOTIFICATION, notification)
}
