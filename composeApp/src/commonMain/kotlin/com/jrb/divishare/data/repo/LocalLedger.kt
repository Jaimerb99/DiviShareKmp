package com.jrb.divishare.data.repo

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
        queue(OperationType.UPDATE_GROUP, groupId, groupId, UpdateGroupRequestDto.serializer(), UpdateGroupRequestDto(name, icon))
        groupDao.updateGroup(groupId, name, icon, nowMillis(), state)
    }

    suspend fun addMembers(groupId: String, members: List<NewMember>) = write {
        val now = nowMillis()
        val withIds = members.map { it to generateUuid() }
        queue(
            OperationType.ADD_MEMBERS, groupId, groupId, AddGroupMembersRequestDto.serializer(),
            AddGroupMembersRequestDto(withIds.map { (member, id) -> CreateMemberRequestDto(member.userId, member.name, id) })
        )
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
        queue(
            OperationType.UPDATE_EXPENSE, expenseId, groupId, UpdateExpenseRequestDto.serializer(),
            UpdateExpenseRequestDto(
                description = changes.description, amount = changes.amountCents.toAmount(), category = changes.category,
                receiptUrl = changes.receiptUrl,
                splits = splits.map { (split, splitId) ->
                    CreateExpenseSplitRequestDto(splitId, split.owedById, split.amountCents.toAmount(), split.percentage)
                }
            )
        )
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

    suspend fun deleteExpense(expenseId: String) = write {
        val groupId = expenseDao.getExpense(expenseId)?.expense?.groupId ?: return@write
        queue(OperationType.DELETE_EXPENSE, expenseId, groupId)
        expenseDao.delete(expenseId)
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
        queue(OperationType.DELETE_SETTLEMENT, settlementId, groupId)
        settlementDao.delete(settlementId)
    }

    private suspend fun write(block: suspend Write.() -> Unit) {
        val write = Write(session.isLocalAccount())
        write.block()
        if (!write.isLocal) trigger.requestSync()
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
    }

    private fun NewMember.toEntity(id: String, groupId: String, now: Long) =
        GroupMemberEntity(id, groupId, userId, name, accountDeleted = false, leftAt = null, avatarUrl = null, updatedAt = now)
}
