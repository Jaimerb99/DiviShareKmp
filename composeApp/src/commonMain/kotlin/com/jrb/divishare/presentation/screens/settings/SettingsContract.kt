package com.jrb.divishare.presentation.screens.settings

import com.jrb.divishare.domain.model.AppSettings
import com.jrb.divishare.domain.model.FallbackCurrencies
import com.jrb.divishare.domain.model.ThemeMode
import com.jrb.divishare.presentation.common.BaseContract
import com.jrb.divishare.presentation.common.UiText

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val currencies: List<String> = FallbackCurrencies,
    val email: String = "",
    // An account that only exists on this device has no password to change
    val isLocalAccount: Boolean = false,
    val showCurrencyPicker: Boolean = false,
    val showPasswordConfirmation: Boolean = false,
    val showDeleteAccountConfirmation: Boolean = false,
    val isDeletingAccount: Boolean = false
) : BaseContract.UiState

sealed class SettingsUiIntent : BaseContract.UiIntent {
    data object ClickCurrency : SettingsUiIntent()
    data class CurrencySelected(val currency: String) : SettingsUiIntent()
    data object DismissCurrencyPicker : SettingsUiIntent()
    data class PreviousNamesToggled(val show: Boolean) : SettingsUiIntent()
    data class SyncIndicatorToggled(val show: Boolean) : SettingsUiIntent()
    data class LockToggled(val lock: Boolean) : SettingsUiIntent()
    data class ThemeModeSelected(val mode: ThemeMode) : SettingsUiIntent()
    data object ClickChangePassword : SettingsUiIntent()
    data object DismissPasswordConfirmation : SettingsUiIntent()
    data object ConfirmChangePassword : SettingsUiIntent()
    data object ClickDeleteAccount : SettingsUiIntent()
    data object DismissDeleteAccount : SettingsUiIntent()
    data object ConfirmDeleteAccount : SettingsUiIntent()
}

sealed class SettingsUiEffect : BaseContract.UiEffect {
    // The session is already closed: the recovery flow starts with the account's email filled in
    data class NavigateToChangePassword(val email: String) : SettingsUiEffect()
    // The account and the local data are gone: back to the start
    data object NavigateToLogin : SettingsUiEffect()
    data class ShowError(val message: UiText) : SettingsUiEffect()
}
