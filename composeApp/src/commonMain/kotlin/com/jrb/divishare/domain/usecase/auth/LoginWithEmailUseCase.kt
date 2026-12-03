package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.data.datasource.local.preferences.PreferencesLocalDataSource
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.map
import com.jrb.divishare.domain.repo.UserRepository

class LoginUseCase(
    private val repository: UserRepository,
    private val preferences: PreferencesLocalDataSource
) {
    suspend operator fun invoke(email: String, password: String): DiviResult<Unit> {
        return repository.loginWithEmail(email, password).map {
            preferences.setHasSeenOnboarding(true)
        }
    }
}
