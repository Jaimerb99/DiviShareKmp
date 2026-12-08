package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

interface SyncRepository {

    fun observeStatus(): Flow<SyncStatus>

    /** Tries again the changes the server refused. */
    suspend fun retryFailed()

    /** Forgets the changes the server refused and goes back to what the server has. */
    suspend fun discardFailed()
}
