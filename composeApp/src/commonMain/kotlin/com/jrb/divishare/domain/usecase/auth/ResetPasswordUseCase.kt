package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.UserRepository

class ResetPasswordUseCase(
    private val userRepository: UserRepository
) {
    suspend operator fun invoke(email: String, pin: String, newPassword: String): DiviResult<Unit> {
        val verifyResult = userRepository.verifyRecoveryOtp(email, pin)

        if (verifyResult is DiviResult.Error) {
            return DiviResult.Error(verifyResult.error)
        }

        val sessionToken = (verifyResult as DiviResult.Success).data

        return userRepository.updatePassword(newPassword, sessionToken)
    }
}