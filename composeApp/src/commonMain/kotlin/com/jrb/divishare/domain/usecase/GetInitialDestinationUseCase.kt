package com.jrb.divishare.domain.usecase

import com.jrb.divishare.data.datasource.local.preferences.SessionLocalDataSource

enum class InitialDestination {
    LOGIN, HOME
}

class GetInitialDestinationUseCase(
    private val session: SessionLocalDataSource
) {
    suspend operator fun invoke(): InitialDestination {
        return if (session.isLoggedIn()) {
            InitialDestination.HOME
        } else {
            InitialDestination.LOGIN
        }
    }
}
