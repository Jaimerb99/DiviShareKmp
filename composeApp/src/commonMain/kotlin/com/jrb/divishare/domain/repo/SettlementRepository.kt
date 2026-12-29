package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.NewSettlement
import com.jrb.divishare.domain.model.PaymentOutcome
import com.jrb.divishare.domain.model.Settlement
import kotlinx.coroutines.flow.Flow

interface SettlementRepository {

    fun observeSettlements(groupId: String): Flow<List<Settlement>>

    /** Payments of every group kept on the device. */
    fun observeAllSettlements(): Flow<List<Settlement>>

    suspend fun createSettlement(settlement: NewSettlement): DiviResult<PaymentOutcome>

    /** Whoever is paid says that the money has arrived. Saying that it has not is deleting it. */
    suspend fun confirmSettlement(settlementId: String): DiviResult<PaymentOutcome>

    suspend fun deleteSettlement(settlementId: String): DiviResult<Unit>
}