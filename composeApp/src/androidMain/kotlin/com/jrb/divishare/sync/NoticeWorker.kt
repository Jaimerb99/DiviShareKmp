package com.jrb.divishare.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.jrb.divishare.domain.repo.NoticeKind
import com.jrb.divishare.domain.repo.NoticeRepository
import com.jrb.divishare.platform.NoticePoller
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.mp.KoinPlatform
import java.util.concurrent.TimeUnit

private const val WORK_NAME = "divishare-notices"
// The least that Android allows. It decides the exact moment, to save battery
private const val EVERY_MINUTES = 15L

/** What only the app knows: its pictures for the notifications (MyApp) and whether it is in front (MainActivity). */
object NoticeSettings {
    var icon: Int = android.R.drawable.stat_notify_more
    var pictures: Map<NoticeKind, Int> = emptyMap()
    @Volatile var isAppInFront: Boolean = false
}

class WorkManagerNoticePoller(private val context: Context) : NoticePoller {
    override fun start() {
        val request = PeriodicWorkRequestBuilder<NoticeWorker>(EVERY_MINUTES, TimeUnit.MINUTES)
            .setInitialDelay(EVERY_MINUTES, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    override fun stop() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
}

class NoticeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        NoticeNews.tell(applicationContext)
        return Result.success()
    }
}

/** Asks the server what is new and shows it (NoticeCards.kt). */
object NoticeNews {
    // Firebase leaves about twenty seconds. What does not arrive in time is told by NoticeWorker
    private const val WAIT_MS = 15_000L

    /** Firebase says that there is something new. It blocks, so never from the main thread. */
    fun arrived(context: Context) {
        runBlocking { withTimeoutOrNull(WAIT_MS) { tell(context) } }
    }

    /** Firebase has given this phone another address. */
    fun addressChanged() {
        runBlocking { withTimeoutOrNull(WAIT_MS) { KoinPlatform.getKoin().get<NoticeRepository>().keep() } }
    }

    internal suspend fun tell(context: Context) {
        val news = KoinPlatform.getKoin().get<NoticeRepository>().takeNews()
        // Whoever has the app open is already seeing it
        if (!NoticeSettings.isAppInFront) news.forEach { NoticeCards.show(context, it) }
    }
}
