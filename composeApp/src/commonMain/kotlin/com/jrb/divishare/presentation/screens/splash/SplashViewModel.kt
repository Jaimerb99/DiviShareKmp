package com.jrb.divishare.presentation.screens.splash

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.usecase.GetInitialDestinationUseCase
import com.jrb.divishare.domain.usecase.InitialDestination
import com.jrb.divishare.presentation.common.BaseViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private const val SPLASH_DELAY_MS = 1500L

class SplashViewModel(
    private val getInitialDestinationUseCase: GetInitialDestinationUseCase
) : BaseViewModel<SplashUiState, SplashUiIntent, SplashUiEffect>() {

    override val initialState = SplashUiState()

    override fun reduce(intent: SplashUiIntent) {
        when (intent) {
            is SplashUiIntent.CheckDestination -> checkDestination()
        }
    }

    private fun checkDestination() {
        viewModelScope.launch {
            delay(SPLASH_DELAY_MS.milliseconds)

            sendEffect(
                when (getInitialDestinationUseCase()) {
                    InitialDestination.LOGIN -> SplashUiEffect.NavigateToLogin
                    InitialDestination.HOME -> SplashUiEffect.NavigateToHome
                }
            )
        }
    }
}