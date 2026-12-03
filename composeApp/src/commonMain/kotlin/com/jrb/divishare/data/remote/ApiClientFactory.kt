package com.jrb.divishare.data.remote

import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.remote.config.ApiConfig
import com.jrb.divishare.data.remote.dto.AuthResponseDto
import com.jrb.divishare.data.remote.dto.RefreshTokenRequestDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.*
import io.ktor.client.plugins.auth.providers.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json


private const val CONNECT_TIMEOUT_MS = 10_000L
private const val REQUEST_TIMEOUT_MS = 30_000L

internal val apiJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
}

// TODO: send the Accept-Language header so the backend returns messages in the device language
fun createApiClient(config: ApiConfig, session: SessionLocalDataSource): HttpClient = HttpClient {
    install(ContentNegotiation) {
        json(apiJson)
    }

    install(HttpTimeout) {
        connectTimeoutMillis = CONNECT_TIMEOUT_MS
        requestTimeoutMillis = REQUEST_TIMEOUT_MS
    }

    install(Auth) {
        bearer {
            loadTokens {
                session.getSession()?.let { BearerTokens(it.accessToken, it.refreshToken) }
            }
            refreshTokens {
                requestTokenRefresh(session)
            }
            sendWithoutRequest { request ->
                !ApiRoutes.isPublic(request.url.build().encodedPath)
            }
        }
    }

    defaultRequest {
        url(config.baseUrl)
        contentType(ContentType.Application.Json)
    }
}

private suspend fun RefreshTokensParams.requestTokenRefresh(session: SessionLocalDataSource): BearerTokens? {
    val current = session.getSession() ?: return null

    val response = client.post(ApiRoutes.USERS_REFRESH) {
        markAsRefreshTokenRequest()
        setBody(
            RefreshTokenRequestDto(
                email = current.email,
                refreshToken = current.refreshToken,
                deviceId = session.getOrCreateDeviceId()
            )
        )
    }

    return when {
        response.status == HttpStatusCode.Unauthorized -> {
            // TODO: notify the UI so the user is sent back to the login screen
            session.clearSession()
            null
        }
        response.status.isSuccess() -> {
            val body = response.body<AuthResponseDto>()
            val accessToken = body.token
            val refreshToken = body.refreshToken
            if (accessToken == null || refreshToken == null) {
                null
            } else {
                session.updateTokens(accessToken, refreshToken)
                BearerTokens(accessToken, refreshToken)
            }
        }
        else -> null
    }
}