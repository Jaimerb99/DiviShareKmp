package com.jrb.divishare.data.repo

import com.jrb.divishare.domain.model.GoogleStart
import com.jrb.divishare.domain.model.GoogleReturn
import com.jrb.divishare.domain.model.GoogleResult
import com.jrb.divishare.data.remote.dto.GoogleStartRequestDto
import com.jrb.divishare.data.remote.dto.GoogleFinishRequestDto
import com.jrb.divishare.data.remote.safePublicCall
import com.jrb.divishare.data.remote.dto.VerifyPinRequestDto
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import com.jrb.divishare.data.datasource.local.db.dao.GroupDao
import com.jrb.divishare.data.datasource.local.preferences.Session
import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource
import com.jrb.divishare.data.mapper.toDomain
import com.jrb.divishare.data.remote.BearerTokenCache
import com.jrb.divishare.data.remote.datasource.AuthRemoteDataSource
import com.jrb.divishare.data.remote.dto.AuthResponseDto
import com.jrb.divishare.data.remote.dto.LoginRequestDto
import com.jrb.divishare.data.remote.dto.LogoutRequestDto
import com.jrb.divishare.data.remote.dto.RecoverPasswordRequestDto
import com.jrb.divishare.data.remote.dto.ConfirmRegistrationRequestDto
import com.jrb.divishare.data.remote.dto.RegisterRequestDto
import com.jrb.divishare.data.remote.dto.ResetPasswordRequestDto
import com.jrb.divishare.data.remote.apiJson
import com.jrb.divishare.data.remote.dto.UpdateProfileRequestDto
import com.jrb.divishare.data.remote.dto.UploadAvatarRequestDto
import com.jrb.divishare.data.remote.dto.UserDto
import com.jrb.divishare.data.remote.safeApiCall
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.Profile
import com.jrb.divishare.domain.model.ProfileChanges
import com.jrb.divishare.domain.model.map
import com.jrb.divishare.data.sync.Outbox
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.utils.generateUuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class UserRepositoryImpl(
    private val authRemoteDataSource: AuthRemoteDataSource,
    private val sessionLocalDataSource: SessionLocalDataSource,
    private val bearerTokenCache: BearerTokenCache,
    private val groupDao: GroupDao,
    private val uploader: LocalDataUploader,
    private val outbox: Outbox
) : UserRepository {

    override suspend fun signUpWithEmail(
        email: String,
        password: String,
        fullName: String,
        phone: String?,
        birthDate: String?
    ): DiviResult<Unit> =
        safeApiCall {
            authRemoteDataSource.requestRegistrationCode(RegisterRequestDto(email = email, name = fullName, password = password, phone = phone, birthDate = birthDate))
        }.map { }

    override suspend fun loginWithEmail(email: String, password: String): DiviResult<String> {
        val deviceId = sessionLocalDataSource.getOrCreateDeviceId()
        val result = safeApiCall {
            authRemoteDataSource.login(LoginRequestDto(email = email, password = password, deviceId = deviceId))
        }

        return when (result) {
            is DiviResult.Error -> result
            is DiviResult.Success -> openSession(email, result.data)
        }
    }

    private suspend fun openSession(email: String, response: AuthResponseDto): DiviResult<String> {
        // Signing in ends the local mode: what was done on the device is kept aside to be uploaded
        val wasLocal = sessionLocalDataSource.isLocalAccount()
        if (wasLocal) uploader.keepForUpload()
        // A session that the server closed leaves its groups on the device: they are not for whoever signs in next
        val previousUserId = sessionLocalDataSource.getLastUserId()
        if (!wasLocal && previousUserId != null && previousUserId != response.userId) outbox.exclusive { groupDao.deleteAll() }
        return persistSession(email, response)
    }

    override suspend fun canUseGoogle(): Boolean =
        (safeApiCall { authRemoteDataSource.googleStatus() } as? DiviResult.Success)?.data?.enabled == true

    override suspend fun startGoogle(returnTo: String): DiviResult<GoogleStart> =
        safeApiCall { authRemoteDataSource.startGoogle(GoogleStartRequestDto(returnTo)) }.map { GoogleStart(it.url, it.ticket) }

    override suspend fun finishGoogle(back: GoogleReturn, password: String?): DiviResult<GoogleResult> {
        val deviceId = sessionLocalDataSource.getOrCreateDeviceId()
        val request = GoogleFinishRequestDto(back.ticket, back.code, deviceId, password)
        return when (val result = safePublicCall { authRemoteDataSource.finishGoogle(request) }) {
            is DiviResult.Error -> result
            is DiviResult.Success -> with(result.data) {
                if (needsPassword) DiviResult.Success(GoogleResult.PasswordNeeded(email))
                else openSession(email, AuthResponseDto(success, message, userId, token, refreshToken)).map { GoogleResult.SignedIn }
            }
        }
    }

    override suspend fun takeExpiredSession(): String? = sessionLocalDataSource.takeExpiredEmail()

    override suspend fun logout() {
        // Best effort: the local session is cleared even when the server cannot be reached
        if (!sessionLocalDataSource.isLocalAccount()) {
            val deviceId = sessionLocalDataSource.getOrCreateDeviceId()
            safeApiCall { authRemoteDataSource.logout(LogoutRequestDto(deviceId)) }
        }
        clearLocalSession()
    }

    private suspend fun clearLocalSession() {
        sessionLocalDataSource.clearSession()
        bearerTokenCache.clear()
        // The cache belongs to the account: expenses and settlements go with the groups (cascade)
        outbox.exclusive { groupDao.deleteAll() }
    }

    override suspend fun deleteAccount(): DiviResult<Unit> =
        sessionLocalDataSource.activatedOnly {
            safeApiCall { authRemoteDataSource.deleteAccount() }
                .map { }
                .also {
                    if (it is DiviResult.Success) {
                        outbox.clear()
                        clearLocalSession()
                    }
                }
        }

    override suspend fun confirmRegistration(email: String, pin: String): DiviResult<String> =
        safePublicCall { authRemoteDataSource.register(ConfirmRegistrationRequestDto(email = email, pin = pin)) }
            .map { it.message }

    override suspend fun createLocalAccount(name: String, email: String) {
        val userId = generateUuid()
        sessionLocalDataSource.saveLocalAccount(userId, email)
        cacheProfile(UserDto(id = userId, email = email, name = name))
    }

    override fun observeIsLocalAccount(): Flow<Boolean> = sessionLocalDataSource.observeLocalAccount()

    override fun observeIsSignedIn(): Flow<Boolean> = sessionLocalDataSource.observeSignedIn()

    override suspend fun sendRecoveryEmail(email: String): DiviResult<String> =
        safeApiCall { authRemoteDataSource.recoverPassword(RecoverPasswordRequestDto(email)) }
            .map { it.message }

    override suspend fun verifyRecoveryPin(email: String, pin: String): DiviResult<String> =
        safePublicCall { authRemoteDataSource.verifyPin(VerifyPinRequestDto(email = email, pin = pin)) }.map { it.message }

    override suspend fun resetPassword(email: String, pin: String, newPassword: String): DiviResult<String> =
        safeApiCall {
            authRemoteDataSource.resetPassword(ResetPasswordRequestDto(email = email, pin = pin, newPassword = newPassword))
        }.map { it.message }

    override suspend fun getMyProfile(): DiviResult<Profile> {
        if (sessionLocalDataSource.isLocalAccount()) {
            return cachedProfile()?.let { DiviResult.Success(it.toDomain()) } ?: DiviResult.Error(DiviError.Unknown)
        }
        return safeApiCall { authRemoteDataSource.getMe().also { cacheProfile(it) } }.map { it.toDomain() }
    }

    override fun observeProfile(): Flow<Profile?> =
        sessionLocalDataSource.observeProfile().map { json ->
            json?.let { runCatching { apiJson.decodeFromString(UserDto.serializer(), it) }.getOrNull() }?.toDomain()
        }

    @OptIn(ExperimentalEncodingApi::class)
    override fun observeOwnAvatar(): Flow<ByteArray?> =
        sessionLocalDataSource.observeAvatar().map { encoded -> encoded?.let { runCatching { Base64.decode(it) }.getOrNull() } }

    @OptIn(ExperimentalEncodingApi::class)
    override suspend fun saveOwnAvatar(jpeg: ByteArray) {
        sessionLocalDataSource.saveAvatar(Base64.encode(jpeg))
    }

    override suspend fun updateProfile(changes: ProfileChanges): DiviResult<Profile> {
        if (sessionLocalDataSource.isLocalAccount()) {
            val cached = cachedProfile() ?: return DiviResult.Error(DiviError.Unknown)
            val updated = cached.copy(
                name = changes.name,
                phone = changes.phone,
                birthDate = changes.birthDate,
                gender = changes.gender?.name
            )
            cacheProfile(updated)
            return DiviResult.Success(updated.toDomain())
        }
        return safeApiCall {
            authRemoteDataSource.updateMe(
                UpdateProfileRequestDto(
                    name = changes.name,
                    phone = changes.phone,
                    birthDate = changes.birthDate,
                    gender = changes.gender?.name
                )
            ).also { cacheProfile(it) }
        }.map { it.toDomain() }
    }

    override suspend fun keepAvatarForUpload(base64Image: String) {
        sessionLocalDataSource.savePendingAvatar(base64Image)
    }

    override fun observeAvatarPending(): Flow<Boolean> = sessionLocalDataSource.observeHasPendingAvatar()

    override suspend fun uploadPendingAvatar(): DiviResult<Unit> = sessionLocalDataSource.activatedOnly {
        val pending = sessionLocalDataSource.getPendingAvatar() ?: return@activatedOnly DiviResult.Success(Unit)
        val result = safeApiCall { authRemoteDataSource.uploadAvatar(UploadAvatarRequestDto(pending)) }
        when (result) {
            is DiviResult.Error -> result
            is DiviResult.Success -> result.data.imageUrl?.let { url ->
                cacheAvatarUrl(url)
                sessionLocalDataSource.clearPendingAvatar()
                DiviResult.Success(Unit)
            } ?: DiviResult.Error(DiviError.Unknown)
        }
    }

    private suspend fun cacheProfile(profile: UserDto) {
        sessionLocalDataSource.saveProfile(apiJson.encodeToString(UserDto.serializer(), profile))
    }

    private suspend fun cachedProfile(): UserDto? = sessionLocalDataSource.observeProfile().first()
        ?.let { runCatching { apiJson.decodeFromString(UserDto.serializer(), it) }.getOrNull() }

    private suspend fun cacheAvatarUrl(url: String) {
        val cached = cachedProfile() ?: return
        cacheProfile(cached.copy(avatarUrl = url))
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
        // Changes kept when someone else signed out are only sent by that person; these are of nobody now
        outbox.discardOfOthers(userId)
        return DiviResult.Success(userId)
    }
}
