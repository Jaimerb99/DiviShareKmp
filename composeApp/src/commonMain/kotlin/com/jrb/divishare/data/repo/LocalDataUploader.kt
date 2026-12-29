package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.db.dao.ExpenseDao
import com.jrb.divishare.data.datasource.local.db.dao.GroupDao
import com.jrb.divishare.data.datasource.local.db.dao.SettlementDao
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.mapper.toEntity
import com.jrb.divishare.data.mapper.toItemDtos
import com.jrb.divishare.data.mapper.toPayerDtos
import com.jrb.divishare.data.remote.apiJson
import com.jrb.divishare.data.remote.datasource.ExpenseRemoteDataSource
import com.jrb.divishare.data.remote.datasource.GroupRemoteDataSource
import com.jrb.divishare.data.remote.datasource.SettlementRemoteDataSource
import com.jrb.divishare.data.remote.dto.ArchiveGroupRequestDto
import com.jrb.divishare.data.remote.dto.CreateExpenseRequestDto
import com.jrb.divishare.data.remote.dto.CreateExpenseSplitRequestDto
import com.jrb.divishare.data.remote.dto.CreateGroupRequestDto
import com.jrb.divishare.data.remote.dto.CreateMemberRequestDto
import com.jrb.divishare.data.remote.dto.CreateSettlementRequestDto
import com.jrb.divishare.data.remote.dto.ExpenseItemDto
import com.jrb.divishare.data.remote.dto.GroupDto
import com.jrb.divishare.data.remote.dto.PayerShareDto
import com.jrb.divishare.data.remote.dto.UpdateGroupRequestDto
import com.jrb.divishare.data.remote.safeApiCall
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.utils.toAmount
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable

@Serializable
internal class LocalSnapshot(val localUserId: String, val groups: List<LocalGroup>)

@Serializable
internal class LocalGroup(
    val id: String,
    val name: String,
    val currency: String,
    val icon: String,
    val createdAt: Long,
    val members: List<LocalMember>,
    val expenses: List<LocalExpense>,
    val settlements: List<LocalSettlement>,
    val isArchived: Boolean = false
)

@Serializable
internal class LocalMember(val id: String, val userId: String?, val name: String, val weight: Double = 1.0)

@Serializable
internal class LocalExpense(
    val id: String,
    val paidById: String,
    val description: String,
    val amountCents: Long,
    val category: String,
    val receiptUrl: String?,
    val createdAt: Long,
    val splits: List<LocalSplit>,
    val payers: List<PayerShareDto> = emptyList(),
    val items: List<ExpenseItemDto> = emptyList()
)

@Serializable
internal class LocalSplit(val id: String, val owedById: String, val amountCents: Long, val percentage: Double)

@Serializable
internal class LocalSettlement(
    val id: String,
    val payerId: String,
    val receiverId: String,
    val amountCents: Long,
    val method: String,
    val createdAt: Long
)

/**
 * Moves what was done with an account that only existed on this device to the real account.
 * The data is first kept aside ([keepForUpload]) because signing in lets the server cache replace it, then
 * uploaded ([uploadPending]) with the same ids it already has, so a repeated attempt never duplicates anything.
 */
