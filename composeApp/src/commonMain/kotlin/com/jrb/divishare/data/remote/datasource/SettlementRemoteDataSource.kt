package com.jrb.divishare.data.remote.datasource

import com.jrb.divishare.data.remote.ApiRoutes
import com.jrb.divishare.data.remote.PAGE_SIZE
import com.jrb.divishare.data.remote.dto.CreateSettlementRequestDto
import com.jrb.divishare.data.remote.dto.PaginatedResponseDto
import com.jrb.divishare.data.remote.dto.SettlementDto
import com.jrb.divishare.data.remote.ensureSuccess
import com.jrb.divishare.data.remote.fetchAllPages
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody

class SettlementRemoteDataSource(private val client: HttpClient) {

    suspend fun getSettlements(groupId: String): List<SettlementDto> = fetchAllPages { page ->
        client.get(ApiRoutes.settlement(groupId)) {
            parameter("page", page)
            parameter("limit", PAGE_SIZE)
        }.ensureSuccess().body<PaginatedResponseDto<SettlementDto>>()
    }

    suspend fun createSettlement(request: CreateSettlementRequestDto) {
        client.post(ApiRoutes.SETTLEMENTS) { setBody(request) }.ensureSuccess()
    }

    suspend fun confirmSettlement(settlementId: String) {
        client.post(ApiRoutes.settlementConfirm(settlementId)).ensureSuccess()
    }

    suspend fun deleteSettlement(settlementId: String) {
        client.delete(ApiRoutes.settlement(settlementId)).ensureSuccess()
    }
}