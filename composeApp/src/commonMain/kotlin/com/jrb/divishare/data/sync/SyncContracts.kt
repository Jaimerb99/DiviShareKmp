package com.jrb.divishare.data.sync

/** Asks for what was changed on the device to be sent to the server as soon as it can. */
interface SyncTrigger {
    fun requestSync()
}

/**
 * Lets the system run a sync later, even with the app closed, once there is a connection. Platforms that
 * cannot do that do nothing: the sync then runs the next time the app is open.
 */
interface BackgroundSync {
    fun schedule()
}

/** How a pass over the queued changes ended. */
enum class SyncOutcome { COMPLETE, RETRY_LATER }
