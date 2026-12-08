package com.jrb.divishare.presentation.screens.auth.login

import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.UiText

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoginButtonEnabled: Boolean = false,
    val isLoading: Boolean = false,
    val isCheckingOnboarding: Boolean = true
) : BaseContract.UiState

sealed class LoginUiIntent : BaseContract.UiIntent {
    data object CheckOnboardingStatus : LoginUiIntent()
    data class EmailChanged(val email: String) : LoginUiIntent()
    data class PasswordChanged(val password: String) : LoginUiIntent()
    data object SubmitLogin : LoginUiIntent()
    data object ClickForgotPassword : LoginUiIntent()
    data object ClickSignUp : LoginUiIntent()
}

sealed class LoginUiEffect : BaseContract.UiEffect {
    data object NavigateToOnboarding : LoginUiEffect()
    data object NavigateToHome : LoginUiEffect()
    // Carries what was typed in the email field, so the recovery does not ask for it again
    data class NavigateToForgotPassword(val email: String) : LoginUiEffect()
    data object NavigateToRegister : LoginUiEffect()
    data class ShowError(val message: UiText) : LoginUiEffect()
}
