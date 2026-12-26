package com.abuhaiba.widgets.widget

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.abuhaiba.widgets.data.WidgetRepository
import com.abuhaiba.widgets.engine.PrayerLiveNotifier
import com.abuhaiba.widgets.engine.WeatherEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class WidgetRefreshJobService : JobService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        scope.launch {
            runCatching {
                val repo = WidgetRepository(applicationContext)
                val settings = repo.globalSettings.value
                WeatherEngine.refreshWeather(applicationContext, settings)
                WidgetUpdater.updateAllWidgets(applicationContext)
                PrayerLiveNotifier.showOrUpdate(applicationContext, settings)
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        scope.cancel()
        return true
    }

    companion object {
        private const val JOB_ID = 8810
        private const val INTERVAL_MS = 15L * 60L * 1000L

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            if (scheduler.allPendingJobs.any { it.id == JOB_ID }) return
            val info = JobInfo.Builder(
                JOB_ID,
                ComponentName(context, WidgetRefreshJobService::class.java)
            )
                .setPeriodic(INTERVAL_MS)
                .setPersisted(true)
                .build()
            runCatching { scheduler.schedule(info) }
        }
    }
}
