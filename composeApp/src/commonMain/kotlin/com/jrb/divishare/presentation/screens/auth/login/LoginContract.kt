package com.jrb.divishare.presentation.screens.auth.login

import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.UiText

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoginButtonEnabled: Boolean = false,
    /** They have not left: the server has closed their session. */
    val hasExpired: Boolean = false,
    val isLoading: Boolean = false,
    val isCheckingOnboarding: Boolean = true,
    val offersGoogle: Boolean = false,
    /** The browser is open and they are choosing their account there. */
    val isAtGoogle: Boolean = false,
    /** The account that Google has found here, waiting for its password to join them. */
    val joining: String? = null
) : BaseContract.UiState

sealed class LoginUiIntent : BaseContract.UiIntent {
    data object CheckOnboardingStatus : LoginUiIntent()
    data class EmailChanged(val email: String) : LoginUiIntent()
    data class PasswordChanged(val password: String) : LoginUiIntent()
    data object SubmitLogin : LoginUiIntent()
    data object UseGoogle : LoginUiIntent()
    /** They do not want to go on in the browser, or to join the accounts. */
    data object LeaveGoogle : LoginUiIntent()
    data class JoinGoogle(val password: String) : LoginUiIntent()
    data object ClickForgotPassword : LoginUiIntent()
    data object ClickSignUp : LoginUiIntent()
}

sealed class LoginUiEffect : BaseContract.UiEffect {
    data object NavigateToOnboarding : LoginUiEffect()
    data object NavigateToHome : LoginUiEffect()
    // Carries what was typed in the email field, so the recovery does not ask for it again
    data class NavigateToForgotPassword(val email: String) : LoginUiEffect()
    data object NavigateToRegister : LoginUiEffect()
    data class OpenBrowser(val url: String) : LoginUiEffect()
    data class ShowError(val message: UiText) : LoginUiEffect()
}
