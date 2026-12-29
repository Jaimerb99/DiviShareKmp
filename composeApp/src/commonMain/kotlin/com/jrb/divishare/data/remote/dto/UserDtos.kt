package com.jrb.divishare.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequestDto(
    val email: String,
    val name: String,
    val password: String,
    val phone: String? = null,
    val birthDate: String? = null
)

@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String,
    val deviceId: String
)

@Serializable
data class LogoutRequestDto(
    val deviceId: String
)

@Serializable
data class RefreshTokenRequestDto(
    val email: String,
    val refreshToken: String,
    val deviceId: String
)

@Serializable
data class ConfirmRegistrationRequestDto(
    val email: String,
    val pin: String
)

@Serializable
data class RecoverPasswordRequestDto(
    val email: String
)

@Serializable
data class VerifyPinRequestDto(
    val email: String,
    val pin: String
)

@Serializable
data class ResetPasswordRequestDto(
    val email: String,
    val pin: String,
    val newPassword: String
)

@Serializable
data class AuthResponseDto(
    val success: Boolean,
    val message: String,
    val userId: String? = null,
    val token: String? = null,
    val refreshToken: String? = null
)

@Serializable
data class GoogleStatusDto(val enabled: Boolean = false)

@Serializable
data class GoogleStartRequestDto(val returnTo: String)

@Serializable
data class GoogleStartDto(val url: String, val ticket: String)

@Serializable
data class GoogleFinishRequestDto(val ticket: String, val code: String, val deviceId: String, val password: String? = null)

/** With [needsPassword] there is no session yet: that email has an account already, and its password joins them. */
@Serializable
data class GoogleFinishDto(
    val success: Boolean,
    val message: String,
    val email: String,
    val needsPassword: Boolean = false,
    val userId: String? = null,
    val token: String? = null,
    val refreshToken: String? = null
)

@Serializable
data class LiveTicketDto(val ticket: String)

@Serializable
data class UserDto(
    val id: String,
    val email: String,
    val name: String,
    val phone: String? = null,
    val avatarUrl: String? = null,
    val birthDate: String? = null,
    val gender: String? = null
)

@Serializable
data class UpdateProfileRequestDto(
    val name: String,
    val phone: String? = null,
    val birthDate: String? = null,
    val gender: String? = null
)

@Serializable
data class MatchContactsRequestDto(
    val keys: List<String>
)

@Serializable
data class ContactMatchDto(
    val key: String,
    val userId: String,
    val name: String,
    val avatarUrl: String? = null
)

@Serializable
data class ContactMatchesDto(
    val matches: List<ContactMatchDto>
)

@Serializable
data class UploadAvatarRequestDto(
    val base64Image: String
)

@Serializable
data class UploadResponseDto(
    val success: Boolean,
    val message: String,
    val imageUrl: String? = null
)

@Serializable
data class GenericResponseDto(
    val success: Boolean,
    val message: String
)
