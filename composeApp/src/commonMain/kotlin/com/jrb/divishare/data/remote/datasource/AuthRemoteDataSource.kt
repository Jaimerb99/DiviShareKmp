package com.jrb.divishare.data.remote.datasource

import com.jrb.divishare.data.remote.dto.LiveTicketDto
import com.jrb.divishare.data.remote.dto.GoogleStatusDto
import com.jrb.divishare.data.remote.dto.GoogleStartRequestDto
import com.jrb.divishare.data.remote.dto.GoogleStartDto
import com.jrb.divishare.data.remote.dto.GoogleFinishRequestDto
import com.jrb.divishare.data.remote.dto.GoogleFinishDto
import com.jrb.divishare.data.remote.dto.VerifyPinRequestDto
import com.jrb.divishare.data.remote.ApiRoutes
import com.jrb.divishare.data.remote.dto.AuthResponseDto
import com.jrb.divishare.data.remote.dto.ConfirmRegistrationRequestDto
import com.jrb.divishare.data.remote.dto.GenericResponseDto
import com.jrb.divishare.data.remote.dto.LoginRequestDto
import com.jrb.divishare.data.remote.dto.ContactMatchesDto
import com.jrb.divishare.data.remote.dto.LogoutRequestDto
import com.jrb.divishare.data.remote.dto.MatchContactsRequestDto
import com.jrb.divishare.data.remote.dto.RecoverPasswordRequestDto
import com.jrb.divishare.data.remote.dto.RegisterRequestDto
import com.jrb.divishare.data.remote.dto.ResetPasswordRequestDto
import com.jrb.divishare.data.remote.dto.UpdateProfileRequestDto
import com.jrb.divishare.data.remote.dto.UploadAvatarRequestDto
import com.jrb.divishare.data.remote.dto.UploadResponseDto
import com.jrb.divishare.data.remote.dto.UserDto
import com.jrb.divishare.data.remote.ensureSuccess
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody

class AuthRemoteDataSource(private val client: HttpClient) {

    /** First step of the sign-up: nothing is created, the code is sent to the email. */
    suspend fun requestRegistrationCode(request: RegisterRequestDto): GenericResponseDto =
        client.post(ApiRoutes.USERS_REGISTER_CODE) { setBody(request) }.ensureSuccess().body()

    /** Second step: the code creates the account. */
    suspend fun register(request: ConfirmRegistrationRequestDto): GenericResponseDto =
        client.post(ApiRoutes.USERS_REGISTER) { setBody(request) }.ensureSuccess().body()

    suspend fun login(request: LoginRequestDto): AuthResponseDto =
        client.post(ApiRoutes.USERS_LOGIN) { setBody(request) }.ensureSuccess().body()

    /** Whether the server has the keys of Google. */
    suspend fun googleStatus(): GoogleStatusDto =
        client.get(ApiRoutes.USERS_GOOGLE).ensureSuccess().body()

    suspend fun startGoogle(request: GoogleStartRequestDto): GoogleStartDto =
        client.post(ApiRoutes.USERS_GOOGLE_START) { setBody(request) }.ensureSuccess().body()

    suspend fun finishGoogle(request: GoogleFinishRequestDto): GoogleFinishDto =
        client.post(ApiRoutes.USERS_GOOGLE_FINISH) { setBody(request) }.ensureSuccess().body()

    /** Opens the live connection of a browser, once and for a few seconds. */
    suspend fun liveTicket(): LiveTicketDto =
        client.post(ApiRoutes.LIVE_TICKET).ensureSuccess().body()

    suspend fun recoverPassword(request: RecoverPasswordRequestDto): GenericResponseDto =
        client.post(ApiRoutes.USERS_RECOVER_PASSWORD) { setBody(request) }.ensureSuccess().body()

    /** Tells whether the recovery code is right, without using it up. */
    suspend fun verifyPin(request: VerifyPinRequestDto): GenericResponseDto =
        client.post(ApiRoutes.USERS_VERIFY_PIN) { setBody(request) }.ensureSuccess().body()

    suspend fun resetPassword(request: ResetPasswordRequestDto): GenericResponseDto =
        client.post(ApiRoutes.USERS_RESET_PASSWORD) { setBody(request) }.ensureSuccess().body()

    suspend fun logout(request: LogoutRequestDto): GenericResponseDto =
        client.post(ApiRoutes.USERS_LOGOUT) { setBody(request) }.ensureSuccess().body()

    suspend fun getMe(): UserDto =
        client.get(ApiRoutes.USERS_ME).ensureSuccess().body()

    suspend fun updateMe(request: UpdateProfileRequestDto): UserDto =
        client.put(ApiRoutes.USERS_ME) { setBody(request) }.ensureSuccess().body()

    suspend fun matchContacts(request: MatchContactsRequestDto): ContactMatchesDto =
        client.post(ApiRoutes.USERS_MATCH_CONTACTS) { setBody(request) }.ensureSuccess().body()

    suspend fun uploadAvatar(request: UploadAvatarRequestDto): UploadResponseDto =
        client.post(ApiRoutes.MEDIA_AVATAR_UPLOAD) { setBody(request) }.ensureSuccess().body()

    suspend fun deleteAccount(): GenericResponseDto =
        client.delete(ApiRoutes.USERS).ensureSuccess().body()
}
