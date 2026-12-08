package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.UserRepository

class VerifyRecoveryPinUseCase(
    private val userRepository: UserRepository
) {
    suspend operator fun invoke(email: String, pin: String): DiviResult<String> =
        userRepository.verifyRecoveryPin(email, pin)
}
