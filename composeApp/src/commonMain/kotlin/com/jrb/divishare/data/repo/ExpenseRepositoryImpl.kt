package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.db.dao.ExpenseDao
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.mapper.toDomain
import com.jrb.divishare.data.remote.createPlainClient
import com.jrb.divishare.data.remote.datasource.ExpenseRemoteDataSource
import com.jrb.divishare.data.remote.ensureSuccess
import com.jrb.divishare.data.remote.safeApiCall
import com.jrb.divishare.data.sync.CacheRefresher
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.ExpenseChanges
import com.jrb.divishare.domain.model.ExpenseSettlement
import com.jrb.divishare.domain.model.NewExpense
import com.jrb.divishare.domain.repo.ExpenseRepository
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ExpenseRepositoryImpl(
    private val expenseDao: ExpenseDao,
    private val ledger: LocalLedger,
    private val remote: ExpenseRemoteDataSource,
    private val refresher: CacheRefresher,
    private val session: SessionLocalDataSource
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

    // With a client of its own: the one of the API would send the session to whoever keeps the pictures
    override suspend fun downloadReceipt(url: String): DiviResult<ByteArray> = safeApiCall {
        createPlainClient().use { client -> client.get(url).ensureSuccess().bodyAsBytes() }
    }

    override suspend fun getDeleted(groupId: String): DiviResult<List<Expense>> =
        session.activatedOnly { safeApiCall { remote.getDeleted(groupId).map { it.toDomain() } } }

    override suspend fun restore(expense: Expense): DiviResult<Unit> = session.activatedOnly {
        safeApiCall { remote.restore(expense.id) }
            .also { if (it is DiviResult.Success) refresher.reloadGroupData(listOf(expense.groupId)) }
    }

    override suspend fun createExpense(expense: NewExpense): DiviResult<Unit> =
        DiviResult.Success(ledger.createExpense(expense))

    override suspend fun updateExpense(
        expenseId: String,
        groupId: String,
        changes: ExpenseChanges
    ): DiviResult<Unit> =
        ledger.updateExpense(expenseId, groupId, changes)?.let { DiviResult.Error(it) } ?: DiviResult.Success(Unit)

    override suspend fun deleteExpense(expenseId: String): DiviResult<Unit> =
        when (ledger.deleteExpense(expenseId)) {
            ExpenseSettlement.PARTIAL -> DiviResult.Error(DiviError.ExpensePartlySettled)
            else -> DiviResult.Success(Unit)
        }
}
