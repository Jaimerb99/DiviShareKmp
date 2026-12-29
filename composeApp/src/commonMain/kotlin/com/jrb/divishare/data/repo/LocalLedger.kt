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
import com.jrb.divishare.data.mapper.itemsToJson
import com.jrb.divishare.data.mapper.payersToJson
import com.jrb.divishare.data.mapper.toDomain
import com.jrb.divishare.data.mapper.toDto
import com.jrb.divishare.data.remote.apiJson
import com.jrb.divishare.data.remote.dto.AddGroupMembersRequestDto
import com.jrb.divishare.data.remote.dto.ArchiveGroupRequestDto
import com.jrb.divishare.data.remote.dto.CreateExpenseRequestDto
import com.jrb.divishare.data.remote.dto.CreateExpenseSplitRequestDto
import com.jrb.divishare.data.remote.dto.CreateGroupRequestDto
import com.jrb.divishare.data.remote.dto.CreateMemberRequestDto
import com.jrb.divishare.data.remote.dto.CreateSettlementRequestDto
import com.jrb.divishare.data.remote.dto.PaymentReviewRequestDto
import com.jrb.divishare.data.remote.dto.UpdateExpenseRequestDto
import com.jrb.divishare.data.remote.dto.UpdateGroupRequestDto
import com.jrb.divishare.data.remote.dto.UserDto
import com.jrb.divishare.data.sync.Outbox
import com.jrb.divishare.data.sync.SyncTrigger
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.ExpenseChanges
import com.jrb.divishare.domain.model.ExpenseSettlement
import com.jrb.divishare.domain.model.ImportedEntries
import com.jrb.divishare.domain.model.NewExpense
import com.jrb.divishare.domain.model.NewMember
import com.jrb.divishare.domain.model.NewSettlement
import com.jrb.divishare.domain.model.PaymentOutcome
import com.jrb.divishare.domain.model.SettlementMethod
import com.jrb.divishare.domain.model.settlementOf
import com.jrb.divishare.utils.generateUuid
import com.jrb.divishare.utils.nowMillis
import com.jrb.divishare.utils.toAmount
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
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
    private val closer = AccountCloser(expenseDao, settlementDao)

    suspend fun createGroup(groupId: String, name: String, currency: String, icon: String, others: List<NewMember>) =
        write { addGroup(groupId, name, currency, icon, others, nowMillis()) }

    /** A whole group brought from another app, with everything it already had. */
    suspend fun importGroup(groupId: String, name: String, currency: String, icon: String, others: List<NewMember>, entries: (List<String>) -> ImportedEntries) = write {
        val memberIds = addGroup(groupId, name, currency, icon, others, nowMillis())
        val (expenses, payments) = entries(memberIds)
        expenses.forEach { addExpense(it) }
        payments.forEach { (payment, createdAt) -> addSettlement(payment, createdAt) }
        closer.look(groupId)
    }

    suspend fun updateGroup(groupId: String, name: String, icon: String) = write {
        // A group the server does not have yet is simply created with the new name and icon
        val merged = amend(OperationType.CREATE_GROUP, groupId, CreateGroupRequestDto.serializer()) {
            it.copy(name = name, icon = icon)
        } || amend(OperationType.UPDATE_GROUP, groupId, UpdateGroupRequestDto.serializer()) {
            it.copy(name = name, icon = icon)
        }
        if (!merged) queue(OperationType.UPDATE_GROUP, groupId, groupId, UpdateGroupRequestDto.serializer(), UpdateGroupRequestDto(name, icon))
        groupDao.updateGroup(groupId, name, icon, nowMillis(), state)
    }

    /** The usual split of the group: what falls to each of its members, by id. */
    suspend fun setWeights(groupId: String, weights: Map<String, Double>) = write {
        val group = groupDao.observeGroup(groupId).first()?.group ?: return@write
        val merged = amend(OperationType.CREATE_GROUP, groupId, CreateGroupRequestDto.serializer()) { request ->
            request.copy(initialMembers = request.initialMembers.map { it.copy(weight = weights[it.id] ?: it.weight) })
        } || amend(OperationType.UPDATE_GROUP, groupId, UpdateGroupRequestDto.serializer()) { it.copy(weights = weights) }
        if (merged) {
            // It may include somebody added to the group after it: it goes behind them
            outbox.moveToEnd(OperationType.UPDATE_GROUP, groupId)
        } else {
            queue(OperationType.UPDATE_GROUP, groupId, groupId, UpdateGroupRequestDto.serializer(), UpdateGroupRequestDto(group.name, group.icon, weights))
        }
        weights.forEach { (memberId, weight) -> groupDao.setWeight(memberId, weight) }
        groupDao.setSyncState(groupId, state)
    }

    suspend fun setArchived(groupId: String, isArchived: Boolean) = write {
        val request = ArchiveGroupRequestDto(isArchived)
        val merged = amend(OperationType.ARCHIVE_GROUP, groupId, ArchiveGroupRequestDto.serializer()) { request }
        if (!merged) queue(OperationType.ARCHIVE_GROUP, groupId, groupId, ArchiveGroupRequestDto.serializer(), request)
        groupDao.setArchived(groupId, isArchived, state)
    }

    /** Whether this person wants to confirm the payments that others say they have made to them. */
    suspend fun setReviewsPayments(groupId: String, reviews: Boolean) = write {
        val request = PaymentReviewRequestDto(reviews)
        val merged = amend(OperationType.REVIEW_PAYMENTS, groupId, PaymentReviewRequestDto.serializer()) { request }
        if (!merged) queue(OperationType.REVIEW_PAYMENTS, groupId, groupId, PaymentReviewRequestDto.serializer(), request)
        groupDao.setReviewsPayments(groupId, session.getUserId().orEmpty(), reviews)
        groupDao.setSyncState(groupId, state)
    }

    suspend fun addMembers(groupId: String, members: List<NewMember>) = write {
        val now = nowMillis()
        val withIds = members.map { it to generateUuid() }
        // Like whoever has the smallest part: with 60 and 40, a 1 would be nothing
        val weight = groupDao.observeGroup(groupId).first()?.members.orEmpty().filter { it.leftAt == null && it.weight > 0 }.minOfOrNull { it.weight } ?: 1.0
        val added = withIds.map { (member, id) -> CreateMemberRequestDto(member.userId, member.name, id, weight) }
        val merged = amend(OperationType.CREATE_GROUP, groupId, CreateGroupRequestDto.serializer()) {
            it.copy(initialMembers = it.initialMembers + added)
        }
        if (!merged) queue(OperationType.ADD_MEMBERS, groupId, groupId, AddGroupMembersRequestDto.serializer(), AddGroupMembersRequestDto(added))
        groupDao.setSyncState(groupId, state)
        groupDao.upsertMembers(withIds.map { (member, id) -> member.toEntity(id, groupId, now).copy(weight = weight) })
    }

    suspend fun createExpense(expense: NewExpense) = write {
        addExpense(expense)
        closer.look(expense.groupId)
    }

    private suspend fun Write.addExpense(expense: NewExpense) {
        val now = nowMillis()
        val date = expense.createdAt ?: now
        val id = generateUuid()
        val splits = expense.splits.map { it to generateUuid() }
        queue(
            OperationType.CREATE_EXPENSE, id, expense.groupId, CreateExpenseRequestDto.serializer(),
            CreateExpenseRequestDto(
                id = id, groupId = expense.groupId, paidById = expense.paidById, description = expense.description,
                amount = expense.amountCents.toAmount(), category = expense.category, receiptUrl = expense.receiptUrl,
                createdAt = date, repeat = expense.repeat?.name, timeZone = expense.repeat?.let { TimeZone.currentSystemDefault().id },
                payers = expense.payers.map { it.toDto() }, items = expense.items.map { it.toDto() },
                splits = splits.map { (split, splitId) ->
                    CreateExpenseSplitRequestDto(splitId, split.owedById, split.amountCents.toAmount(), split.percentage)
                }
            )
        )
        expense.receiptBase64?.let { attachReceipt(id, expense.groupId, it) }
        expenseDao.save(
            ExpenseEntity(
                id, expense.groupId, expense.paidById, expense.description, expense.amountCents,
                expense.category, expense.receiptUrl, date, now, state,
                payers = expense.payers.map { it.toDto() }.payersToJson(), items = expense.items.map { it.toDto() }.itemsToJson()
            ),
            splits.map { (split, splitId) ->
                ExpenseSplitEntity(splitId, id, split.owedById, split.amountCents, split.percentage, now)
            }
        )
    }

    /** Null when it is done. It cannot be when somebody else has deleted the expense, or has paid the last of it. */
    suspend fun updateExpense(expenseId: String, groupId: String, changes: ExpenseChanges): DiviError? = write {
        val current = expenseDao.getExpense(expenseId)?.expense ?: return@write DiviError.ExpenseGone
        if (current.closedAt != null) return@write DiviError.ExpenseClosed
        val now = nowMillis()
        val splits = changes.splits.map { it to generateUuid() }
        val requestSplits = splits.map { (split, splitId) ->
            CreateExpenseSplitRequestDto(splitId, split.owedById, split.amountCents.toAmount(), split.percentage)
        }
        val payers = changes.payers.map { it.toDto() }
        val items = changes.items.map { it.toDto() }
        val edit = UpdateExpenseRequestDto(
            changes.paidById, changes.description, changes.amountCents.toAmount(), changes.category, changes.receiptUrl,
            changes.createdAt ?: current.createdAt, payers, items, requestSplits
        )
        // An expense the server does not have yet is created with the edited data instead of queuing an edit
        val isCreatedSo = amend(OperationType.CREATE_EXPENSE, expenseId, CreateExpenseRequestDto.serializer()) {
            it.copy(
                paidById = changes.paidById, description = changes.description, amount = changes.amountCents.toAmount(), category = changes.category,
                receiptUrl = changes.receiptUrl, createdAt = changes.createdAt ?: it.createdAt, payers = payers, items = items, splits = requestSplits
            )
        }
        // An earlier edit that was refused along with the creation would undo this one
        if (isCreatedSo) outbox.cancelWaitingOf(OperationType.UPDATE_EXPENSE, expenseId)
        val merged = isCreatedSo || amend(OperationType.UPDATE_EXPENSE, expenseId, UpdateExpenseRequestDto.serializer()) { edit }
        if (merged) {
            // It may now include somebody added to the group after it: it goes behind them
            outbox.moveToEnd(OperationType.CREATE_EXPENSE, expenseId)
            outbox.moveToEnd(OperationType.UPDATE_EXPENSE, expenseId)
        } else {
            queue(OperationType.UPDATE_EXPENSE, expenseId, groupId, UpdateExpenseRequestDto.serializer(), edit)
        }
        // The edit must not reach the server after the picture and clear the address it sets
        syncReceipt(expenseId, groupId, changes.receiptBase64, changes.receiptUrl)
        expenseDao.save(
            current.copy(
                paidById = changes.paidById, description = changes.description, amountCents = changes.amountCents, category = changes.category,
                receiptUrl = changes.receiptUrl, createdAt = changes.createdAt ?: current.createdAt, updatedAt = now, syncState = state,
                payers = payers.payersToJson(), items = items.itemsToJson()
            ),
            splits.map { (split, splitId) ->
                ExpenseSplitEntity(splitId, expenseId, split.owedById, split.amountCents, split.percentage, now)
            }
        )
        closer.look(groupId)
        null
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
        closer.look(groupId)
        status
    }

    suspend fun createSettlement(settlement: NewSettlement): PaymentOutcome = write {
        val mustConfirm = addSettlement(settlement, nowMillis())
        val hasClosed = closer.hasClosed(settlement.groupId)
        when {
            mustConfirm -> PaymentOutcome.TO_CONFIRM
            hasClosed -> PaymentOutcome.ACCOUNT_CLOSED
            else -> PaymentOutcome.NOTED
        }
    }

    /** Whoever is paid says that the money has arrived. */
    suspend fun confirmSettlement(settlementId: String): PaymentOutcome = write {
        val groupId = settlementDao.groupOf(settlementId) ?: return@write PaymentOutcome.NOTED
        outbox.reviveRefused(settlementId)
        queue(OperationType.CONFIRM_SETTLEMENT, settlementId, groupId)
        settlementDao.confirm(settlementId, state)
        if (closer.hasClosed(groupId)) PaymentOutcome.ACCOUNT_CLOSED else PaymentOutcome.NOTED
    }

    // True when whoever is paid has to confirm it before it counts, as the server will say too
    private suspend fun Write.addSettlement(settlement: NewSettlement, createdAt: Long): Boolean {
        val group = groupDao.observeGroup(settlement.groupId).first()?.toDomain()
        val mustConfirm = !isLocal && settlement.method != SettlementMethod.WAIVED &&
                group?.mustConfirm(settlement.receiverId, session.getUserId()) == true
        val id = generateUuid()
        queue(
            OperationType.CREATE_SETTLEMENT, id, settlement.groupId, CreateSettlementRequestDto.serializer(),
            CreateSettlementRequestDto(
                id = id, groupId = settlement.groupId, payerId = settlement.payerId, receiverId = settlement.receiverId,
                amount = settlement.amountCents.toAmount(), method = settlement.method, createdAt = createdAt
            )
        )
        settlementDao.upsertSettlements(
            listOf(
                SettlementEntity(
                    id, settlement.groupId, settlement.payerId, settlement.receiverId,
                    settlement.amountCents, settlement.method, createdAt, nowMillis(), state, isPending = mustConfirm
                )
            )
        )
        return mustConfirm
    }

    suspend fun deleteSettlement(settlementId: String) = write {
        val groupId = settlementDao.groupOf(settlementId) ?: return@write
        // Saying that it had arrived is no longer worth sending
        if (!isLocal) outbox.cancelWaitingOf(OperationType.CONFIRM_SETTLEMENT, settlementId)
        queueDeletion(OperationType.DELETE_SETTLEMENT, OperationType.CREATE_SETTLEMENT, settlementId, groupId)
        settlementDao.delete(settlementId)
        closer.look(groupId)
    }

    // Returns the ids of the members: whoever creates it first, and then the others in their order
    private suspend fun Write.addGroup(groupId: String, name: String, currency: String, icon: String, others: List<NewMember>, now: Long): List<String> {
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
        return members.map { (_, id) -> id }
    }

    private suspend fun <T> write(block: suspend Write.() -> T): T {
        val write = Write(session.isLocalAccount())
        val result = outbox.exclusive { write.block() }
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
        suspend fun <T> amend(type: OperationType, entityId: String, serializer: KSerializer<T>, change: (T) -> T): Boolean {
            if (isLocal) return false
            outbox.reviveRefused(entityId)
            return outbox.amend(type, entityId) { json ->
                apiJson.encodeToString(serializer, change(apiJson.decodeFromString(serializer, json)))
            }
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
            outbox.reviveRefused(entityId)
            if (!outbox.cancelWaiting(entityId, creation)) outbox.enqueue(deletion, entityId, groupId)
        }
    }

    private fun NewMember.toEntity(id: String, groupId: String, now: Long) =
        GroupMemberEntity(id, groupId, userId, name, accountDeleted = false, leftAt = null, avatarUrl = null, updatedAt = now)
}
