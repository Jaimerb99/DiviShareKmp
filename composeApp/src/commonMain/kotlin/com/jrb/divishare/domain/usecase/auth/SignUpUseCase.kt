package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.UserRepository

/** First step of the sign-up: sends the code to the email. The account only exists after [ConfirmRegistrationUseCase]. */
class SignUpUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(
        email: String,
        password: String,
        fullName: String,
        phone: String? = null,
        birthDate: String? = null
    ): DiviResult<Unit> = repository.signUpWithEmail(email, password, fullName, phone, birthDate)
}
