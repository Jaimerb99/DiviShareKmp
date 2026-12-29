package com.jrb.divishare.sync

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.jrb.divishare.domain.repo.Notice
import com.jrb.divishare.domain.repo.NoticeRepository
import com.jrb.divishare.platform.NoticePoller
import com.jrb.divishare.platform.deviceLanguageTag
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.mp.KoinPlatform
import java.util.concurrent.TimeUnit

private const val WORK_NAME = "divishare-notices"
private const val CHANNEL = "groups"
// The least that Android allows. It decides the exact moment, to save battery
private const val EVERY_MINUTES = 15L

/** What only the app knows: its icon for the notifications (MyApp) and whether it is in front (MainActivity). */
object NoticeSettings {
    var icon: Int = android.R.drawable.stat_notify_more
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

/** Asks the server what is new and shows it, one notification per group. */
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
        if (!NoticeSettings.isAppInFront) news.forEach { show(context, it) }
    }

    private fun show(context: Context, notice: Notice) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = if (deviceLanguageTag().startsWith("es")) "Tus grupos" else "Your groups"
            manager.createNotificationChannel(NotificationChannel(CHANNEL, name, NotificationManager.IMPORTANCE_DEFAULT))
            Notification.Builder(context, CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)?.setData(Uri.parse("divishare://group/${notice.groupId}"))
        val tap = open?.let { PendingIntent.getActivity(context, notice.groupId.hashCode(), it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
        val notification = builder
            .setSmallIcon(NoticeSettings.icon)
            .setContentTitle(notice.title)
            .setContentText(notice.body)
            .setStyle(Notification.BigTextStyle().bigText(notice.body))
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        // Without the permission the system simply does not show it
        manager.notify(notice.groupId.hashCode(), notification)
    }
}
