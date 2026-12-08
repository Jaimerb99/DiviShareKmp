package com.jrb.divishare.data.repo

import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.io.encoding.Base64
import com.jrb.divishare.data.datasource.local.db.dao.ExpenseDao
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.mapper.toDomain
import com.jrb.divishare.data.sync.CacheRefresher
import com.jrb.divishare.data.sync.SyncTrigger
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.ExpenseSettlement
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.ExpenseChanges
import com.jrb.divishare.domain.model.NewExpense
import com.jrb.divishare.domain.repo.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ExpenseRepositoryImpl(
    private val expenseDao: ExpenseDao,
    private val session: SessionLocalDataSource,
    private val ledger: LocalLedger,
    private val uploader: LocalDataUploader,
    private val refresher: CacheRefresher,
    private val trigger: SyncTrigger
) : ExpenseRepository {

    override fun observeExpenses(groupId: String): Flow<List<Expense>> =
        expenseDao.observeExpenses(groupId).map { expenses -> expenses.map { it.toDomain() } }

    override fun observeAllExpenses(): Flow<List<Expense>> =
        expenseDao.observeAll().map { expenses -> expenses.map { it.toDomain() } }

    override suspend fun getExpense(expenseId: String): Expense? =
        expenseDao.getExpense(expenseId)?.toDomain()

    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun getPendingReceipt(expenseId: String): ByteArray? =
        ledger.pendingReceipt(expenseId)?.let { runCatching { Base64.decode(it) }.getOrNull() }

    // Whatever was changed offline is sent first, so the refresh does not hide it
    override suspend fun refreshExpenses(groupId: String): DiviResult<Unit> = session.unlessLocal(uploader) {
        trigger.requestSync()
        refresher.refreshExpenses(groupId)
    }

    override suspend fun createExpense(expense: NewExpense): DiviResult<Unit> =
        DiviResult.Success(ledger.createExpense(expense))

    override suspend fun updateExpense(
        expenseId: String,
        groupId: String,
        changes: ExpenseChanges
    ): DiviResult<Unit> = DiviResult.Success(ledger.updateExpense(expenseId, groupId, changes))

    override suspend fun deleteExpense(expenseId: String): DiviResult<Unit> =
        when (ledger.deleteExpense(expenseId)) {
            ExpenseSettlement.PARTIAL -> DiviResult.Error(DiviError.ExpensePartlySettled)
            else -> DiviResult.Success(Unit)
        }
}
