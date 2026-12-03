package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.domain.repo.UserRepository

class LogoutUseCase(
    private val repository: UserRepository
) {
    suspend operator fun invoke() {
        repository.logout()
    }
}
