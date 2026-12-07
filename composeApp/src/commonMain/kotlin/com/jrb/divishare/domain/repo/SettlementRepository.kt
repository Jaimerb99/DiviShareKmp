package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.NewSettlement
import com.jrb.divishare.domain.model.Settlement
import kotlinx.coroutines.flow.Flow

interface SettlementRepository {

    fun observeSettlements(groupId: String): Flow<List<Settlement>>

    suspend fun refreshSettlements(groupId: String): DiviResult<Unit>

    suspend fun createSettlement(settlement: NewSettlement): DiviResult<Unit>

    suspend fun deleteSettlement(settlementId: String): DiviResult<Unit>
}