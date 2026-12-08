package com.jrb.divishare.domain.model

/** How many changes made on this device are waiting for a connection and how many the server refused. */
data class SyncStatus(val pending: Int = 0, val failed: Int = 0)
