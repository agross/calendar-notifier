package de.agross.calendar

import android.Manifest.permission.READ_CALENDAR
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.provider.CalendarContract
import android.util.Log

/** Keep watching provider edits when the UI and its process are gone. */
class CalendarWatch : JobService() {
    companion object {
        private const val ID = 101

        fun register(context: Context, replace: Boolean = false) {
            val jobs = context.getSystemService(JobScheduler::class.java)
            if (!context.allowed(READ_CALENDAR)) {
                jobs.cancel(ID)
                return
            }
            if (!replace && jobs.getPendingJob(ID) != null) return
            val trigger = JobInfo.TriggerContentUri(
                CalendarContract.CONTENT_URI,
                JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS
            )
            val job = JobInfo.Builder(ID, ComponentName(context, CalendarWatch::class.java))
                .addTriggerContentUri(trigger)
                .setTriggerContentUpdateDelay(1000)
                .setTriggerContentMaxDelay(5000)
                .build()
            if (jobs.schedule(job) != JobScheduler.RESULT_SUCCESS) {
                Log.w("Calendar", "Could not register calendar change job")
            }
        }
    }

    override fun onStartJob(params: JobParameters): Boolean {
        // Content jobs are one-shot. Keep the process alive through the read.
        (application as Notifier).refresh("Calendar updated", done = {
            register(this, replace = true)
            jobFinished(params, false)
        })
        return true
    }

    override fun onStopJob(params: JobParameters) = false
}
