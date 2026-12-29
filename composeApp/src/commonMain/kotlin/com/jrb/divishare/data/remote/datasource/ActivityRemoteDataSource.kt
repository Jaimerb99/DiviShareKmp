package com.jrb.divishare.data.remote.datasource

import com.jrb.divishare.data.remote.ApiRoutes
import com.jrb.divishare.data.remote.PAGE_SIZE
import com.jrb.divishare.data.remote.dto.ActivityLogDto
import com.jrb.divishare.data.remote.dto.PaginatedResponseDto
import com.jrb.divishare.data.remote.ensureSuccess
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

class ActivityRemoteDataSource(private val client: HttpClient) {

    suspend fun getActivity(groupId: String, page: Int, entityId: String? = null): PaginatedResponseDto<ActivityLogDto> =
        client.get(ApiRoutes.activityLogs(groupId)) {
            parameter("page", page)
            parameter("limit", PAGE_SIZE)
            // Only what has happened to one expense
            if (entityId != null) parameter("entityId", entityId)
        }.ensureSuccess().body()
}
