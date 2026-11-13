package com.jrb.divishare.presentation.screens.auth.registration

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.usecase.auth.SignUpUseCase
import com.jrb.divishare.domain.usecase.auth.VerifySignUpUseCase
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.utils.isValidEmail
import kotlinx.coroutines.launch

class RegistrationViewModel(
    private val signUpUseCase: SignUpUseCase,
    private val verifySignUpUseCase: VerifySignUpUseCase
) : BaseViewModel<RegistrationUiState, RegistrationUiIntent, RegistrationUiEffect>() {

    override val initialState = RegistrationUiState()

    override fun reduce(intent: RegistrationUiIntent) {
        when (intent) {
            is RegistrationUiIntent.NameChanged -> updateState { copy(name = intent.name).validate() }
            is RegistrationUiIntent.EmailChanged -> updateState { copy(email = intent.email).validate() }
            is RegistrationUiIntent.PhonePrefixChanged -> updateState { copy(phonePrefix = intent.prefix) }
            is RegistrationUiIntent.PhoneNumberChanged -> updateState { copy(phoneNumber = intent.number) }
            is RegistrationUiIntent.ClickDateBox -> updateState { copy(isDatePickerVisible = true) }
            is RegistrationUiIntent.DateSelected -> updateState { copy(birthDate = intent.date, isDatePickerVisible = false) }
            is RegistrationUiIntent.DismissDatePicker -> updateState { copy(isDatePickerVisible = false) }
            is RegistrationUiIntent.PasswordChanged -> updateState { copy(password = intent.password).validate() }
            is RegistrationUiIntent.ConfirmPasswordChanged -> updateState { copy(confirmPassword = intent.password).validate() }
            is RegistrationUiIntent.SubmitRegistration -> performRegistration()

            // --- INTENTS DEL OTP ---
            is RegistrationUiIntent.OtpPinChanged -> updateState { copy(otpPin = intent.pin) }
            is RegistrationUiIntent.DismissOtpDialog -> updateState { copy(showOtpDialog = false, otpPin = "") }
            is RegistrationUiIntent.SubmitOtp -> verifyOtp()
        }
    }

    private fun RegistrationUiState.validate(): RegistrationUiState {
        val isValid = name.isNotEmpty() &&
                isValidEmail(email) &&
                password.isNotEmpty() &&
                password == confirmPassword
        return copy(isRegisterButtonEnabled = isValid)
    }

    // PASO 1: Creamos el usuario en Supabase (Esto dispara el correo automáticamente)
    private fun performRegistration() {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }

            val result = signUpUseCase(
                email = currentState.email,
                password = currentState.password,
                fullName = currentState.name
            )

            when (result) {
                is DiviResult.Success -> {
                    // El registro fue un éxito, paramos la carga y abrimos el Dialog del OTP
                    updateState {
                        copy(
                            isLoading = false,
                            showOtpDialog = true
                        )
                    }
                }
                is DiviResult.Error -> {
                    updateState { copy(isLoading = false) }
                    sendEffect(RegistrationUiEffect.ShowError("Error al crear la cuenta"))
                }
            }
        }
    }

    // PASO 2: Comprobamos el PIN que ha introducido el usuario
    private fun verifyOtp() {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }

            val result = verifySignUpUseCase(
                email = currentState.email,
                pin = currentState.otpPin
            )

            when (result) {
                is DiviResult.Success -> {
                    // PIN correcto y sesión guardada. Cerramos el Dialog y vamos a la app.
                    updateState { copy(isLoading = false, showOtpDialog = false) }
                    sendEffect(RegistrationUiEffect.NavigateToHome)
                }
                is DiviResult.Error -> {
                    updateState { copy(isLoading = false) }
                    sendEffect(RegistrationUiEffect.ShowError("El PIN es incorrecto o ha caducado"))
                }
            }
        }
    }
}