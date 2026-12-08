package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.UserRepository

class ResetPasswordUseCase(
    private val userRepository: UserRepository
) {
    suspend operator fun invoke(email: String, pin: String, newPassword: String): DiviResult<String> {
        return userRepository.resetPassword(email, pin, newPassword)
    }
}
