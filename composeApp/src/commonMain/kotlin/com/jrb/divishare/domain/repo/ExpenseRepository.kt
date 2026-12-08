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

    suspend fun refreshExpenses(groupId: String): DiviResult<Unit>

    suspend fun createExpense(expense: NewExpense): DiviResult<Unit>

    suspend fun updateExpense(expenseId: String, groupId: String, changes: ExpenseChanges): DiviResult<Unit>

    suspend fun deleteExpense(expenseId: String): DiviResult<Unit>
}