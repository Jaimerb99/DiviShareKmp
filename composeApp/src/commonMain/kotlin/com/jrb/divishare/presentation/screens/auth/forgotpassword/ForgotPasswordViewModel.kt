package com.jrb.divishare.presentation.screens.auth.forgotpassword

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.usecase.auth.ResetPasswordUseCase
import com.jrb.divishare.domain.usecase.auth.SendRecoveryEmailUseCase
import com.jrb.divishare.domain.usecase.auth.VerifyRecoveryPinUseCase
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.toUiText
import com.jrb.divishare.utils.Constants
import com.jrb.divishare.utils.isValidEmail
import com.jrb.divishare.utils.isStrongPassword
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.password_mismatch
import kotlinx.coroutines.launch

class ForgotPasswordViewModel(
    private val sendRecoveryEmailUseCase: SendRecoveryEmailUseCase,
    private val resetPasswordUseCase: ResetPasswordUseCase,
    private val verifyRecoveryPinUseCase: VerifyRecoveryPinUseCase
) : BaseViewModel<ForgotPasswordUiState, ForgotPasswordUiIntent, ForgotPasswordUiEffect>() {

    override val initialState = ForgotPasswordUiState()

    override fun reduce(intent: ForgotPasswordUiIntent) {
        when (intent) {
            is ForgotPasswordUiIntent.EmailChanged -> updateState {
                copy(email = intent.email, isEmailButtonEnabled = isValidEmail(intent.email))
            }
            is ForgotPasswordUiIntent.PinChanged -> changePin(intent.pin)
            is ForgotPasswordUiIntent.PasswordChanged -> updateState { copy(newPassword = intent.password) }
            is ForgotPasswordUiIntent.ConfirmPasswordChanged -> updateState { copy(confirmPassword = intent.password) }
            is ForgotPasswordUiIntent.SubmitEmail -> sendEmail()
            is ForgotPasswordUiIntent.SubmitReset -> performPasswordReset()
            is ForgotPasswordUiIntent.DismissResetSuccess -> dismissResetSuccess()
            is ForgotPasswordUiIntent.ClickBack -> handleBackPress()
        }
    }

    // The code is checked as soon as the last digit is typed; once accepted it can no longer be edited
    private fun changePin(value: String) {
        val state = currentState
        if (state.isPinVerified || state.isLoading) return
        val pin = value.filter { it.isDigit() }.take(Constants.OTP_LENGTH)
        updateState { copy(pin = pin) }
        if (pin.length == Constants.OTP_LENGTH) verifyPin(pin)
    }

    private fun verifyPin(pin: String) {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }
            when (val result = verifyRecoveryPinUseCase(currentState.email, pin)) {
                is DiviResult.Success -> updateState { copy(isLoading = false, isPinVerified = true) }
                is DiviResult.Error -> {
                    // Only a code that the server turned down shakes: without network nothing was tried
                    val rejected = result.error != DiviError.NetworkError
                    updateState {
                        copy(isLoading = false, pin = "", pinErrorCount = if (rejected) pinErrorCount + 1 else pinErrorCount)
                    }
                    sendEffect(ForgotPasswordUiEffect.ShowError(result.error.toUiText()))
                }
            }
        }
    }

    private fun handleBackPress() {
        if (currentState.step == ForgotPasswordStep.RESET_PASSWORD) {
            updateState { copy(step = ForgotPasswordStep.EMAIL, pin = "", isPinVerified = false, showPasswordErrors = false) }
        } else {
            sendEffect(ForgotPasswordUiEffect.NavigateBack)
        }
    }

    private fun sendEmail() {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }

            when (val result = sendRecoveryEmailUseCase(currentState.email)) {
                is DiviResult.Success -> {
                    updateState {
                        copy(
                            isLoading = false,
                            step = ForgotPasswordStep.RESET_PASSWORD,
                            pin = "",
                            newPassword = "",
                            confirmPassword = "",
                            isPinVerified = false,
                            showPasswordErrors = false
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
        val state = currentState
        if (!state.isPinVerified || state.isLoading) return
        if (!isStrongPassword(state.newPassword) || state.newPassword != state.confirmPassword) {
            updateState { copy(showPasswordErrors = true) }
            if (isStrongPassword(state.newPassword)) {
                sendEffect(ForgotPasswordUiEffect.ShowError(UiText.Resource(Res.string.password_mismatch)))
            }
            return
        }
        viewModelScope.launch {
            updateState { copy(isLoading = true) }

            val result = resetPasswordUseCase(
                email = currentState.email,
                pin = currentState.pin,
                newPassword = currentState.newPassword
            )

            when (result) {
                is DiviResult.Success -> updateState {
                    copy(isLoading = false, resetSuccessMessage = UiText.Dynamic(result.data))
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