package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.domain.repo.UserRepository

/** Lets the person start using the app on this device when the sign-up cannot reach the server. */
class CreateLocalAccountUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(name: String, email: String) = repository.createLocalAccount(name, email)
}
