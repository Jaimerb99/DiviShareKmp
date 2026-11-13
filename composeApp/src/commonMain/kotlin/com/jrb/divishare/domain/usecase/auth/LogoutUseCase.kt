package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.data.datasource.local.preferences.PreferencesLocalDataSource

class LogoutUseCase(
    private val preferences: PreferencesLocalDataSource
) {
    suspend operator fun invoke() {
        preferences.setUserId(null)
        preferences.setAccessToken(null)
    }
}