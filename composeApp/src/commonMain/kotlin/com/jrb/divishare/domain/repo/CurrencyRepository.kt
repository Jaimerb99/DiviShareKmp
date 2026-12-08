package com.jrb.divishare.domain.repo

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.ExchangeRates
import kotlinx.coroutines.flow.Flow

interface CurrencyRepository {

    /** Last rates received, kept on the device; null until the first successful refresh. */
    fun observeRates(): Flow<ExchangeRates?>

    /** A failed refresh leaves the last known rates untouched. */
    suspend fun refreshRates(): DiviResult<Unit>
}
