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
