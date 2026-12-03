package com.jrb.divishare.presentation.screens.auth.forgotpassword

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.usecase.auth.ResetPasswordUseCase
import com.jrb.divishare.domain.usecase.auth.SendRecoveryEmailUseCase
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.toUiText
import com.jrb.divishare.utils.Constants
import com.jrb.divishare.utils.isValidEmail
import kotlinx.coroutines.launch

class ForgotPasswordViewModel(
    private val sendRecoveryEmailUseCase: SendRecoveryEmailUseCase,
    private val resetPasswordUseCase: ResetPasswordUseCase
) : BaseViewModel<ForgotPasswordUiState, ForgotPasswordUiIntent, ForgotPasswordUiEffect>() {

    override val initialState = ForgotPasswordUiState()

    override fun reduce(intent: ForgotPasswordUiIntent) {
        when (intent) {
            is ForgotPasswordUiIntent.EmailChanged -> {
                updateState {
                    copy(
                        email = intent.email,
                        isEmailButtonEnabled = isValidEmail(intent.email)
                    )
                }
            }
            is ForgotPasswordUiIntent.PinChanged -> {
                updateState { copy(pin = intent.pin) }
                validateResetForm()
            }
            is ForgotPasswordUiIntent.PasswordChanged -> {
                updateState { copy(newPassword = intent.password) }
                validateResetForm()
            }
            is ForgotPasswordUiIntent.ConfirmPasswordChanged -> {
                updateState { copy(confirmPassword = intent.password) }
                validateResetForm()
            }
            is ForgotPasswordUiIntent.SubmitEmail -> sendEmail()
            is ForgotPasswordUiIntent.SubmitReset -> performPasswordReset()
            is ForgotPasswordUiIntent.DismissResetSuccess -> dismissResetSuccess()
            is ForgotPasswordUiIntent.ClickBack -> handleBackPress()
        }
    }

    private fun validateResetForm() {
        val isValid = currentState.pin.length == Constants.OTP_LENGTH &&
                currentState.newPassword.length >= 6 &&
                currentState.newPassword == currentState.confirmPassword
        updateState { copy(isResetButtonEnabled = isValid) }
    }

    private fun handleBackPress() {
        if (currentState.step == ForgotPasswordStep.RESET_PASSWORD) {
            updateState { copy(step = ForgotPasswordStep.EMAIL) }
        } else {
            sendEffect(ForgotPasswordUiEffect.NavigateBack)
        }
    }

    private fun sendEmail() {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }
            val result = sendRecoveryEmailUseCase(currentState.email)
            when (result) {
                is DiviResult.Success -> {
                    updateState {
                        copy(
                            isLoading = false,
                            step = ForgotPasswordStep.RESET_PASSWORD,
                            pin = "",
                            newPassword = "",
                            confirmPassword = ""
                        )
                    }
                    sendEffect(ForgotPasswordUiEffect.ShowMessage(UiText.Dynamic(result.data)))
                }
                is DiviResult.Error -> {
                    updateState { copy(isLoading = false) }
                    sendEffect(ForgotPasswordUiEffect.ShowError(result.error.toUiText()))
                }
            }
        }
    }

    private fun performPasswordReset() {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }

            val result = resetPasswordUseCase(
                email = currentState.email,
                pin = currentState.pin,
                newPassword = currentState.newPassword
            )

            when (result) {
                is DiviResult.Success -> {
                    updateState { copy(isLoading = false, resetSuccessMessage = UiText.Dynamic(result.data)) }
                }
                is DiviResult.Error -> {
                    updateState { copy(isLoading = false) }
                    sendEffect(ForgotPasswordUiEffect.ShowError(result.error.toUiText()))
                }
            }
        }
    }

    private fun dismissResetSuccess() {
        updateState { copy(resetSuccessMessage = null) }
        sendEffect(ForgotPasswordUiEffect.NavigateToLogin)
    }
}
