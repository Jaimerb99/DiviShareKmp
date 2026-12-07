package com.jrb.divishare.domain.model

/** Whether the server has a change made on this device: it waits for a connection, or it was refused. */
enum class SyncState { SYNCED, PENDING, FAILED }
