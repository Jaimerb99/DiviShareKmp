package com.jrb.divishare.data.remote.datasource

import com.jrb.divishare.data.remote.ApiRoutes
import com.jrb.divishare.data.remote.dto.CurrencyRatesDto
import com.jrb.divishare.data.remote.ensureSuccess
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

class CurrencyRemoteDataSource(private val client: HttpClient) {

    suspend fun getRates(): CurrencyRatesDto = client.get(ApiRoutes.CURRENCIES_SYNC).ensureSuccess().body()
}
