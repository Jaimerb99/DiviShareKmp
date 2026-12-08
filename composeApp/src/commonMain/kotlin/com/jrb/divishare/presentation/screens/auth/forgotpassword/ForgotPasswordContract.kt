package com.jrb.divishare.presentation.screens.auth.forgotpassword

import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.UiText

enum class ForgotPasswordStep {
    EMAIL,
    RESET_PASSWORD
}

data class ForgotPasswordUiState(
    val step: ForgotPasswordStep = ForgotPasswordStep.EMAIL,
    val email: String = "",
    val pin: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val isEmailButtonEnabled: Boolean = false,
    // The new password is only asked once the server accepted the code
    val isPinVerified: Boolean = false,
    // Counts the wrong codes so that the row of digits can shake once for each
    val pinErrorCount: Int = 0,
    // Set by an attempt with a password that does not meet the rules
    val showPasswordErrors: Boolean = false,
    val resetSuccessMessage: UiText? = null
) : BaseContract.UiState

sealed class ForgotPasswordUiIntent : BaseContract.UiIntent {
    data class EmailChanged(val email: String) : ForgotPasswordUiIntent()
    data class PinChanged(val pin: String) : ForgotPasswordUiIntent()
    data class PasswordChanged(val password: String) : ForgotPasswordUiIntent()
    data class ConfirmPasswordChanged(val password: String) : ForgotPasswordUiIntent()
    data object SubmitEmail : ForgotPasswordUiIntent()
    data object SubmitReset : ForgotPasswordUiIntent()
    data object DismissResetSuccess : ForgotPasswordUiIntent()
    data object ClickBack : ForgotPasswordUiIntent()
}

sealed class ForgotPasswordUiEffect : BaseContract.UiEffect {
    data class ShowError(val message: UiText) : ForgotPasswordUiEffect()
    data class ShowMessage(val message: UiText) : ForgotPasswordUiEffect()
    data object NavigateBack : ForgotPasswordUiEffect()
    data object NavigateToLogin : ForgotPasswordUiEffect()
}
