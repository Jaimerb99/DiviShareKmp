package com.jrb.divishare.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.jrb.divishare.data.sync.BackgroundSync
import com.jrb.divishare.data.sync.SyncEngine
import com.jrb.divishare.data.sync.SyncOutcome
import org.koin.mp.KoinPlatform
import java.util.concurrent.TimeUnit

private const val WORK_NAME = "divishare-sync"
private const val BACKOFF_SECONDS = 30L

/** Asks Android to send the queued changes as soon as there is a connection, even if the app was closed. */
class WorkManagerBackgroundSync(private val context: Context) : BackgroundSync {

    override fun schedule() {
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        // One waiting job is enough: it sends everything queued when it runs
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
    }
}

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result =
        when (KoinPlatform.getKoin().get<SyncEngine>().drain()) {
            SyncOutcome.COMPLETE -> Result.success()
            SyncOutcome.RETRY_LATER -> Result.retry()
        }
}
