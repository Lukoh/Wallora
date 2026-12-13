package com.goforer.wallora.core.data.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.goforer.wallora.core.model.AutoWallpaperInterval
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

interface AutoWallpaperScheduler {
    fun schedulePeriodicAutoWallpaper(interval: AutoWallpaperInterval, wifiOnly: Boolean, identity: String)
    fun triggerInstantAutoWallpaper(wifiOnly: Boolean, identity: String)
    fun cancelAll()
}

@Singleton
class AutoWallpaperSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : AutoWallpaperScheduler {

    private val workManager: WorkManager
        get() = WorkManager.getInstance(context)

    override fun schedulePeriodicAutoWallpaper(
        interval: AutoWallpaperInterval,
        wifiOnly: Boolean,
        identity: String,
    ) {
        if (interval == AutoWallpaperInterval.OFF) {
            workManager.cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(
                if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
            )
            .setRequiresBatteryNotLow(true)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<AutoWallpaperWorker>(
            repeatInterval = interval.hours,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
        )
            .setInputData(androidx.work.workDataOf("session" to identity, "periodic" to true))
            .setConstraints(constraints)
            .addTag(WORK_TAG)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRequest,
        )
    }

    override fun triggerInstantAutoWallpaper(wifiOnly: Boolean, identity: String) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val instantRequest = OneTimeWorkRequestBuilder<AutoWallpaperWorker>()
            .setConstraints(constraints)
            .setInputData(androidx.work.workDataOf("session" to identity, "periodic" to false))
            .addTag(WORK_TAG)
            .build()

        workManager.enqueueUniqueWork(
            UNIQUE_INSTANT_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            instantRequest,
        )
    }

    override fun cancelAll() {
        workManager.cancelAllWorkByTag(WORK_TAG)
        workManager.cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
        workManager.cancelUniqueWork(UNIQUE_INSTANT_WORK_NAME)
    }

    companion object {
        const val UNIQUE_PERIODIC_WORK_NAME = "wallora_periodic_auto_wallpaper"
        private const val UNIQUE_INSTANT_WORK_NAME = "wallora_instant_auto_wallpaper"
        const val WORK_TAG = "wallora_auto_wallpaper_tag"
    }
}
