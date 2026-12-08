package com.jrb.divishare.presentation.screens.settings

import androidx.lifecycle.viewModelScope
import com.jrb.divishare.domain.model.DiviError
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
    userRepository: UserRepository,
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
