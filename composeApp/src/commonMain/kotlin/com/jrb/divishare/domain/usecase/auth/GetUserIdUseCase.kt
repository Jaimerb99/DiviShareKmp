package com.jrb.divishare.domain.usecase.auth

import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource

class GetUserIdUseCase(
    private val session: SessionLocalDataSource
) {
    /** Returns the id of the authenticated user, or null when there is no active session. */
    suspend operator fun invoke(): String? {
        return session.getUserId()
    }
}
