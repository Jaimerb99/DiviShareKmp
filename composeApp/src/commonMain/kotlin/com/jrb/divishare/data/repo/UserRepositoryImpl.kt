package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.preferences.Session
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.remote.BearerTokenCache
import com.jrb.divishare.data.remote.datasource.AuthRemoteDataSource
import com.jrb.divishare.data.remote.dto.AuthResponseDto
import com.jrb.divishare.data.remote.dto.LoginRequestDto
import com.jrb.divishare.data.remote.dto.RecoverPasswordRequestDto
import com.jrb.divishare.data.remote.dto.RegisterRequestDto
import com.jrb.divishare.data.remote.dto.ResetPasswordRequestDto
import com.jrb.divishare.data.remote.safeApiCall
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.domain.model.map
import com.jrb.divishare.domain.repo.UserRepository

class UserRepositoryImpl(
    private val authRemoteDataSource: AuthRemoteDataSource,
    private val sessionLocalDataSource: SessionLocalDataSource,
    private val bearerTokenCache: BearerTokenCache
) : UserRepository {

    override suspend fun signUpWithEmail(email: String, password: String, fullName: String): DiviResult<Unit> =
        safeApiCall {
            authRemoteDataSource.register(RegisterRequestDto(email = email, name = fullName, password = password))
        }.map { }

    override suspend fun loginWithEmail(email: String, password: String): DiviResult<String> {
        val deviceId = sessionLocalDataSource.getOrCreateDeviceId()
        val result = safeApiCall {
            authRemoteDataSource.login(LoginRequestDto(email = email, password = password, deviceId = deviceId))
        }

        return when (result) {
            is DiviResult.Error -> result
            is DiviResult.Success -> persistSession(email, result.data)
        }
    }

    // TODO: the backend cannot revoke refresh tokens yet, so the token stays valid server-side after logout
    override suspend fun logout() {
        sessionLocalDataSource.clearSession()
        bearerTokenCache.clear()
    }

    override suspend fun deleteAccount(): DiviResult<Unit> =
        safeApiCall { authRemoteDataSource.deleteAccount() }
            .map { }
            .also { if (it is DiviResult.Success) logout() }

    override suspend fun sendRecoveryEmail(email: String): DiviResult<String> =
        safeApiCall { authRemoteDataSource.recoverPassword(RecoverPasswordRequestDto(email)) }
            .map { it.message }

    override suspend fun resetPassword(email: String, pin: String, newPassword: String): DiviResult<String> =
        safeApiCall {
            authRemoteDataSource.resetPassword(ResetPasswordRequestDto(email = email, pin = pin, newPassword = newPassword))
        }.map { it.message }

    override suspend fun getAllProfiles(): DiviResult<List<Profile>> {
        // TODO: the backend has no endpoint to list users or contacts yet
        return DiviResult.Error(DiviError.NotSupported)
    }

    private suspend fun persistSession(email: String, response: AuthResponseDto): DiviResult<String> {
        val userId = response.userId
        val accessToken = response.token
        val refreshToken = response.refreshToken
        if (userId == null || accessToken == null || refreshToken == null) {
            return DiviResult.Error(DiviError.Unknown)
        }

        sessionLocalDataSource.saveSession(Session(userId, email, accessToken, refreshToken))
        bearerTokenCache.clear()
        return DiviResult.Success(userId)
    }
}
