package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.UserRepository

class SignUpUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(email: String, password: String, fullName: String): DiviResult<String> {
        return repository.signUpWithEmail(email, password, fullName)
    }
}