package com.jrb.divishare.presentation.screens.auth.login

import com.jrb.divishare.domain.repo.UserRepository
import kotlinx.coroutines.Job
import divishare.composeapp.generated.resources.google_failed
import com.jrb.divishare.platform.takeSignInReturn
import com.jrb.divishare.platform.createSignInReturn
import com.jrb.divishare.platform.SignInReturn
import com.jrb.divishare.domain.usecase.auth.GoogleSignInUseCase
import com.jrb.divishare.domain.model.GoogleReturn
import com.jrb.divishare.domain.model.GoogleResult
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
    private val checkOnboardingStatusUseCase: CheckOnboardingStatusUseCase,
    private val google: GoogleSignInUseCase,
    private val userRepository: UserRepository
) : BaseViewModel<LoginUiState, LoginUiIntent, LoginUiEffect>() {

    override val initialState = LoginUiState()

    // Only while they are choosing their account
    private var way: SignInReturn? = null
    private var waiting: Job? = null
    private var back: GoogleReturn? = null

    init {
        viewModelScope.launch {
            userRepository.takeExpiredSession()?.let { email -> updateState { copy(email = email, hasExpired = true) } }
        }
        viewModelScope.launch { if (createSignInReturn() != null && google.isOffered()) updateState { copy(offersGoogle = true) } }
        // On the web, whoever has just come back
        takeSignInReturn()?.let { (ticket, answer) -> viewModelScope.launch { arrived(ticket, answer) } }
    }

    override fun onCleared() {
        way?.close()
    }

    override fun reduce(intent: LoginUiIntent) {
        when (intent) {
            is LoginUiIntent.CheckOnboardingStatus -> checkOnboarding()
            is LoginUiIntent.EmailChanged -> updateState { withCredentials(intent.email, password) }
            is LoginUiIntent.PasswordChanged -> updateState { withCredentials(email, intent.password) }
            is LoginUiIntent.SubmitLogin -> performLogin()
            is LoginUiIntent.UseGoogle -> useGoogle()
            is LoginUiIntent.LeaveGoogle -> leaveGoogle()
            is LoginUiIntent.JoinGoogle -> joinGoogle(intent.password)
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
        // A second tap must not ask for another session while the first one is on its way
        if (currentState.isLoading || !currentState.isLoginButtonEnabled) return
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

    private fun useGoogle() {
        if (currentState.isLoading || currentState.isAtGoogle) return
        val way = createSignInReturn()?.also { this.way = it } ?: return
        updateState { copy(isAtGoogle = true) }
        waiting = viewModelScope.launch {
            when (val start = google.start(way.address)) {
                is DiviResult.Error -> {
                    leaveGoogle()
                    sendEffect(LoginUiEffect.ShowError(start.error.toUiText()))
                }
                is DiviResult.Success -> {
                    if (!way.leave(start.data.url, start.data.ticket)) sendEffect(LoginUiEffect.OpenBrowser(start.data.url))
                    val answer = way.wait()
                    way.close()
                    updateState { copy(isAtGoogle = false) }
                    if (answer != null) arrived(start.data.ticket, answer)
                }
            }
        }
    }

    private fun leaveGoogle() {
        // First the door, or whoever waits behind it would not hear that it is over
        way?.close()
        waiting?.cancel()
        back = null
        updateState { copy(isAtGoogle = false, joining = null) }
    }

    private suspend fun arrived(ticket: String, answer: String) {
        when {
            answer.startsWith("code=") -> finishGoogle(GoogleReturn(ticket, answer.removePrefix("code=").substringBefore('&')))
            // They closed it themselves: nothing to tell them
            answer.startsWith("error=cancelled") -> Unit
            else -> sendEffect(LoginUiEffect.ShowError(UiText.Resource(Res.string.google_failed)))
        }
    }

    private fun joinGoogle(password: String) {
        val there = back ?: return
        if (password.isNotEmpty() && !currentState.isLoading) viewModelScope.launch { finishGoogle(there, password) }
    }

    private suspend fun finishGoogle(there: GoogleReturn, password: String? = null) {
        updateState { copy(isLoading = true) }
        val result = google.finish(there, password)
        updateState { copy(isLoading = false) }
        when (result) {
            is DiviResult.Error -> sendEffect(LoginUiEffect.ShowError(result.error.toUiText()))
            is DiviResult.Success -> when (val done = result.data) {
                GoogleResult.SignedIn -> {
                    updateState { copy(joining = null) }
                    sendEffect(LoginUiEffect.NavigateToHome)
                }
                is GoogleResult.PasswordNeeded -> {
                    back = there
                    updateState { copy(joining = done.email) }
                }
            }
        }
    }

    private fun DiviError.toLoginMessage(): UiText =
        if (this == DiviError.Unauthorized) UiText.Resource(Res.string.login_error_invalid_credentials) else toUiText()
}