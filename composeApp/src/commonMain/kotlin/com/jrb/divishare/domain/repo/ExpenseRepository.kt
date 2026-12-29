package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.ExpenseChanges
import com.jrb.divishare.domain.model.NewExpense
import kotlinx.coroutines.flow.Flow

interface ExpenseRepository {

    fun observeExpenses(groupId: String): Flow<List<Expense>>

    /** Expenses of every group kept on the device. */
    fun observeAllExpenses(): Flow<List<Expense>>

    suspend fun getExpense(expenseId: String): Expense?

    /** The picture of an expense that has not been uploaded yet, as a JPEG. */
    suspend fun getPendingReceipt(expenseId: String): ByteArray?

    suspend fun createExpense(expense: NewExpense): DiviResult<Unit>

    suspend fun updateExpense(expenseId: String, groupId: String, changes: ExpenseChanges): DiviResult<Unit>

    suspend fun deleteExpense(expenseId: String): DiviResult<Unit>

    /** What has been deleted from the group lately, the newest first. Only the server knows it. */
    suspend fun getDeleted(groupId: String): DiviResult<List<Expense>>

    suspend fun restore(expense: Expense): DiviResult<Unit>

    /** The picture of a receipt that is on the server. */
    suspend fun downloadReceipt(url: String): DiviResult<ByteArray>
}
