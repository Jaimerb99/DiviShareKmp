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
import divishare.composeapp.generated.resources.password_mismatch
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
            is RegistrationUiIntent.SubmitRegistration -> submitRegistration()
            is RegistrationUiIntent.PinChanged -> changePin(intent.pin)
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
        return copy(isRegisterButtonEnabled = name.isNotEmpty() && isValidEmail(email))
    }

    // The password rules are shown on the chips when it is not valid, so the button only waits for the other fields
    private fun submitRegistration() {
        val state = currentState
        if (!isStrongPassword(state.password) || state.password != state.confirmPassword) {
            updateState { copy(showPasswordErrors = true) }
            if (isStrongPassword(state.password)) {
                sendEffect(RegistrationUiEffect.ShowError(UiText.Resource(Res.string.password_mismatch)))
            }
            return
        }
        requestCode()
    }

    // The code is tried as soon as the last digit is typed
    private fun changePin(value: String) {
        val pin = value.take(Constants.OTP_LENGTH)
        updateState { copy(pin = pin) }
        if (pin.length == Constants.OTP_LENGTH) confirmRegistration()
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
                    // Only a code that the server turned down shakes: without network nothing was tried
                    val rejected = result.error != DiviError.NetworkError
                    updateState { copy(pin = "", pinErrorCount = if (rejected) pinErrorCount + 1 else pinErrorCount) }
                    sendEffect(RegistrationUiEffect.ShowError(result.error.toUiText()))
                }
            }
        }
    }
}
