package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.data.datasource.local.preferences.PreferencesLocalDataSource
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.GoogleResult
import com.jrb.divishare.domain.model.GoogleReturn
import com.jrb.divishare.domain.model.GoogleStart
import com.jrb.divishare.domain.repo.UserRepository

class GoogleSignInUseCase(
    private val repository: UserRepository,
    private val preferences: PreferencesLocalDataSource
) {
    suspend fun isOffered(): Boolean = repository.canUseGoogle()

    suspend fun start(returnTo: String): DiviResult<GoogleStart> {
        // On the web the app is loaded again on the way back: it has to be on the same screen, not at the presentation
        preferences.setHasSeenOnboarding(true)
        return repository.startGoogle(returnTo)
    }

    suspend fun finish(back: GoogleReturn, password: String? = null): DiviResult<GoogleResult> = repository.finishGoogle(back, password)
}
