package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.db.dao.SettlementDao
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.mapper.toDomain
import com.jrb.divishare.data.sync.CacheRefresher
import com.jrb.divishare.data.sync.SyncTrigger
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.NewSettlement
import com.jrb.divishare.domain.model.Settlement
import com.jrb.divishare.domain.repo.SettlementRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettlementRepositoryImpl(
    private val settlementDao: SettlementDao,
    private val session: SessionLocalDataSource,
    private val ledger: LocalLedger,
    private val uploader: LocalDataUploader,
    private val refresher: CacheRefresher,
    private val trigger: SyncTrigger
) : SettlementRepository {

    override fun observeSettlements(groupId: String): Flow<List<Settlement>> =
        settlementDao.observeSettlements(groupId).map { settlements -> settlements.map { it.toDomain() } }

    override suspend fun refreshSettlements(groupId: String): DiviResult<Unit> = session.unlessLocal(uploader) {
        trigger.requestSync()
        refresher.refreshSettlements(groupId)
    }

    override suspend fun createSettlement(settlement: NewSettlement): DiviResult<Unit> =
        DiviResult.Success(ledger.createSettlement(settlement))

    override suspend fun deleteSettlement(settlementId: String): DiviResult<Unit> =
        DiviResult.Success(ledger.deleteSettlement(settlementId))
}
