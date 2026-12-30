package de.agross.calendar

import android.app.job.*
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
                withContext(Dispatchers.IO) { (application as Notifier).updates.checks.start().await() }
            } catch (e: Exception) {
                ensureActive()
                Log.w(UPDATE_LOG, "Background GitHub check failed", e)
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
