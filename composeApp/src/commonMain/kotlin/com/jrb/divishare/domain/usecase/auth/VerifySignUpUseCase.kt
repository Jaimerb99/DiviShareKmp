package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.data.datasource.local.preferences.PreferencesLocalDataSource
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.repo.UserRepository

class VerifySignUpUseCase(
    private val repository: UserRepository,
    private val preferences: PreferencesLocalDataSource
) {
    suspend operator fun invoke(email: String, pin: String): DiviResult<String> {
        val result = repository.verifySignUpOtp(email, pin)

        if (result is DiviResult.Success) {
            preferences.setHasSeenOnboarding(true)
            preferences.setUserId(result.data)
        }

        return result
    }
}