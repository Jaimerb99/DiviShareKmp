package com.jrb.divishare.presentation.screens.auth.login

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.usecase.auth.CheckOnboardingStatusUseCase
import com.jrb.divishare.domain.usecase.auth.LoginUseCase
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.toUiText
import com.jrb.divishare.utils.isValidEmail
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.login_error_invalid_credentials
import kotlinx.coroutines.launch

class LoginViewModel(
    private val loginUseCase: LoginUseCase,
    private val checkOnboardingStatusUseCase: CheckOnboardingStatusUseCase
) : BaseViewModel<LoginUiState, LoginUiIntent, LoginUiEffect>() {

    override val initialState = LoginUiState()

    override fun reduce(intent: LoginUiIntent) {
        when (intent) {
            is LoginUiIntent.CheckOnboardingStatus -> checkOnboarding()
            is LoginUiIntent.EmailChanged -> updateState { withCredentials(intent.email, password) }
            is LoginUiIntent.PasswordChanged -> updateState { withCredentials(email, intent.password) }
            is LoginUiIntent.SubmitLogin -> performLogin()
            is LoginUiIntent.ClickForgotPassword -> sendEffect(LoginUiEffect.NavigateToForgotPassword(currentState.email.trim()))
            is LoginUiIntent.ClickSignUp -> sendEffect(LoginUiEffect.NavigateToRegister)
        }
    }

    private fun checkOnboarding() {
        viewModelScope.launch {
            if (checkOnboardingStatusUseCase()) {
                updateState { copy(isCheckingOnboarding = false) }
            } else {
                sendEffect(LoginUiEffect.NavigateToOnboarding)
            }
        }
    }

    private fun LoginUiState.withCredentials(email: String, password: String) = copy(
        email = email,
        password = password,
        isLoginButtonEnabled = email.isNotEmpty() && isValidEmail(email) && password.isNotEmpty()
    )

    private fun performLogin() {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }

            val result = loginUseCase(
                email = currentState.email,
                password = currentState.password
            )

            when (result) {
                is DiviResult.Success -> sendEffect(LoginUiEffect.NavigateToHome)
                is DiviResult.Error -> sendEffect(LoginUiEffect.ShowError(result.error.toLoginMessage()))
            }

            updateState { copy(isLoading = false) }
        }
    }

    private fun DiviError.toLoginMessage(): UiText =
        if (this == DiviError.Unauthorized) UiText.Resource(Res.string.login_error_invalid_credentials) else toUiText()
}