package com.rotelbridge.diagnostics

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context

class UpdateCheckJob : JobService() {
    private var worker: Thread? = null
    private var generation = 0L
    override fun onStartJob(params: JobParameters): Boolean {
        val token = ++generation
        worker = Thread {
            val result = UpdateCheck.run(applicationContext)
            android.os.Handler(mainLooper).post {
                if (token == generation) {
                    worker = null
                    getSharedPreferences("update_status", MODE_PRIVATE).edit()
                        .putString("result", result.name).apply()
                    jobFinished(params, false)
                }
            }
        }.also { it.start() }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean {
        generation++
        worker?.interrupt()
        worker = null
        return false
    }
    companion object {
        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
            if (scheduler.getPendingJob(6026) != null) return
            scheduler.schedule(JobInfo.Builder(6026, ComponentName(context, UpdateCheckJob::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .setPeriodic(24L * 60 * 60 * 1000)
                .build())
        }
    }
}
