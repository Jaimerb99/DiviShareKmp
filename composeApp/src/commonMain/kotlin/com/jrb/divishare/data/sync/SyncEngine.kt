package com.jrb.divishare.data.sync

import com.jrb.divishare.data.datasource.local.db.entity.OperationType
import com.jrb.divishare.data.datasource.local.db.entity.PendingOperationEntity
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.remote.ApiException
import com.jrb.divishare.data.remote.apiJson
import com.jrb.divishare.data.remote.datasource.ExpenseRemoteDataSource
import com.jrb.divishare.data.remote.datasource.GroupRemoteDataSource
import com.jrb.divishare.data.remote.datasource.SettlementRemoteDataSource
import com.jrb.divishare.data.remote.dto.AddGroupMembersRequestDto
import com.jrb.divishare.data.remote.dto.ArchiveGroupRequestDto
import com.jrb.divishare.data.remote.dto.CreateExpenseRequestDto
import com.jrb.divishare.data.remote.dto.CreateGroupRequestDto
import com.jrb.divishare.data.remote.dto.CreateSettlementRequestDto
import com.jrb.divishare.data.remote.dto.PaymentReviewRequestDto
import com.jrb.divishare.data.remote.dto.UpdateExpenseRequestDto
import com.jrb.divishare.data.remote.dto.UpdateGroupRequestDto
import com.jrb.divishare.data.remote.dto.UploadReceiptRequestDto
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.UserRepository
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerializationException

private const val MIN_RETRY_MS = 15_000L
private const val MAX_RETRY_MS = 5 * 60_000L
private const val MAX_SERVER_FAILURES = 8

/** What happened to one queued change when it was sent. */
private sealed interface Step {
    data object Done : Step
    /** Not the change's fault (no connection, server busy): it stays in the queue. */
    data object Retry : Step
    /** The server will never accept it as it is. */
    data class Refused(val message: String?) : Step
}

/**
 * Sends the changes made on the device, oldest first, so what depends on something earlier (an expense in a group
 * created offline) always arrives after it. It stops at the first one that could not be sent for lack of
 * connection and keeps trying with growing pauses; the system is also asked to run it later with the app closed.
 */