class LocalDataUploader(
    private val groupDao: GroupDao,
    private val expenseDao: ExpenseDao,
    private val settlementDao: SettlementDao,
    private val session: SessionLocalDataSource,
    private val groupRemote: GroupRemoteDataSource,
    private val expenseRemote: ExpenseRemoteDataSource,
    private val settlementRemote: SettlementRemoteDataSource
) {
    private val mutex = Mutex()

    /** Called while the account is still local; does nothing when there is nothing to keep. */
    suspend fun keepForUpload() {
        val localUserId = session.getUserId() ?: return
        val expenses = expenseDao.observeAll().first()
        val settlements = settlementDao.getAll()
        val groups = groupDao.observeGroups().first().map { (group, members) ->
            LocalGroup(
                id = group.id,
                name = group.name,
                currency = group.currency,
                icon = group.icon,
                createdAt = group.createdAt,
                isArchived = group.isArchived,
                members = members.map { LocalMember(it.id, it.userId, it.name, it.weight) },
                expenses = expenses.filter { it.expense.groupId == group.id }.map { (expense, splits) ->
                    LocalExpense(
                        expense.id, expense.paidById, expense.description, expense.amountCents, expense.category,
                        expense.receiptUrl, expense.createdAt,
                        splits.map { LocalSplit(it.id, it.owedById, it.amountCents, it.percentage) },
                        expense.payers.toPayerDtos(), expense.items.toItemDtos()
                    )
                },
                settlements = settlements.filter { it.groupId == group.id }.map {
                    LocalSettlement(it.id, it.payerId, it.receiverId, it.amountCents, it.method, it.createdAt)
                }
            )
        }
        if (groups.isEmpty()) return
        session.savePendingSync(apiJson.encodeToString(LocalSnapshot.serializer(), LocalSnapshot(localUserId, groups)))
    }

    suspend fun uploadPending(): DiviResult<Unit> = mutex.withLock {
        val json = session.getPendingSync() ?: return DiviResult.Success(Unit)
        val snapshot = runCatching { apiJson.decodeFromString(LocalSnapshot.serializer(), json) }.getOrNull()
        if (snapshot == null) {
            session.clearPendingSync()
            return DiviResult.Success(Unit)
        }
        safeApiCall { upload(snapshot) }.also { if (it is DiviResult.Success) session.clearPendingSync() }
    }

    private suspend fun upload(snapshot: LocalSnapshot) {
        val onServer = groupRemote.getGroups().map { it.id }.toSet()
        snapshot.groups.filter { it.id !in onServer }.forEach { group ->
            groupRemote.createGroup(
                CreateGroupRequestDto(
                    id = group.id,
                    name = group.name,
                    currency = group.currency,
                    icon = group.icon,
                    createdAt = group.createdAt,
                    // The server adds the signed-in user as the first member by itself
                    initialMembers = group.members
                        .filter { it.userId != snapshot.localUserId }
                        .map { CreateMemberRequestDto(it.userId, it.name, weight = it.weight) }
                )
            )
        }

        val created = groupRemote.getGroups()
        val ownId = session.getUserId().orEmpty()
        snapshot.groups.forEach { group ->
            val serverGroup = created.firstOrNull { it.id == group.id } ?: return@forEach
            val memberIds = memberIdsOf(group, serverGroup, snapshot.localUserId, ownId)
            if (group.members.any { it.weight != 1.0 }) {
                val weights = group.members.mapNotNull { member -> memberIds[member.id]?.let { it to member.weight } }.toMap()
                groupRemote.updateGroup(group.id, UpdateGroupRequestDto(group.name, group.icon, weights))
            }
            if (group.isArchived) groupRemote.setArchived(group.id, ArchiveGroupRequestDto(true))
            uploadLedger(group, memberIds)
        }

        // The cache goes back to what the server has, now that it has everything
        val stored = groupRemote.getGroups()
        groupDao.replaceAll(stored.map { it.toEntity() }, stored.flatMap { group -> group.members.map { it.toEntity() } })
        snapshot.groups.forEach { group ->
            val expenses = expenseRemote.getExpenses(group.id)
            expenseDao.replaceForGroup(group.id, expenses.map { it.toEntity() }, expenses.flatMap { e -> e.splits.map { it.toEntity() } })
            settlementDao.replaceForGroup(group.id, settlementRemote.getSettlements(group.id).map { it.toEntity() })
        }
    }

    private suspend fun uploadLedger(group: LocalGroup, memberIds: Map<String, String>) {
        fun idOf(localId: String) = memberIds[localId] ?: localId

        val knownExpenses = expenseRemote.getExpenses(group.id).map { it.id }.toSet()
        group.expenses.filter { it.id !in knownExpenses }.forEach { expense ->
            expenseRemote.createExpense(
                CreateExpenseRequestDto(
                    id = expense.id,
                    groupId = group.id,
                    paidById = idOf(expense.paidById),
                    description = expense.description,
                    amount = expense.amountCents.toAmount(),
                    category = expense.category,
                    receiptUrl = expense.receiptUrl,
                    createdAt = expense.createdAt,
                    payers = expense.payers.map { it.copy(memberId = idOf(it.memberId)) },
                    items = expense.items.map { item -> item.copy(memberIds = item.memberIds.map(::idOf)) },
                    splits = expense.splits.map {
                        CreateExpenseSplitRequestDto(it.id, idOf(it.owedById), it.amountCents.toAmount(), it.percentage)
                    }
                )
            )
        }

        val knownSettlements = settlementRemote.getSettlements(group.id).map { it.id }.toSet()
        group.settlements.filter { it.id !in knownSettlements }.forEach { settlement ->
            settlementRemote.createSettlement(
                CreateSettlementRequestDto(
                    id = settlement.id,
                    groupId = group.id,
                    payerId = idOf(settlement.payerId),
                    receiverId = idOf(settlement.receiverId),
                    amount = settlement.amountCents.toAmount(),
                    method = settlement.method,
                    createdAt = settlement.createdAt
                )
            )
        }
    }

    // The server gives its own ids to the members: the signed-in user is found by the account, the people
    // who only have a name are paired by name in the order they were added.
    private fun memberIdsOf(group: LocalGroup, server: GroupDto, localUserId: String, ownId: String): Map<String, String> {
        val unclaimed = server.members.filter { it.userId == null }.toMutableList()
        val ids = mutableMapOf<String, String>()
        group.members.forEach { member ->
            val match = when (member.userId) {
                localUserId -> server.members.firstOrNull { it.userId == ownId }
                null -> unclaimed.firstOrNull { it.name == member.name }?.also { unclaimed.remove(it) }
                else -> server.members.firstOrNull { it.userId == member.userId }
            }
            if (match != null) ids[member.id] = match.id
        }
        return ids
    }
}
