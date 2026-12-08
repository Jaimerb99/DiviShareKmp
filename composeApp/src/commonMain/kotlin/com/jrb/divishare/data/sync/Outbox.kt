package com.jrb.divishare.data.sync

import com.jrb.divishare.data.datasource.local.db.dao.ExpenseDao
import com.jrb.divishare.data.datasource.local.db.dao.GroupDao
import com.jrb.divishare.data.datasource.local.db.dao.PendingOperationDao
import com.jrb.divishare.data.datasource.local.db.dao.SettlementDao
import com.jrb.divishare.data.datasource.local.db.entity.OperationType
import com.jrb.divishare.data.datasource.local.db.entity.PendingOperationEntity
import com.jrb.divishare.data.datasource.local.db.entity.SyncStates
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.domain.model.SyncStatus
import com.jrb.divishare.utils.nowMillis
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest

/** The changes made on the device that the server does not have yet, in the order they were made. */
class Outbox(
    private val dao: PendingOperationDao,
    private val groupDao: GroupDao,
    private val expenseDao: ExpenseDao,
    private val settlementDao: SettlementDao,
    private val session: SessionLocalDataSource
) {

    suspend fun enqueue(type: OperationType, entityId: String, groupId: String, payload: String = "") {
        val userId = session.getUserId() ?: return
        dao.insert(
            PendingOperationEntity(
                userId = userId, type = type.name, entityId = entityId, groupId = groupId,
                payload = payload, createdAt = nowMillis()
            )
        )
    }

    suspend fun runnable(userId: String): List<PendingOperationEntity> = dao.runnable(userId)

    suspend fun hasRunnable(userId: String): Boolean = dao.countRunnable(userId) > 0

    /** Rows with a change in the queue: a refresh from the server must not overwrite or bring them back. */
    suspend fun protectedIds(): Set<String> = dao.entityIds().toSet()

    suspend fun markSending(operation: PendingOperationEntity) = dao.markSending(operation.id)

    /** The attempt did not get through for lack of connection: the change waits for the next one. */
    suspend fun recordAttempt(operation: PendingOperationEntity) = dao.recordAttempt(operation.id)

    /**
     * Changes the body of a change that has not been sent yet, so editing something that was never uploaded does not
     * queue a second change. False when there is no such change waiting (or it is already being sent).
     */
    suspend fun amend(type: OperationType, entityId: String, transform: (String) -> String): Boolean {
        val waiting = dao.findWaiting(entityId, type.name) ?: return false
        return dao.replacePayload(waiting.id, transform(waiting.payload)) > 0
    }

    /** The body of a change that is still waiting, or null when there is none. */
    suspend fun waitingPayload(type: OperationType, entityId: String): String? = dao.findWaiting(entityId, type.name)?.payload

    /** The body of a change that has not reached the server, whatever state it is in. */
    suspend fun queuedPayload(type: OperationType, entityId: String): String? = dao.findQueued(entityId, type.name)?.payload

    /** Drops one kind of change that is still waiting without touching the others of the same row. */
    suspend fun cancelWaitingOf(type: OperationType, entityId: String) {
        dao.findWaiting(entityId, type.name)?.let { dao.delete(it.id) }
    }

    /** Puts a change that is still waiting behind everything queued so far, so it is sent after them. */
    suspend fun moveToEnd(type: OperationType, entityId: String) {
        val waiting = dao.findWaiting(entityId, type.name) ?: return
        dao.delete(waiting.id)
        enqueue(type, entityId, waiting.groupId, waiting.payload)
    }

    /**
     * Cancels what is waiting for [entityId]. True when the server never heard of it (its creation was among what
     * was cancelled and nothing else is on its way), so there is nothing to tell it afterwards.
     */
    suspend fun cancelWaiting(entityId: String, creation: OperationType): Boolean {
        val hadCreation = dao.waitingTypes(entityId).any { it == creation.name }
        dao.deleteWaiting(entityId)
        return hadCreation && dao.countFor(entityId) == 0
    }

    /** The server has the change; the row is marked as synced once nothing else is waiting for it. */
    suspend fun complete(operation: PendingOperationEntity) {
        dao.delete(operation.id)
        if (dao.countFor(operation.entityId) == 0) markRow(operation, SyncStates.SYNCED)
    }

    suspend fun fail(operation: PendingOperationEntity, error: String?) {
        dao.markFailed(operation.id, error)
        markRow(operation, SyncStates.FAILED)
    }

    suspend fun retryFailed(userId: String) {
        dao.failed(userId).forEach { markRow(it, SyncStates.PENDING) }
        dao.retryFailed(userId)
    }

    /** Drops the refused changes; returns the groups they were about, whose data must be asked for again. */
    suspend fun discardFailed(userId: String): Set<String> {
        val groups = dao.failed(userId).map { it.groupId }.toSet()
        dao.deleteFailed(userId)
        return groups
    }

    suspend fun discardOfOthers(userId: String) = dao.deleteOfOthers(userId)

    suspend fun clear() = dao.deleteAll()

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeStatus(): Flow<SyncStatus> = flow { emit(session.getUserId().orEmpty()) }.flatMapLatest { userId ->
        combine(dao.observePending(userId), dao.observeFailed(userId)) { pending, failed -> SyncStatus(pending, failed) }
    }

    private suspend fun markRow(operation: PendingOperationEntity, state: Int) {
        when (OperationType.valueOf(operation.type)) {
            OperationType.CREATE_GROUP, OperationType.UPDATE_GROUP, OperationType.ADD_MEMBERS ->
                groupDao.setSyncState(operation.entityId, state)
            OperationType.CREATE_EXPENSE, OperationType.UPDATE_EXPENSE, OperationType.UPLOAD_RECEIPT ->
                expenseDao.setSyncState(operation.entityId, state)
            OperationType.CREATE_SETTLEMENT -> settlementDao.setSyncState(operation.entityId, state)
            // The row is already gone from the device
            OperationType.DELETE_EXPENSE, OperationType.DELETE_SETTLEMENT -> Unit
        }
    }
}
