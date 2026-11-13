package com.jrb.divishare.data.repo

import com.jrb.divishare.data.remote.SupabaseClient
import com.jrb.divishare.domain.model.AuthResponse
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.LoginRequest
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.domain.repo.UserRepository
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

// Clases auxiliares para enviar el JSON de registro exacto que pide Supabase
@Serializable
private data class SignUpRequest(
    val email: String,
    val password: String,
    val data: UserMetaData
)

@Serializable
private data class UserMetaData(
    @SerialName("full_name") val fullName: String,
    @SerialName("avatar_url") val avatarUrl: String = ""
)

// Clase auxiliar para el Soft Delete (Dar de baja)
@Serializable
private data class DeactivateUserRequest(
    @SerialName("is_active") val isActive: Boolean = false
)
@Serializable
private data class VerifyOtpRequest(
    val email: String,
    val token: String,
    val type: String
)


@Serializable
private data class RecoverPasswordRequest(val email: String)

@Serializable
private data class UpdatePasswordRequest(val password: String)

class UserRepositoryImpl : UserRepository {

    private val client = SupabaseClient.httpClient
    private val projectId = "aipokcjzeehtprwouylk"

    override suspend fun signUpWithEmail(email: String, password: String, fullName: String): DiviResult<String> {
        return try {
            val requestBody = SignUpRequest(
                email = email,
                password = password,
                data = UserMetaData(fullName = fullName)
            )

            val response = client.post("https://$projectId.supabase.co/auth/v1/signup") {
                setBody(requestBody)
            }

           val responseText = response.bodyAsText()

           val json = Json.parseToJsonElement(responseText).jsonObject

           val userId = json["user"]?.jsonObject?.get("id")?.jsonPrimitive?.content
                ?: json["id"]?.jsonPrimitive?.content
                ?: throw Exception("No se encontró el ID. Respuesta: $responseText")

            DiviResult.Success(userId)
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }

    // Dar de baja (Soft Delete)
    override suspend fun deactivateUser(userId: String): DiviResult<Unit> {
        return try {
            client.patch("profiles") {
                parameter("id", "eq.$userId")
                setBody(DeactivateUserRequest(isActive = false))
            }

            DiviResult.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }

    override suspend fun sendRecoveryEmail(email: String): DiviResult<Unit> {
        return try {
            client.post("https://$projectId.supabase.co/auth/v1/recover") {
                setBody(RecoverPasswordRequest(email))
            }
            DiviResult.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }

    override suspend fun updatePassword(newPassword: String, token: String): DiviResult<Unit> {
        return try {
            // Hacemos un PUT a la ruta /user para actualizar sus datos
            // Usamos un client.request manual para poder inyectarle el Token específico de esta operación
            client.put("https://$projectId.supabase.co/auth/v1/user") {
                // Sobreescribimos el Authorization solo para esta llamada usando el token que le pasamos
                headers.remove("Authorization")
                headers.append("Authorization", "Bearer $token")
                setBody(UpdatePasswordRequest(newPassword))
            }
            DiviResult.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }

    override suspend fun loginWithEmail(email: String, password: String): DiviResult<String> {
        return try {
            // 1. Hacemos el login normal en Supabase Auth
            val requestBody = LoginRequest(email = email, password = password)
            val response: AuthResponse = client.post("https://$projectId.supabase.co/auth/v1/token") {
                parameter("grant_type", "password")
                setBody(requestBody)
            }.body()

            val userId = response.user.id
            val accessToken = response.accessToken

            // 2. REACTIVACIÓN AUTOMÁTICA (Soft Undelete)
            // Actualizamos el perfil para asegurar que is_active = true.
            // Si ya estaba true, no pasa nada. Si estaba false, se reactiva.
            client.patch("profiles") {
                // Importante: Para poder hacer este patch justo al loguear,
                // pasamos el token recién obtenido
                headers.remove("Authorization")
                headers.append("Authorization", "Bearer $accessToken")

                parameter("id", "eq.$userId")
                setBody(mapOf("is_active" to true))
            }

            DiviResult.Success(userId)
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }

    override suspend fun verifyRecoveryOtp(email: String, pin: String): DiviResult<String> {
        return try {
            val requestBody = VerifyOtpRequest(email = email, token = pin, type = "recovery")

            val response: AuthResponse = client.post("https://$projectId.supabase.co/auth/v1/verify") {
                setBody(requestBody)
            }.body()

            DiviResult.Success(response.accessToken)
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }

    override suspend fun verifySignUpOtp(email: String, pin: String): DiviResult<String> {
        return try {
            // Pasamos el type="signup" dentro del Body
            val requestBody = VerifyOtpRequest(email = email, token = pin, type = "signup")

            val response = client.post("https://$projectId.supabase.co/auth/v1/verify") {
                setBody(requestBody)
            }

            val responseText = response.bodyAsText()

            val json = Json.parseToJsonElement(responseText).jsonObject

            val userId = json["user"]?.jsonObject?.get("id")?.jsonPrimitive?.content
                ?: json["id"]?.jsonPrimitive?.content
                ?: throw Exception("Fallo en verificación. Respuesta de Supabase: $responseText")

            DiviResult.Success(userId)
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }

    override suspend fun getAllProfiles(): DiviResult<List<Profile>> {
        return try {
            // Nos traemos todos los perfiles activos de la base de datos
            val response: List<Profile> = client.get("profiles") {
                parameter("is_active", "eq.true")
            }.body()

            DiviResult.Success(response)
        } catch (e: Exception) {
            e.printStackTrace()
            DiviResult.Error(DiviError.NetworkError)
        }
    }
}