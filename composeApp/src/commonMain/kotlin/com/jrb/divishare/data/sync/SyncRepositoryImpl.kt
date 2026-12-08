package com.jrb.divishare.data.sync

import com.jrb.divishare.domain.model.SyncStatus
import com.jrb.divishare.domain.repo.SyncRepository
import kotlinx.coroutines.flow.Flow

class SyncRepositoryImpl(
    private val outbox: Outbox,
    private val engine: SyncEngine
) : SyncRepository {

    override fun observeStatus(): Flow<SyncStatus> = outbox.observeStatus()

    override suspend fun retryFailed() = engine.retryFailed()

    override suspend fun discardFailed() = engine.discardFailed()
}
