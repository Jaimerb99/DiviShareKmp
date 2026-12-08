package com.jrb.divishare.data.datasource.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.jrb.divishare.data.datasource.local.db.entity.SettlementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SettlementDao {

    @Query("SELECT * FROM settlement_table WHERE groupId = :groupId ORDER BY createdAt DESC")
    fun observeSettlements(groupId: String): Flow<List<SettlementEntity>>

    @Query("SELECT * FROM settlement_table WHERE groupId = :groupId")
    suspend fun getSettlementsOf(groupId: String): List<SettlementEntity>

    @Query("SELECT * FROM settlement_table")
    suspend fun getAll(): List<SettlementEntity>

    @Upsert
    suspend fun upsertSettlements(settlements: List<SettlementEntity>)

    @Query("DELETE FROM settlement_table WHERE groupId = :groupId AND id NOT IN (:keepIds)")
    suspend fun deleteForGroupExcept(groupId: String, keepIds: Set<String>)

    @Query("UPDATE settlement_table SET syncState = :syncState WHERE id = :settlementId")
    suspend fun setSyncState(settlementId: String, syncState: Int)

    @Query("SELECT groupId FROM settlement_table WHERE id = :settlementId")
    suspend fun groupOf(settlementId: String): String?

    @Query("DELETE FROM settlement_table WHERE id = :settlementId")
    suspend fun delete(settlementId: String)

    // Settlements with a change still waiting to be sent are [protectedIds] and stay as the device has them
    @Transaction
    suspend fun replaceForGroup(
        groupId: String,
        settlements: List<SettlementEntity>,
        protectedIds: Set<String> = emptySet()
    ) {
        deleteForGroupExcept(groupId, protectedIds)
        upsertSettlements(settlements.filter { it.id !in protectedIds })
    }
}