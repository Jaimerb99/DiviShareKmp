package com.jrb.divishare.data.datasource.local.db.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import com.jrb.divishare.data.datasource.local.db.entity.PendingOperationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingOperationDao {

    @Insert
    suspend fun insert(operation: PendingOperationEntity)

    @Query("SELECT * FROM pending_operation_table WHERE userId = :userId AND state != 1 ORDER BY id")
    suspend fun runnable(userId: String): List<PendingOperationEntity>

    @Query("SELECT COUNT(*) FROM pending_operation_table WHERE userId = :userId AND state != 1")
    suspend fun countRunnable(userId: String): Int

    @Query("SELECT COUNT(*) FROM pending_operation_table WHERE userId = :userId AND state != 1")
    fun observePending(userId: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM pending_operation_table WHERE userId = :userId AND state = 1")
    fun observeFailed(userId: String): Flow<Int>

    @Query("SELECT DISTINCT entityId FROM pending_operation_table")
    suspend fun entityIds(): List<String>

    @Query("SELECT COUNT(*) FROM pending_operation_table WHERE groupId = :groupId")
    suspend fun countOfGroup(groupId: String): Int

    @Query("SELECT COUNT(*) FROM pending_operation_table WHERE entityId = :entityId")
    suspend fun countFor(entityId: String): Int

    @Query("SELECT * FROM pending_operation_table WHERE userId = :userId AND state = 1 ORDER BY id")
    suspend fun failed(userId: String): List<PendingOperationEntity>

    @Query("DELETE FROM pending_operation_table WHERE id = :id")
    suspend fun delete(id: Long)

    // The attempt did not get through: it goes back to waiting
    @Query("UPDATE pending_operation_table SET attempts = attempts + 1, state = 0 WHERE id = :id")
    suspend fun recordAttempt(id: Long)

    @Query("UPDATE pending_operation_table SET state = 2 WHERE id = :id AND state != 1")
    suspend fun markSending(id: Long): Int

    @Query("SELECT * FROM pending_operation_table WHERE id = :id")
    suspend fun get(id: Long): PendingOperationEntity?

    @Query("SELECT * FROM pending_operation_table WHERE entityId = :entityId AND type = :type AND state = 0 ORDER BY id DESC LIMIT 1")
    suspend fun findWaiting(entityId: String, type: String): PendingOperationEntity?

    // In whatever state it is: waiting, being sent or refused, the picture is still on the device
    @Query("SELECT * FROM pending_operation_table WHERE entityId = :entityId AND type = :type ORDER BY id DESC LIMIT 1")
    suspend fun findQueued(entityId: String, type: String): PendingOperationEntity?

    // Only while it is still waiting, so a change never lands on one that is being sent
    @Query("UPDATE pending_operation_table SET payload = :payload WHERE id = :id AND state = 0")
    suspend fun replacePayload(id: Long, payload: String): Int

    @Query("DELETE FROM pending_operation_table WHERE entityId = :entityId AND state = 0")
    suspend fun deleteWaiting(entityId: String)

    @Query("UPDATE pending_operation_table SET state = 1, lastError = :error WHERE id = :id")
    suspend fun markFailed(id: Long, error: String?)

    @Query("UPDATE pending_operation_table SET state = 0, lastError = NULL WHERE userId = :userId AND state = 1")
    suspend fun retryFailed(userId: String)

    @Query("UPDATE pending_operation_table SET state = 0, attempts = 0, lastError = NULL WHERE entityId = :entityId AND state = 1")
    suspend fun reviveRefused(entityId: String)

    @Query("DELETE FROM pending_operation_table WHERE userId = :userId AND state = 1")
    suspend fun deleteFailed(userId: String)

    @Query("DELETE FROM pending_operation_table WHERE userId != :userId")
    suspend fun deleteOfOthers(userId: String)

    @Query("DELETE FROM pending_operation_table WHERE groupId = :groupId")
    suspend fun deleteOfGroup(groupId: String)

    @Query("DELETE FROM pending_operation_table")
    suspend fun deleteAll()
}
