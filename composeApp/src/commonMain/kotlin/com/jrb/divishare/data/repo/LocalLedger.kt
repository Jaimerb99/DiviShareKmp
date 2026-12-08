package com.jrb.divishare.data.repo

import com.jrb.divishare.data.mapper.toDomain
import com.jrb.divishare.domain.model.settlementOf
import com.jrb.divishare.domain.model.ExpenseSettlement
import com.jrb.divishare.data.datasource.local.db.dao.ExpenseDao
import com.jrb.divishare.data.datasource.local.db.dao.GroupDao
import com.jrb.divishare.data.datasource.local.db.dao.SettlementDao
import com.jrb.divishare.data.datasource.local.db.entity.ExpenseEntity
import com.jrb.divishare.data.datasource.local.db.entity.ExpenseSplitEntity
import com.jrb.divishare.data.datasource.local.db.entity.GroupEntity
import com.jrb.divishare.data.datasource.local.db.entity.GroupMemberEntity
import com.jrb.divishare.data.datasource.local.db.entity.OperationType
import com.jrb.divishare.data.datasource.local.db.entity.SettlementEntity
import com.jrb.divishare.data.datasource.local.db.entity.SyncStates
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.remote.apiJson
import com.jrb.divishare.data.remote.dto.AddGroupMembersRequestDto
import com.jrb.divishare.data.remote.dto.CreateExpenseRequestDto
import com.jrb.divishare.data.remote.dto.CreateExpenseSplitRequestDto
import com.jrb.divishare.data.remote.dto.CreateGroupRequestDto
import com.jrb.divishare.data.remote.dto.CreateMemberRequestDto
import com.jrb.divishare.data.remote.dto.CreateSettlementRequestDto
import com.jrb.divishare.data.remote.dto.UpdateExpenseRequestDto
import com.jrb.divishare.data.remote.dto.UpdateGroupRequestDto
import com.jrb.divishare.data.remote.dto.UserDto
import com.jrb.divishare.data.sync.Outbox
import com.jrb.divishare.data.sync.SyncTrigger
import com.jrb.divishare.domain.model.ExpenseChanges
import com.jrb.divishare.domain.model.NewExpense
import com.jrb.divishare.domain.model.NewMember
import com.jrb.divishare.domain.model.NewSettlement
import com.jrb.divishare.utils.generateUuid
import com.jrb.divishare.utils.nowMillis
import com.jrb.divishare.utils.toAmount
import kotlinx.coroutines.flow.first
import kotlinx.serialization.KSerializer

/**
 * Every write the person makes goes first to the device, with the ids the app generates, so it shows at once and
 * works without a connection. For an account that exists on the server the same change is also queued, with
 * those same ids, and sent when there is a connection; an account that only exists on the device uploads
 * everything when it is activated.
 */
