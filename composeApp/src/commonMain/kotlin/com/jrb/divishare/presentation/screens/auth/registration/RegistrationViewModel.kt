package com.jrb.divishare.presentation.screens.auth.registration

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.countryOf
import com.jrb.divishare.domain.usecase.auth.ConfirmRegistrationUseCase
import com.jrb.divishare.domain.usecase.auth.CreateLocalAccountUseCase
import com.jrb.divishare.domain.usecase.auth.SignUpUseCase
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.UiText
import com.jrb.divishare.presentation.common.toUiText
import com.jrb.divishare.utils.Constants
import com.jrb.divishare.utils.displayDateToIso
import com.jrb.divishare.utils.isStrongPassword
import com.jrb.divishare.utils.isValidEmail
import com.jrb.divishare.utils.phoneKeyOf
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.verification_code_sent
import kotlinx.coroutines.launch

class RegistrationViewModel(
    private val signUpUseCase: SignUpUseCase,
    private val confirmRegistrationUseCase: ConfirmRegistrationUseCase,
    private val createLocalAccountUseCase: CreateLocalAccountUseCase
) : BaseViewModel<RegistrationUiState, RegistrationUiIntent, RegistrationUiEffect>() {

    override val initialState = RegistrationUiState()

    override fun reduce(intent: RegistrationUiIntent) {
        when (intent) {
            is RegistrationUiIntent.NameChanged -> updateState { copy(name = intent.name).validate() }
            is RegistrationUiIntent.EmailChanged -> updateState { copy(email = intent.email).validate() }
            is RegistrationUiIntent.PhoneCountryChanged -> updateState { copy(phoneCountryIso = intent.isoCode) }
            is RegistrationUiIntent.PhoneNumberChanged -> updateState { copy(phoneNumber = intent.number) }
            is RegistrationUiIntent.ClickDateBox -> updateState { copy(isDatePickerVisible = true) }
            is RegistrationUiIntent.DateSelected -> updateState { copy(birthDate = intent.date, isDatePickerVisible = false) }
            is RegistrationUiIntent.DismissDatePicker -> updateState { copy(isDatePickerVisible = false) }
            is RegistrationUiIntent.PasswordChanged -> updateState { copy(password = intent.password).validate() }
            is RegistrationUiIntent.ConfirmPasswordChanged -> updateState { copy(confirmPassword = intent.password).validate() }
            is RegistrationUiIntent.SubmitRegistration -> requestCode()
            is RegistrationUiIntent.PinChanged -> updateState { copy(pin = intent.pin.take(Constants.OTP_LENGTH)) }
            is RegistrationUiIntent.SubmitPin -> confirmRegistration()
            is RegistrationUiIntent.ResendCode -> requestCode()
            is RegistrationUiIntent.DismissVerification -> updateState { copy(showVerification = false, pin = "") }
            is RegistrationUiIntent.DismissOffline -> updateState { copy(showOfflinePrompt = false) }
            is RegistrationUiIntent.ConfirmOffline -> createLocalAccount()
        }
    }

    private fun RegistrationUiState.phoneKey(): String? =
        if (phoneNumber.isBlank()) null else phoneKeyOf(phoneNumber, countryOf(phoneCountryIso).dialCode)

    private fun RegistrationUiState.validate(): RegistrationUiState {
        val isValid = name.isNotEmpty() &&
                isValidEmail(email) &&
                isStrongPassword(password) &&
                password == confirmPassword
        return copy(isRegisterButtonEnabled = isValid)
    }

    // The account is not created here: the data waits on the server for the code that is sent to the email.
    // Asking again (the "resend" button) replaces the earlier attempt.
    private fun requestCode() {
        if (currentState.isLoading) return
        viewModelScope.launch {
            updateState { copy(isLoading = true) }

            val result = signUpUseCase(
                email = currentState.email.trim(),
                password = currentState.password,
                fullName = currentState.name,
                phone = currentState.phoneKey(),
                birthDate = displayDateToIso(currentState.birthDate)
            )
            val isResend = currentState.showVerification

            updateState { copy(isLoading = false) }

            when (result) {
                is DiviResult.Success -> {
                    updateState { copy(showVerification = true, pin = "") }
                    if (isResend) sendEffect(RegistrationUiEffect.ShowMessage(UiText.Resource(Res.string.verification_code_sent)))
                }
                is DiviResult.Error ->
                    if (result.error == DiviError.NetworkError && !isResend) {
                        updateState { copy(showOfflinePrompt = true) }
                    } else {
                        sendEffect(RegistrationUiEffect.ShowError(result.error.toUiText()))
                    }
            }
        }
    }

    // The account exists only on this device; the password is asked again when it is activated
    private fun createLocalAccount() {
        viewModelScope.launch {
            createLocalAccountUseCase(name = currentState.name, email = currentState.email.trim())
            updateState { copy(showOfflinePrompt = false) }
            sendEffect(RegistrationUiEffect.NavigateToHome)
        }
    }

    private fun confirmRegistration() {
        if (currentState.isLoading || currentState.pin.length != Constants.OTP_LENGTH) return
        viewModelScope.launch {
            updateState { copy(isLoading = true) }

            val result = confirmRegistrationUseCase(
                email = currentState.email.trim(),
                pin = currentState.pin,
                password = currentState.password
            )

            updateState { copy(isLoading = false) }

            when (result) {
                is DiviResult.Success -> sendEffect(RegistrationUiEffect.NavigateToHome)
                is DiviResult.Error -> {
                    updateState { copy(pin = "") }
                    sendEffect(RegistrationUiEffect.ShowError(result.error.toUiText()))
                }
            }
        }
    }
}
