package com.jrb.divishare.data.remote.datasource

import com.jrb.divishare.data.remote.ApiRoutes
import com.jrb.divishare.data.remote.dto.AuthResponseDto
import com.jrb.divishare.data.remote.dto.GenericResponseDto
import com.jrb.divishare.data.remote.dto.LoginRequestDto
import com.jrb.divishare.data.remote.dto.RecoverPasswordRequestDto
import com.jrb.divishare.data.remote.dto.RegisterRequestDto
import com.jrb.divishare.data.remote.dto.ResetPasswordRequestDto
import com.jrb.divishare.data.remote.ensureSuccess
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.setBody

class AuthRemoteDataSource(private val client: HttpClient) {

    suspend fun register(request: RegisterRequestDto): GenericResponseDto =
        client.post(ApiRoutes.USERS_REGISTER) { setBody(request) }.ensureSuccess().body()

    suspend fun login(request: LoginRequestDto): AuthResponseDto =
        client.post(ApiRoutes.USERS_LOGIN) { setBody(request) }.ensureSuccess().body()

    suspend fun recoverPassword(request: RecoverPasswordRequestDto): GenericResponseDto =
        client.post(ApiRoutes.USERS_RECOVER_PASSWORD) { setBody(request) }.ensureSuccess().body()

    suspend fun resetPassword(request: ResetPasswordRequestDto): GenericResponseDto =
        client.post(ApiRoutes.USERS_RESET_PASSWORD) { setBody(request) }.ensureSuccess().body()

    suspend fun deleteAccount(): GenericResponseDto =
        client.delete(ApiRoutes.USERS).ensureSuccess().body()
}
