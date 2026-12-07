package com.jrb.divishare.data.datasource.local.db.entity

/** Where a row stands against the server; stored as an Int so adding a column needs no conversion. */
object SyncStates {
    const val SYNCED = 0
    const val PENDING = 1
    const val FAILED = 2
}
