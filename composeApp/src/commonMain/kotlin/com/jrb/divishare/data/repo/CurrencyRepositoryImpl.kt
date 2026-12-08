package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.preferences.PreferencesLocalDataSource
import com.jrb.divishare.data.remote.ApiException
import com.jrb.divishare.data.remote.apiJson
import com.jrb.divishare.data.remote.datasource.CurrencyRemoteDataSource
import com.jrb.divishare.data.remote.dto.CachedRatesDto
import com.jrb.divishare.data.remote.safeApiCall
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.ExchangeRates
import com.jrb.divishare.domain.repo.CurrencyRepository
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CurrencyRepositoryImpl(
    private val remote: CurrencyRemoteDataSource,
    private val preferences: PreferencesLocalDataSource
) : CurrencyRepository {

    override fun observeRates(): Flow<ExchangeRates?> = preferences.observeRates().map { json ->
        json?.let { runCatching { apiJson.decodeFromString(CachedRatesDto.serializer(), it) }.getOrNull() }
            ?.let { ExchangeRates(perUsd = it.rates, updatedAt = it.updatedAt) }
    }

    override suspend fun refreshRates(): DiviResult<Unit> = safeApiCall {
        val response = remote.getRates()
        if (!response.success || response.rates.isEmpty()) throw ApiException(HttpStatusCode.ServiceUnavailable, response.message)
        preferences.saveRates(
            apiJson.encodeToString(CachedRatesDto.serializer(), CachedRatesDto(response.rates, response.lastUpdatedAt))
        )
    }
}
