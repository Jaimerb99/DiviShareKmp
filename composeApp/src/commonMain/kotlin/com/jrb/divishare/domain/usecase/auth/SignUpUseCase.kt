package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.UserRepository

class SignUpUseCase(
    private val repository: UserRepository,
    private val loginUseCase: LoginUseCase
) {
    // TODO: tell a failed automatic login apart from a failed registration
    suspend operator fun invoke(email: String, password: String, fullName: String): DiviResult<Unit> {
        val registration = repository.signUpWithEmail(email, password, fullName)
        if (registration is DiviResult.Error) return registration

        return loginUseCase(email, password)
    }
}