class SyncEngine(
    private val outbox: Outbox,
    private val session: SessionLocalDataSource,
    private val groupRemote: GroupRemoteDataSource,
    private val expenseRemote: ExpenseRemoteDataSource,
    private val settlementRemote: SettlementRemoteDataSource,
    private val refresher: CacheRefresher,
    private val userRepository: UserRepository,
    private val background: BackgroundSync
) : SyncTrigger {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val drainLock = Mutex()
    private val loopLock = Mutex()
    private val wake = Channel<Unit>(Channel.CONFLATED)

    override fun requestSync() {
        scope.launch { runLoop() }
    }

    /** One pass over the queue; also what the system runs when it wakes the app up in the background. */
    suspend fun drain(): SyncOutcome = drainLock.withLock {
        val userId = activeUserId() ?: return SyncOutcome.COMPLETE
        var outcome = SyncOutcome.COMPLETE
        val refusedRows = mutableSetOf<String>()
        val refusedGroups = mutableSetOf<String>()
        val touchedGroups = linkedSetOf<String>()

        for (queued in outbox.runnable(userId)) {
            // What came after a refused change of the same row cannot work without it, nor anything of a group that could not
            // be created. The rest of the group has nothing to do with it and goes on
            if (queued.entityId in refusedRows || queued.groupId in refusedGroups) {
                outbox.fail(queued, null)
                continue
            }
            val operation = outbox.take(queued) ?: continue
            when (val step = send(operation)) {
                Step.Done -> {
                    outbox.complete(operation)
                    touchedGroups += operation.groupId
                }
                Step.Retry -> {
                    outbox.recordAttempt(operation)
                    outcome = SyncOutcome.RETRY_LATER
                    break
                }
                is Step.Refused -> {
                    outbox.fail(operation, step.message)
                    refusedRows += operation.entityId
                    if (operation.type == OperationType.CREATE_GROUP.name) refusedGroups += operation.groupId
                }
            }
        }

        if (touchedGroups.isNotEmpty()) refresher.refreshGroupData(touchedGroups)
        if (outcome == SyncOutcome.COMPLETE && !uploadPendingAvatar()) outcome = SyncOutcome.RETRY_LATER
        outcome
    }

    suspend fun retryFailed() {
        val userId = activeUserId() ?: return
        outbox.retryFailed(userId)
        requestSync()
    }

    suspend fun discardFailed() {
        val userId = activeUserId() ?: return
        refresher.reloadGroupData(outbox.discardFailed(userId))
    }

    private suspend fun runLoop() {
        val userId = activeUserId() ?: return
        if (!outbox.hasRunnable(userId) && !hasPendingAvatar()) return
        background.schedule()
        // A loop already running picks the news up by itself
        if (!loopLock.tryLock()) {
            wake.trySend(Unit)
            return
        }
        try {
            var pause = MIN_RETRY_MS
            while (true) {
                when (drain()) {
                    SyncOutcome.COMPLETE -> {
                        if (wake.tryReceive().isFailure) return
                        pause = MIN_RETRY_MS
                    }
                    SyncOutcome.RETRY_LATER -> {
                        withTimeoutOrNull(pause) { wake.receive() }
                        pause = (pause * 2).coerceAtMost(MAX_RETRY_MS)
                    }
                }
            }
        } finally {
            loopLock.unlock()
        }
    }

    // Accounts that only exist on this device have nothing to send: they are uploaded when activated
    private suspend fun activeUserId(): String? =
        if (session.isLocalAccount()) null else session.getUserId()

    private suspend fun hasPendingAvatar(): Boolean = userRepository.observeAvatarPending().first()

    /** False when the picture could not be sent for lack of connection. */
    private suspend fun uploadPendingAvatar(): Boolean {
        if (!hasPendingAvatar()) return true
        val result = userRepository.uploadPendingAvatar()
        return !(result is DiviResult.Error && result.error == DiviError.NetworkError)
    }

    private suspend fun send(operation: PendingOperationEntity): Step = try {
        execute(operation)
        Step.Done
    } catch (e: CancellationException) {
        throw e
    } catch (e: ApiException) {
        classify(operation, e)
    } catch (e: SerializationException) {
        Step.Refused(null)
    } catch (e: IllegalArgumentException) {
        Step.Refused(null)
    } catch (e: Exception) {
        Step.Retry
    }

    private suspend fun execute(operation: PendingOperationEntity) {
        val id = operation.entityId
        when (OperationType.valueOf(operation.type)) {
            OperationType.CREATE_GROUP -> groupRemote.createGroup(decode(operation, CreateGroupRequestDto.serializer()))
            OperationType.UPDATE_GROUP -> groupRemote.updateGroup(id, decode(operation, UpdateGroupRequestDto.serializer()))
            OperationType.ADD_MEMBERS -> groupRemote.addMembers(id, decode(operation, AddGroupMembersRequestDto.serializer()))
            OperationType.ARCHIVE_GROUP -> groupRemote.setArchived(id, decode(operation, ArchiveGroupRequestDto.serializer()))
            OperationType.REVIEW_PAYMENTS -> groupRemote.setPaymentReview(id, decode(operation, PaymentReviewRequestDto.serializer()))
            OperationType.CREATE_EXPENSE -> expenseRemote.createExpense(decode(operation, CreateExpenseRequestDto.serializer()))
            OperationType.UPDATE_EXPENSE -> expenseRemote.updateExpense(id, decode(operation, UpdateExpenseRequestDto.serializer()))
            OperationType.DELETE_EXPENSE -> expenseRemote.deleteExpense(id)
            OperationType.UPLOAD_RECEIPT -> expenseRemote.uploadReceipt(UploadReceiptRequestDto(id, operation.payload))
            OperationType.CREATE_SETTLEMENT -> settlementRemote.createSettlement(decode(operation, CreateSettlementRequestDto.serializer()))
            OperationType.CONFIRM_SETTLEMENT -> settlementRemote.confirmSettlement(id)
            OperationType.DELETE_SETTLEMENT -> settlementRemote.deleteSettlement(id)
        }
    }

    private fun <T> decode(operation: PendingOperationEntity, serializer: kotlinx.serialization.KSerializer<T>): T =
        apiJson.decodeFromString(serializer, operation.payload)

    private fun classify(operation: PendingOperationEntity, e: ApiException): Step {
        val status = e.status
        val type = OperationType.valueOf(operation.type)
        // An upload for an expense somebody deleted has nothing left to do
        val isDeletion = type == OperationType.DELETE_EXPENSE || type == OperationType.DELETE_SETTLEMENT ||
            type == OperationType.UPLOAD_RECEIPT || type == OperationType.CONFIRM_SETTLEMENT
        return when {
            // An earlier attempt got through even though its answer was lost
            status == HttpStatusCode.Conflict && type.isCreation -> Step.Done
            // Someone already deleted it: a payment taken back has nothing to confirm either
            status == HttpStatusCode.NotFound && isDeletion -> Step.Done
            // The server fails with this change every time: it steps aside instead of holding up all the ones behind it
            status == HttpStatusCode.InternalServerError && operation.attempts >= MAX_SERVER_FAILURES -> Step.Refused(e.serverMessage)
            status == HttpStatusCode.Unauthorized || status == HttpStatusCode.RequestTimeout ||
                status == HttpStatusCode.TooManyRequests || status.value >= 500 -> Step.Retry
            else -> Step.Refused(e.serverMessage)
        }
    }
}
