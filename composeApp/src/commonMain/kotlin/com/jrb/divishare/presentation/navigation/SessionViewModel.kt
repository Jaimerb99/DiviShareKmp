package com.jrb.divishare.presentation.navigation

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.BaseViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

data object SessionUiState : BaseContract.UiState

data object SessionUiIntent : BaseContract.UiIntent

sealed interface SessionUiEffect : BaseContract.UiEffect {
    /** The session ended while the user was inside the app. */
    data object SessionEnded : SessionUiEffect
}

class SessionViewModel(
    private val userRepository: UserRepository
) : BaseViewModel<SessionUiState, SessionUiIntent, SessionUiEffect>() {

    override val initialState = SessionUiState

    init {
        viewModelScope.launch {
            var wasSignedIn = false
            userRepository.observeIsSignedIn().distinctUntilChanged().collect { signedIn ->
                if (wasSignedIn && !signedIn) sendEffect(SessionUiEffect.SessionEnded)
                wasSignedIn = signedIn
            }
        }
    }

    override fun reduce(intent: SessionUiIntent) = Unit
}
