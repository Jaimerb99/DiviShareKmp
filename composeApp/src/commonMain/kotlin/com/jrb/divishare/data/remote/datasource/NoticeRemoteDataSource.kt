package com.jrb.divishare.data.remote.datasource

import com.jrb.divishare.data.remote.ApiRoutes
import com.jrb.divishare.data.remote.dto.NoticesDto
import com.jrb.divishare.data.remote.dto.PushDeviceRequestDto
import com.jrb.divishare.data.remote.dto.PushKeyDto
import com.jrb.divishare.data.remote.dto.RegisterPushRequestDto
import com.jrb.divishare.data.remote.ensureSuccess
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

class NoticeRemoteDataSource(private val client: HttpClient) {
    suspend fun key(): PushKeyDto = client.get(ApiRoutes.NOTIFICATIONS_KEY).ensureSuccess().body()

    suspend fun register(request: RegisterPushRequestDto) {
        client.put(ApiRoutes.NOTIFICATIONS_DEVICE) { setBody(request) }.ensureSuccess()
    }

    suspend fun forget(deviceId: String) {
        client.delete(ApiRoutes.notificationsDevice(deviceId)).ensureSuccess()
    }

    suspend fun test(deviceId: String) {
        client.post(ApiRoutes.NOTIFICATIONS_TEST) { setBody(PushDeviceRequestDto(deviceId)) }.ensureSuccess()
    }

    /** With [after] null there is no news, only from where to ask the next time. */
    suspend fun since(after: Long?): NoticesDto =
        client.get(ApiRoutes.NOTIFICATIONS) { if (after != null) parameter("after", after) }.ensureSuccess().body()
}
