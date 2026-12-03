package com.jrb.divishare.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequestDto(
    val email: String,
    val name: String,
    val password: String
)

@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String,
    val deviceId: String
)

@Serializable
data class RefreshTokenRequestDto(
    val email: String,
    val refreshToken: String,
    val deviceId: String
)

@Serializable
data class RecoverPasswordRequestDto(
    val email: String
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
data class GenericResponseDto(
    val success: Boolean,
    val message: String
)
