package com.jrb.divishare.presentation.screens.settings

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviError
import com.jrb.divishare.domain.model.DiviResult
import com.jrb.divishare.domain.model.FallbackCurrencies
import com.jrb.divishare.domain.repo.CurrencyRepository
import com.jrb.divishare.domain.repo.SettingsRepository
import com.jrb.divishare.domain.repo.UserRepository
import com.jrb.divishare.domain.usecase.auth.LogoutUseCase
import com.jrb.divishare.presentation.common.BaseViewModel
import com.jrb.divishare.presentation.common.toUiText
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    currencyRepository: CurrencyRepository,
    private val userRepository: UserRepository,
    private val logoutUseCase: LogoutUseCase
) : BaseViewModel<SettingsUiState, SettingsUiIntent, SettingsUiEffect>() {

    override val initialState = SettingsUiState()

    init {
        settingsRepository.observeSettings()
            .onEach { settings -> updateState { copy(settings = settings) } }
            .launchIn(viewModelScope)

        currencyRepository.observeRates()
            .onEach { rates -> updateState { copy(currencies = rates?.currencies ?: FallbackCurrencies) } }
            .launchIn(viewModelScope)

        userRepository.observeIsLocalAccount()
            .onEach { isLocal -> updateState { copy(isLocalAccount = isLocal) } }
            .launchIn(viewModelScope)

        userRepository.observeProfile()
            .filterNotNull()
            .onEach { profile -> updateState { copy(email = profile.email.orEmpty()) } }
            .launchIn(viewModelScope)
    }

    override fun reduce(intent: SettingsUiIntent) {
        when (intent) {
            is SettingsUiIntent.ClickCurrency -> updateState { copy(showCurrencyPicker = true) }
            is SettingsUiIntent.DismissCurrencyPicker -> updateState { copy(showCurrencyPicker = false) }
            is SettingsUiIntent.CurrencySelected -> {
                updateState { copy(showCurrencyPicker = false) }
                viewModelScope.launch { settingsRepository.setDefaultCurrency(intent.currency) }
            }
            is SettingsUiIntent.PreviousNamesToggled ->
                viewModelScope.launch { settingsRepository.setShowPreviousNames(intent.show) }
            is SettingsUiIntent.SyncIndicatorToggled ->
                viewModelScope.launch { settingsRepository.setShowSyncIndicator(intent.show) }
            is SettingsUiIntent.LockToggled -> viewModelScope.launch { settingsRepository.setLockApp(intent.lock) }
            is SettingsUiIntent.ThemeModeSelected ->
                viewModelScope.launch { settingsRepository.setThemeMode(intent.mode) }
            // Changing the password signs out, which would lose an account that only exists on this device
            is SettingsUiIntent.ClickChangePassword ->
                if (currentState.isLocalAccount) {
                    sendEffect(SettingsUiEffect.ShowError(DiviError.AccountNotActivated.toUiText()))
                } else {
                    updateState { copy(showPasswordConfirmation = true) }
                }
            is SettingsUiIntent.DismissPasswordConfirmation -> updateState { copy(showPasswordConfirmation = false) }
            is SettingsUiIntent.ConfirmChangePassword -> changePassword()
            // A local account has nothing on the server to delete: it is simply not offered the option
            is SettingsUiIntent.ClickDeleteAccount ->
                if (currentState.isLocalAccount) {
                    sendEffect(SettingsUiEffect.ShowError(DiviError.AccountNotActivated.toUiText()))
                } else {
                    updateState { copy(showDeleteAccountConfirmation = true) }
                }
            is SettingsUiIntent.DismissDeleteAccount -> updateState { copy(showDeleteAccountConfirmation = false) }
            is SettingsUiIntent.ConfirmDeleteAccount -> deleteAccount()
        }
    }

    private fun deleteAccount() {
        if (currentState.isDeletingAccount) return
        updateState { copy(showDeleteAccountConfirmation = false, isDeletingAccount = true) }
        viewModelScope.launch {
            when (val result = userRepository.deleteAccount()) {
                is DiviResult.Success -> sendEffect(SettingsUiEffect.NavigateToLogin)
                is DiviResult.Error -> {
                    updateState { copy(isDeletingAccount = false) }
                    sendEffect(SettingsUiEffect.ShowError(result.error.toUiText()))
                }
            }
        }
    }

    // The password is reset with the code sent by email, which needs no session: so the session is closed first
    private fun changePassword() {
        val email = currentState.email
        updateState { copy(showPasswordConfirmation = false) }
        viewModelScope.launch {
            logoutUseCase()
            sendEffect(SettingsUiEffect.NavigateToChangePassword(email))
        }
    }
}
