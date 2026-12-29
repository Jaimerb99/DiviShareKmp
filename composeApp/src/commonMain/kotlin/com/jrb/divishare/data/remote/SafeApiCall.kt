package com.jrb.divishare.data.remote

import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private val clientErrorCodes = 400..499

class ApiException(val status: HttpStatusCode, val serverMessage: String?) :
    Exception("HTTP ${status.value}: $serverMessage")

suspend fun <T> safeApiCall(block: suspend () -> T): DiviResult<T> =
    try {
        DiviResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: ApiException) {
        DiviResult.Error(e.toDiviError())
    } catch (e: ContentConvertException) {
        DiviResult.Error(DiviError.Unknown)
    } catch (e: SerializationException) {
        DiviResult.Error(DiviError.Unknown)
    } catch (e: Exception) {
        DiviResult.Error(DiviError.NetworkError)
    }

/** For what is done without a session: there a 401 is a wrong code or password, and the server says which. */
suspend fun <T> safePublicCall(block: suspend () -> T): DiviResult<T> = safeApiCall {
    try {
        block()
    } catch (e: ApiException) {
        throw if (e.status == HttpStatusCode.Unauthorized && e.serverMessage != null) ApiException(HttpStatusCode.BadRequest, e.serverMessage) else e
    }
}

suspend fun HttpResponse.ensureSuccess(): HttpResponse {
    if (!status.isSuccess()) throw ApiException(status, serverMessage())
    return this
}

private fun ApiException.toDiviError(): DiviError = when {
    status == HttpStatusCode.Unauthorized -> DiviError.Unauthorized
    status == HttpStatusCode.Conflict -> DiviError.Conflict(serverMessage)
    status.value in clientErrorCodes && serverMessage != null -> DiviError.Custom(serverMessage)
    else -> DiviError.Unknown
}

/** The backend answers errors either with a JSON body carrying `message` or with plain text. */
private suspend fun HttpResponse.serverMessage(): String? {
    val body = runCatching { bodyAsText() }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
    return runCatching {
        when (val element = apiJson.parseToJsonElement(body)) {
            is JsonObject -> element["message"]?.jsonPrimitive?.contentOrNull
            is JsonPrimitive -> element.contentOrNull
            else -> null
        }
    }.getOrElse { body }
}