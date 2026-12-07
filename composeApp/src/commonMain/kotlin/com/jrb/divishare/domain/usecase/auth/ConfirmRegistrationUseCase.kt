package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.UserRepository

/** Creates the account with the code sent to the email and signs in with the credentials the person chose. */
class ConfirmRegistrationUseCase(
    private val repository: UserRepository,
    private val loginUseCase: LoginUseCase
) {
    suspend operator fun invoke(email: String, pin: String, password: String): DiviResult<Unit> {
        val registration = repository.confirmRegistration(email, pin)
        if (registration is DiviResult.Error) return registration

        return loginUseCase(email, password)
    }
}
