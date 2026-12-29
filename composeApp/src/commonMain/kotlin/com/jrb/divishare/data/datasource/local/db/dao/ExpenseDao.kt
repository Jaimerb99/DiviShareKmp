package com.jrb.divishare.data.datasource.local.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.jrb.divishare.data.datasource.local.db.entity.ExpenseEntity
import com.jrb.divishare.data.datasource.local.db.entity.ExpenseSplitEntity
import com.jrb.divishare.data.datasource.local.db.entity.ExpenseWithSplits
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Transaction
    @Query("SELECT * FROM expense_table WHERE groupId = :groupId ORDER BY createdAt DESC")
    fun observeExpenses(groupId: String): Flow<List<ExpenseWithSplits>>

    @Transaction
    @Query("SELECT * FROM expense_table")
    fun observeAll(): Flow<List<ExpenseWithSplits>>

    @Transaction
    @Query("SELECT * FROM expense_table WHERE id = :expenseId")
    suspend fun getExpense(expenseId: String): ExpenseWithSplits?

    @Transaction
    @Query("SELECT * FROM expense_table WHERE groupId = :groupId")
    suspend fun getExpensesOf(groupId: String): List<ExpenseWithSplits>

    @Query("UPDATE expense_table SET archivedAt = :now, updatedAt = :now WHERE id = :expenseId")
    suspend fun archive(expenseId: String, now: Long)

    @Query("UPDATE expense_table SET closedAt = :closedAt WHERE id IN (:ids)")
    suspend fun close(ids: List<String>, closedAt: Long)

    @Query("UPDATE expense_table SET closedAt = NULL WHERE groupId = :groupId AND closedAt = :closedAt")
    suspend fun reopen(groupId: String, closedAt: Long)

    @Upsert
    suspend fun upsertExpenses(expenses: List<ExpenseEntity>)

    @Upsert
    suspend fun upsertSplits(splits: List<ExpenseSplitEntity>)

    @Query("DELETE FROM expense_table WHERE groupId = :groupId AND id NOT IN (:keepIds)")
    suspend fun deleteForGroupExcept(groupId: String, keepIds: Set<String>)

    @Query("UPDATE expense_table SET syncState = :syncState WHERE id = :expenseId")
    suspend fun setSyncState(expenseId: String, syncState: Int)

    @Query("DELETE FROM expense_table WHERE id = :expenseId")
    suspend fun delete(expenseId: String)

    @Query("DELETE FROM expense_split_table WHERE expenseId = :expenseId")
    suspend fun deleteSplits(expenseId: String)

    // Used by accounts that only exist on this device
    @Transaction
    suspend fun save(expense: ExpenseEntity, splits: List<ExpenseSplitEntity>) {
        upsertExpenses(listOf(expense))
        deleteSplits(expense.id)
        upsertSplits(splits)
    }

    // Expenses with a change still waiting to be sent are [protectedIds] and stay as the device has them
    @Transaction
    suspend fun replaceForGroup(
        groupId: String,
        expenses: List<ExpenseEntity>,
        splits: List<ExpenseSplitEntity>,
        protectedIds: Set<String> = emptySet()
    ) {
        val fresh = expenses.filter { it.id !in protectedIds }
        val freshIds = fresh.map { it.id }.toSet()
        deleteForGroupExcept(groupId, protectedIds)
        upsertExpenses(fresh)
        upsertSplits(splits.filter { it.expenseId in freshIds })
    }
}