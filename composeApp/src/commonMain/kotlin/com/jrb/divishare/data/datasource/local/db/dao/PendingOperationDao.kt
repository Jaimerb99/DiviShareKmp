package com.jrb.divishare.data.datasource.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.jrb.divishare.data.datasource.local.db.entity.PendingOperationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingOperationDao {

    @Insert
    suspend fun insert(operation: PendingOperationEntity)

    @Query("SELECT * FROM pending_operation_table WHERE userId = :userId AND state = 0 ORDER BY id")
    suspend fun runnable(userId: String): List<PendingOperationEntity>

    @Query("SELECT COUNT(*) FROM pending_operation_table WHERE userId = :userId AND state = 0")
    suspend fun countRunnable(userId: String): Int

    @Query("SELECT COUNT(*) FROM pending_operation_table WHERE userId = :userId AND state = 0")
    fun observePending(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM pending_operation_table WHERE userId = :userId AND state = 1")
    fun observeFailed(userId: String): Flow<Int>

    @Query("SELECT DISTINCT entityId FROM pending_operation_table")
    suspend fun entityIds(): List<String>

    @Query("SELECT COUNT(*) FROM pending_operation_table WHERE entityId = :entityId")
    suspend fun countFor(entityId: String): Int

    @Query("SELECT * FROM pending_operation_table WHERE userId = :userId AND state = 1 ORDER BY id")
    suspend fun failed(userId: String): List<PendingOperationEntity>

    @Query("DELETE FROM pending_operation_table WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE pending_operation_table SET attempts = attempts + 1 WHERE id = :id")
    suspend fun recordAttempt(id: Long)

    @Query("UPDATE pending_operation_table SET state = 1, lastError = :error WHERE id = :id")
    suspend fun markFailed(id: Long, error: String?)

    @Query("UPDATE pending_operation_table SET state = 0, lastError = NULL WHERE userId = :userId AND state = 1")
    suspend fun retryFailed(userId: String)

    @Query("DELETE FROM pending_operation_table WHERE userId = :userId AND state = 1")
    suspend fun deleteFailed(userId: String)

    @Query("DELETE FROM pending_operation_table WHERE userId != :userId")
    suspend fun deleteOfOthers(userId: String)

    @Query("DELETE FROM pending_operation_table")
    suspend fun deleteAll()
}
