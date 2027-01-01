package com.sanchay.savings.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sanchay.savings.SanchayApplication
import com.sanchay.savings.widget.SavingsGlanceWidgetUpdater
import java.util.concurrent.TimeUnit

object CloudSyncScheduler {
    private const val UNIQUE_SYNC_WORK = "sanchay_auto_cloud_sync"

    fun schedulePeriodic(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<CloudSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_SYNC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_SYNC_WORK)
    }
}

class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SanchayApplication ?: return Result.success()
        val session = app.preferencesRepository.getPreferencesOnce().supabaseSession
        if (!session.isSignedIn) return Result.success()

        val result = app.supabaseSyncRepository.syncAll()
        return if (result.isSuccess) {
            runCatching { SavingsGlanceWidgetUpdater.updateAll(applicationContext) }
            Result.success()
        } else {
            Result.retry()
        }
    }
}
