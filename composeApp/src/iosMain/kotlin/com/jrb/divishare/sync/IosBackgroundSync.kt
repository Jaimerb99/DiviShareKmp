package com.jrb.divishare.sync

import com.jrb.divishare.data.sync.BackgroundSync
import com.jrb.divishare.data.sync.SyncEngine
import com.jrb.divishare.data.sync.SyncOutcome
import com.jrb.divishare.di.startKoinIfNeeded
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import platform.BackgroundTasks.BGAppRefreshTaskRequest
import platform.BackgroundTasks.BGTaskScheduler
import platform.Foundation.NSDate
import platform.Foundation.dateWithTimeIntervalSinceNow

// Must match BGTaskSchedulerPermittedIdentifiers in Info.plist
private const val SYNC_TASK_ID = "com.jrb.divishare.sync"
private const val EARLIEST_START_SECONDS = 15.0 * 60

/** Asks iOS to wake the app up later to send the queued changes; the system decides when it really happens. */
@OptIn(ExperimentalForeignApi::class)
class BgTaskBackgroundSync : BackgroundSync {

    override fun schedule() {
        val request = BGAppRefreshTaskRequest(identifier = SYNC_TASK_ID)
        request.earliestBeginDate = NSDate.dateWithTimeIntervalSinceNow(EARLIEST_START_SECONDS)
        BGTaskScheduler.sharedScheduler.submitTaskRequest(request, null)
    }
}

object IosBackgroundSync {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Called from the app's startup, before it finishes launching, as iOS requires. */
    fun register() {
        BGTaskScheduler.sharedScheduler.registerForTaskWithIdentifier(SYNC_TASK_ID, null) { task ->
            if (task == null) return@registerForTaskWithIdentifier
            val job = scope.launch {
                startKoinIfNeeded()
                val outcome = KoinPlatform.getKoin().get<SyncEngine>().drain()
                task.setTaskCompletedWithSuccess(outcome == SyncOutcome.COMPLETE)
            }
            task.expirationHandler = { job.cancel() }
            // The system runs a task once: the next one has to be asked for again
            BgTaskBackgroundSync().schedule()
        }
    }
}