class LocalLedger(
    private val groupDao: GroupDao,
    private val expenseDao: ExpenseDao,
    private val settlementDao: SettlementDao,
    private val session: SessionLocalDataSource,
    private val outbox: Outbox,
    private val trigger: SyncTrigger
) {

    suspend fun createGroup(groupId: String, name: String, currency: String, icon: String, others: List<NewMember>) =
        write {
            val now = nowMillis()
            val ownId = session.getUserId().orEmpty()
            val ownName = session.observeProfile().first()
                ?.let { runCatching { apiJson.decodeFromString(UserDto.serializer(), it) }.getOrNull() }?.name.orEmpty()
            val members = (listOf(NewMember(ownId, ownName)) + others).map { it to generateUuid() }

            queue(
                OperationType.CREATE_GROUP, groupId, groupId, CreateGroupRequestDto.serializer(),
                CreateGroupRequestDto(
                    id = groupId, name = name, currency = currency, icon = icon, createdAt = now,
                    initialMembers = members.map { (member, id) -> CreateMemberRequestDto(member.userId, member.name, id) }
                )
            )
            groupDao.upsertGroups(listOf(GroupEntity(groupId, name, currency, icon, ownId, now, now, state)))
            groupDao.upsertMembers(members.map { (member, id) -> member.toEntity(id, groupId, now) })
        }

    suspend fun updateGroup(groupId: String, name: String, icon: String) = write {
        // A group the server does not have yet is simply created with the new name and icon
        val merged = amend(OperationType.CREATE_GROUP, groupId, CreateGroupRequestDto.serializer()) {
            it.copy(name = name, icon = icon)
        } || amend(OperationType.UPDATE_GROUP, groupId, UpdateGroupRequestDto.serializer()) {
            UpdateGroupRequestDto(name, icon)
        }
        if (!merged) queue(OperationType.UPDATE_GROUP, groupId, groupId, UpdateGroupRequestDto.serializer(), UpdateGroupRequestDto(name, icon))
        groupDao.updateGroup(groupId, name, icon, nowMillis(), state)
    }

    suspend fun addMembers(groupId: String, members: List<NewMember>) = write {
        val now = nowMillis()
        val withIds = members.map { it to generateUuid() }
        val added = withIds.map { (member, id) -> CreateMemberRequestDto(member.userId, member.name, id) }
        val merged = amend(OperationType.CREATE_GROUP, groupId, CreateGroupRequestDto.serializer()) {
            it.copy(initialMembers = it.initialMembers + added)
        }
        if (!merged) queue(OperationType.ADD_MEMBERS, groupId, groupId, AddGroupMembersRequestDto.serializer(), AddGroupMembersRequestDto(added))
        groupDao.setSyncState(groupId, state)
        groupDao.upsertMembers(withIds.map { (member, id) -> member.toEntity(id, groupId, now) })
    }

    suspend fun createExpense(expense: NewExpense) = write {
        val now = nowMillis()
        val id = generateUuid()
        val splits = expense.splits.map { it to generateUuid() }
        queue(
            OperationType.CREATE_EXPENSE, id, expense.groupId, CreateExpenseRequestDto.serializer(),
            CreateExpenseRequestDto(
                id = id, groupId = expense.groupId, paidById = expense.paidById, description = expense.description,
                amount = expense.amountCents.toAmount(), category = expense.category, receiptUrl = expense.receiptUrl,
                createdAt = now,
                splits = splits.map { (split, splitId) ->
                    CreateExpenseSplitRequestDto(splitId, split.owedById, split.amountCents.toAmount(), split.percentage)
                }
            )
        )
        expense.receiptBase64?.let { attachReceipt(id, expense.groupId, it) }
        expenseDao.save(
            ExpenseEntity(
                id, expense.groupId, expense.paidById, expense.description, expense.amountCents,
                expense.category, expense.receiptUrl, now, now, state
            ),
            splits.map { (split, splitId) ->
                ExpenseSplitEntity(splitId, id, split.owedById, split.amountCents, split.percentage, now)
            }
        )
    }

    suspend fun updateExpense(expenseId: String, groupId: String, changes: ExpenseChanges) = write {
        val current = expenseDao.getExpense(expenseId)?.expense ?: return@write
        val now = nowMillis()
        val splits = changes.splits.map { it to generateUuid() }
        val requestSplits = splits.map { (split, splitId) ->
            CreateExpenseSplitRequestDto(splitId, split.owedById, split.amountCents.toAmount(), split.percentage)
        }
        // An expense the server does not have yet is created with the edited data instead of queuing an edit
        val merged = amend(OperationType.CREATE_EXPENSE, expenseId, CreateExpenseRequestDto.serializer()) {
            it.copy(
                description = changes.description, amount = changes.amountCents.toAmount(), category = changes.category,
                receiptUrl = changes.receiptUrl, splits = requestSplits
            )
        } || amend(OperationType.UPDATE_EXPENSE, expenseId, UpdateExpenseRequestDto.serializer()) {
            UpdateExpenseRequestDto(changes.description, changes.amountCents.toAmount(), changes.category, changes.receiptUrl, requestSplits)
        }
        if (!merged) {
            queue(
                OperationType.UPDATE_EXPENSE, expenseId, groupId, UpdateExpenseRequestDto.serializer(),
                UpdateExpenseRequestDto(changes.description, changes.amountCents.toAmount(), changes.category, changes.receiptUrl, requestSplits)
            )
        }
        // The edit must not reach the server after the picture and clear the address it sets
        syncReceipt(expenseId, groupId, changes.receiptBase64, changes.receiptUrl)
        expenseDao.save(
            current.copy(
                description = changes.description, amountCents = changes.amountCents, category = changes.category,
                receiptUrl = changes.receiptUrl, updatedAt = now, syncState = state
            ),
            splits.map { (split, splitId) ->
                ExpenseSplitEntity(splitId, expenseId, split.owedById, split.amountCents, split.percentage, now)
            }
        )
    }

    /** The picture of an expense that the server does not have yet, as base64. */
    suspend fun pendingReceipt(expenseId: String): String? = outbox.queuedPayload(OperationType.UPLOAD_RECEIPT, expenseId)

    /**
     * A paid-off expense only leaves the list and keeps counting in the balances; one nobody has paid is removed
     * and the balances change. When some have paid and others have not nothing is done: it says so.
     */
    suspend fun deleteExpense(expenseId: String): ExpenseSettlement = write {
        val groupId = expenseDao.getExpense(expenseId)?.expense?.groupId ?: return@write ExpenseSettlement.UNSETTLED
        val status = settlementOf(
            expenseId,
            expenseDao.getExpensesOf(groupId).map { it.toDomain() },
            settlementDao.getSettlementsOf(groupId).map { it.toDomain() }
        )
        if (status == ExpenseSettlement.PARTIAL) return@write status
        queueDeletion(OperationType.DELETE_EXPENSE, OperationType.CREATE_EXPENSE, expenseId, groupId)
        if (status == ExpenseSettlement.SETTLED) expenseDao.archive(expenseId, nowMillis()) else expenseDao.delete(expenseId)
        status
    }

    suspend fun createSettlement(settlement: NewSettlement) = write {
        val now = nowMillis()
        val id = generateUuid()
        queue(
            OperationType.CREATE_SETTLEMENT, id, settlement.groupId, CreateSettlementRequestDto.serializer(),
            CreateSettlementRequestDto(
                id = id, groupId = settlement.groupId, payerId = settlement.payerId, receiverId = settlement.receiverId,
                amount = settlement.amountCents.toAmount(), method = settlement.method, createdAt = now
            )
        )
        settlementDao.upsertSettlements(
            listOf(
                SettlementEntity(
                    id, settlement.groupId, settlement.payerId, settlement.receiverId,
                    settlement.amountCents, settlement.method, now, now, state
                )
            )
        )
    }

    suspend fun deleteSettlement(settlementId: String) = write {
        val groupId = settlementDao.groupOf(settlementId) ?: return@write
        queueDeletion(OperationType.DELETE_SETTLEMENT, OperationType.CREATE_SETTLEMENT, settlementId, groupId)
        settlementDao.delete(settlementId)
    }

    private suspend fun <T> write(block: suspend Write.() -> T): T {
        val write = Write(session.isLocalAccount())
        val result = write.block()
        if (!write.isLocal) trigger.requestSync()
        return result
    }

    /** Rows made for a server account wait to be sent; a local account has nothing to send. */
    private inner class Write(val isLocal: Boolean) {
        val state = if (isLocal) SyncStates.SYNCED else SyncStates.PENDING

        // The change goes into the queue before the rows are written: if the app dies in between, the server
        // still gets it, whereas rows without their change would never be sent
        suspend fun <T> queue(type: OperationType, entityId: String, groupId: String, serializer: KSerializer<T>, request: T) {
            if (!isLocal) outbox.enqueue(type, entityId, groupId, apiJson.encodeToString(serializer, request))
        }

        suspend fun queue(type: OperationType, entityId: String, groupId: String) {
            if (!isLocal) outbox.enqueue(type, entityId, groupId)
        }

        /** Rewrites a change still waiting in the queue; false when there is none, so a new one must be queued. */
        suspend fun <T> amend(type: OperationType, entityId: String, serializer: KSerializer<T>, change: (T) -> T): Boolean =
            !isLocal && outbox.amend(type, entityId) { json ->
                apiJson.encodeToString(serializer, change(apiJson.decodeFromString(serializer, json)))
            }

        /** The picture replaces one that is still waiting, if any; it is always sent after the expense itself. */
        suspend fun attachReceipt(expenseId: String, groupId: String, base64: String) {
            if (isLocal) return
            if (!outbox.amend(OperationType.UPLOAD_RECEIPT, expenseId) { base64 }) {
                outbox.enqueue(OperationType.UPLOAD_RECEIPT, expenseId, groupId, base64)
            }
        }

        suspend fun syncReceipt(expenseId: String, groupId: String, base64: String?, url: String?) {
            when {
                base64 != null -> attachReceipt(expenseId, groupId, base64)
                // The picture was removed: what was waiting to be uploaded is no longer wanted
                url == null && !isLocal -> outbox.cancelWaitingOf(OperationType.UPLOAD_RECEIPT, expenseId)
            }
            if (!isLocal) outbox.moveToEnd(OperationType.UPLOAD_RECEIPT, expenseId)
        }

        /** Deleting what was never sent just cancels it; anything else tells the server. */
        suspend fun queueDeletion(deletion: OperationType, creation: OperationType, entityId: String, groupId: String) {
            if (isLocal) return
            if (!outbox.cancelWaiting(entityId, creation)) outbox.enqueue(deletion, entityId, groupId)
        }
    }

    private fun NewMember.toEntity(id: String, groupId: String, now: Long) =
        GroupMemberEntity(id, groupId, userId, name, accountDeleted = false, leftAt = null, avatarUrl = null, updatedAt = now)
}
