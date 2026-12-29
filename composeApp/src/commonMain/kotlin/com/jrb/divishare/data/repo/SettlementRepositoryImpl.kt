package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.db.dao.SettlementDao
import com.jrb.divishare.data.mapper.toDomain
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.NewSettlement
import com.jrb.divishare.domain.model.PaymentOutcome
import com.jrb.divishare.domain.model.Settlement
import com.jrb.divishare.domain.repo.SettlementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettlementRepositoryImpl(
    private val settlementDao: SettlementDao,
    private val ledger: LocalLedger
) : SettlementRepository {

    override fun observeSettlements(groupId: String): Flow<List<Settlement>> =
        settlementDao.observeSettlements(groupId).map { settlements -> settlements.map { it.toDomain() } }

    override fun observeAllSettlements(): Flow<List<Settlement>> =
        settlementDao.observeAll().map { settlements -> settlements.map { it.toDomain() } }

    override suspend fun createSettlement(settlement: NewSettlement): DiviResult<PaymentOutcome> =
        DiviResult.Success(ledger.createSettlement(settlement))

    override suspend fun confirmSettlement(settlementId: String): DiviResult<PaymentOutcome> =
        DiviResult.Success(ledger.confirmSettlement(settlementId))

    override suspend fun deleteSettlement(settlementId: String): DiviResult<Unit> =
        DiviResult.Success(ledger.deleteSettlement(settlementId))
}
