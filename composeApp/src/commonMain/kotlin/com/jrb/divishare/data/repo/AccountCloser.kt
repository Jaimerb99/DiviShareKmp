package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.db.dao.ExpenseDao
import com.jrb.divishare.data.datasource.local.db.dao.SettlementDao
import com.jrb.divishare.data.mapper.toDomain
import com.jrb.divishare.domain.model.computeBalances
import com.jrb.divishare.domain.model.finishedAmong
import com.jrb.divishare.domain.model.settledAccountsOf
import com.jrb.divishare.utils.nowMillis

/** Closes here what has been paid in full, as the server will do when it knows: without a connection it is seen at once. */
class AccountCloser(private val expenseDao: ExpenseDao, private val settlementDao: SettlementDao) {

    /** MUST be called with the outbox held, after the change is written. */
    suspend fun look(groupId: String) {
        hasClosed(groupId)
    }

    /** The same, saying whether something has just been closed. */
    suspend fun hasClosed(groupId: String): Boolean {
        val settlements = settlementDao.getSettlementsOf(groupId).map { it.toDomain() }
        if (settlements.isEmpty() && expenseDao.getExpensesOf(groupId).none { it.expense.closedAt != null }) return false
        val expenses = expenseDao.getExpensesOf(groupId).map { it.toDomain() }

        // One of its payments has been taken back: everything that was closed with it is open again
        val broken = settledAccountsOf(expenses.map { it.copy(archivedAt = null) }, settlements)
            .filter { account -> computeBalances(emptyList(), account.expenses, account.payments).values.any { it != 0L } }
            .map { it.closedAt }.toSet()
        broken.forEach {
            expenseDao.reopen(groupId, it)
            settlementDao.reopen(groupId, it)
        }

        fun Long?.kept() = this?.takeIf { it !in broken }
        val finished = finishedAmong(
            expenses.map { it.copy(closedAt = it.closedAt.kept()) }, settlements.map { it.copy(closedAt = it.closedAt.kept()) },
            used = settlements.mapNotNull { it.closedAt }.toSet(), now = nowMillis()
        )
        finished.forEach { account ->
            expenseDao.close(account.expenses.map { it.id }, account.closedAt)
            settlementDao.close(account.payments.map { it.id }, account.closedAt)
        }
        return finished.isNotEmpty()
    }
}
