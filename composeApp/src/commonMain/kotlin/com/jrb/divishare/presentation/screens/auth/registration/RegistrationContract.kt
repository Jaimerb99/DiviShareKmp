package com.jrb.divishare.presentation.screens.auth.registration

import com.jrb.divishare.domain.model.countryOf
import com.jrb.divishare.platform.deviceCountryIso
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.UiText

data class RegistrationUiState(
    val name: String = "",
    val email: String = "",
    val phoneCountryIso: String = countryOf(deviceCountryIso()).isoCode,
    val phoneNumber: String = "",
    val birthDate: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isDatePickerVisible: Boolean = false,
    val isRegisterButtonEnabled: Boolean = false,
    val isLoading: Boolean = false,
    // The account exists but cannot be used until the code sent to the email is entered
    val showVerification: Boolean = false,
    val pin: String = "",
    // Counts the wrong codes so that the row of digits can shake once for each
    val pinErrorCount: Int = 0,
    // Set by an attempt with a password that does not meet the rules
    val showPasswordErrors: Boolean = false,
    // Shown when the sign-up cannot reach the server: the account can start out on this device
    val showOfflinePrompt: Boolean = false,
) : BaseContract.UiState

sealed class RegistrationUiIntent : BaseContract.UiIntent {
    data class NameChanged(val name: String) : RegistrationUiIntent()
    data class EmailChanged(val email: String) : RegistrationUiIntent()
    data class PhoneCountryChanged(val isoCode: String) : RegistrationUiIntent()
    data class PhoneNumberChanged(val number: String) : RegistrationUiIntent()
    data object ClickDateBox : RegistrationUiIntent()
    data class DateSelected(val date: String) : RegistrationUiIntent()
    data object DismissDatePicker : RegistrationUiIntent()
    data class PasswordChanged(val password: String) : RegistrationUiIntent()
    data class ConfirmPasswordChanged(val password: String) : RegistrationUiIntent()
    data object SubmitRegistration : RegistrationUiIntent()
    data class PinChanged(val pin: String) : RegistrationUiIntent()
    data object SubmitPin : RegistrationUiIntent()
    data object ResendCode : RegistrationUiIntent()
    data object DismissVerification : RegistrationUiIntent()
    data object ConfirmOffline : RegistrationUiIntent()
    data object DismissOffline : RegistrationUiIntent()
}

sealed class RegistrationUiEffect : BaseContract.UiEffect {
    data object NavigateToHome : RegistrationUiEffect()
    data class ShowError(val message: UiText) : RegistrationUiEffect()
    data class ShowMessage(val message: UiText) : RegistrationUiEffect()
}
