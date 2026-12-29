package com.jrb.divishare.data.remote

import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.remote.config.ApiConfig
import com.jrb.divishare.data.remote.dto.AuthResponseDto
import com.jrb.divishare.data.remote.dto.RefreshTokenRequestDto
import com.jrb.divishare.platform.deviceLanguageTag
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpResponseValidator
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.*
import io.ktor.client.plugins.auth.providers.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json


private const val CONNECT_TIMEOUT_MS = 10_000L
private const val REQUEST_TIMEOUT_MS = 30_000L
private const val LIVE_PING_INTERVAL_MS = 20_000L

internal val apiJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
}

private class UnreachableServerException(cause: Throwable) : Exception(cause.message, cause)

/** For addresses that are not of the API: it knows nothing about the session. */
fun createPlainClient(): HttpClient = HttpClient {
    install(HttpTimeout) {
        connectTimeoutMillis = CONNECT_TIMEOUT_MS
        requestTimeoutMillis = REQUEST_TIMEOUT_MS
    }
    HttpResponseValidator {
        handleResponseExceptionWithRequest { cause, _ -> if (cause is Error) throw UnreachableServerException(cause) }
    }
}

fun createApiClient(config: ApiConfig, session: SessionLocalDataSource): HttpClient = HttpClient {
    install(ContentNegotiation) {
        json(apiJson)
    }

    // The ping tells a connection that died without saying so from one that is only quiet
    install(WebSockets) {
        pingIntervalMillis = LIVE_PING_INTERVAL_MS
    }

    install(HttpTimeout) {
        connectTimeoutMillis = CONNECT_TIMEOUT_MS
        requestTimeoutMillis = REQUEST_TIMEOUT_MS
    }

    // In a browser a call that finds no connection fails with an Error, which on the other platforms means that something is
    // broken and nobody catches. Here it is the same as there: an exception
    HttpResponseValidator {
        handleResponseExceptionWithRequest { cause, _ -> if (cause is Error) throw UnreachableServerException(cause) }
    }

    install(Auth) {
        bearer {
            loadTokens {
                session.getSession()?.let { BearerTokens(it.accessToken, it.refreshToken) }
            }
            refreshTokens {
                // Leaving a screen halfway must not cancel it: the server would have changed the token already
                withContext(NonCancellable) { requestTokenRefresh(session) }
            }
            sendWithoutRequest { request ->
                !ApiRoutes.isPublic(request.url.build().encodedPath)
            }
        }
    }

    defaultRequest {
        url(config.baseUrl)
        contentType(ContentType.Application.Json)
        header(HttpHeaders.AcceptLanguage, deviceLanguageTag())
    }
}

private suspend fun RefreshTokensParams.requestTokenRefresh(session: SessionLocalDataSource): BearerTokens? {
    val current = session.getSession() ?: return null
    // An account that only exists on this device has no tokens to renew, and must not lose its data for that
    if (current.refreshToken.isEmpty()) return null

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
            // The session flow tells the UI, which sends the user back to the login screen
            session.expireSession()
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
        // The server is busy or restarting. Answering null would leave the call as refused (401) and the app would take the
        // session for closed: it is a call that did not get through, and it is tried again
        else -> throw ServerUnavailableException(response.status)
    }
}

/** The session could not be renewed for a reason that has nothing to do with it. */
class ServerUnavailableException(status: HttpStatusCode) : Exception("The session could not be renewed: HTTP ${status.value}")