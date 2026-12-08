package com.jrb.divishare.data.sync

import com.jrb.divishare.data.datasource.local.db.dao.ExpenseDao
import com.jrb.divishare.data.datasource.local.db.dao.GroupDao
import com.jrb.divishare.data.datasource.local.db.dao.SettlementDao
import com.jrb.divishare.data.mapper.toEntity
import com.jrb.divishare.data.remote.datasource.ExpenseRemoteDataSource
import com.jrb.divishare.data.remote.datasource.GroupRemoteDataSource
import com.jrb.divishare.data.remote.datasource.SettlementRemoteDataSource
import com.jrb.divishare.data.remote.safeApiCall
import com.jrb.divishare.domain.model.DiviResult

/** Brings the cache up to date with the server, leaving alone whatever has a change waiting in the [Outbox]. */
class CacheRefresher(
    private val groupRemote: GroupRemoteDataSource,
    private val expenseRemote: ExpenseRemoteDataSource,
    private val settlementRemote: SettlementRemoteDataSource,
    private val groupDao: GroupDao,
    private val expenseDao: ExpenseDao,
    private val settlementDao: SettlementDao,
    private val outbox: Outbox
) {

    suspend fun refreshGroups(): DiviResult<Unit> = safeApiCall {
        val groups = groupRemote.getGroups()
        // Read after the answer arrives, so a change queued in the meantime is protected too
        groupDao.replaceAll(
            groups = groups.map { it.toEntity() },
            members = groups.flatMap { group -> group.members.map { it.toEntity() } },
            protectedIds = outbox.protectedIds()
        )
    }

    suspend fun refreshExpenses(groupId: String): DiviResult<Unit> = safeApiCall {
        val expenses = expenseRemote.getExpenses(groupId)
        expenseDao.replaceForGroup(
            groupId = groupId,
            expenses = expenses.map { it.toEntity() },
            splits = expenses.flatMap { expense -> expense.splits.map { it.toEntity() } },
            protectedIds = outbox.protectedIds()
        )
    }

    suspend fun refreshSettlements(groupId: String): DiviResult<Unit> = safeApiCall {
        val settlements = settlementRemote.getSettlements(groupId)
        settlementDao.replaceForGroup(groupId, settlements.map { it.toEntity() }, outbox.protectedIds())
    }

    /** Everything the device shows, for when it may have missed news. */
    suspend fun refreshAll() {
        refreshGroups()
        refreshGroupData(groupDao.ids())
    }

    suspend fun refreshGroupData(groupIds: Collection<String>) {
        refreshGroups()
        groupIds.forEach { groupId ->
            refreshExpenses(groupId)
            refreshSettlements(groupId)
        }
    }
}
