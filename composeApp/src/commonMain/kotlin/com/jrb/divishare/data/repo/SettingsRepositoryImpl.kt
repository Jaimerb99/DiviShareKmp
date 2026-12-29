package com.jrb.divishare.data.repo

import com.jrb.divishare.data.datasource.local.preferences.PreferencesLocalDataSource
import com.jrb.divishare.domain.model.AppSettings
import com.jrb.divishare.domain.model.ThemeMode
import com.jrb.divishare.domain.repo.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class SettingsRepositoryImpl(
    private val preferences: PreferencesLocalDataSource
) : SettingsRepository {

    private val defaults = AppSettings()

    override fun observeSettings(): Flow<AppSettings> = combine(
        preferences.observeDefaultCurrency(),
        preferences.observeShowPreviousNames(),
        preferences.observeShowSyncIndicator(),
        preferences.observeThemeMode(),
        preferences.observeLockApp()
    ) { currency, showPreviousNames, showSyncIndicator, themeMode, lockApp ->
        AppSettings(
            defaultCurrency = currency ?: defaults.defaultCurrency,
            showPreviousNames = showPreviousNames ?: defaults.showPreviousNames,
            showSyncIndicator = showSyncIndicator ?: defaults.showSyncIndicator,
            themeMode = ThemeMode.entries.firstOrNull { it.name == themeMode } ?: defaults.themeMode,
            lockApp = lockApp
        )
    }

    override suspend fun setDefaultCurrency(currency: String) = preferences.setDefaultCurrency(currency)

    override suspend fun setShowPreviousNames(show: Boolean) = preferences.setShowPreviousNames(show)

    override suspend fun setShowSyncIndicator(show: Boolean) = preferences.setShowSyncIndicator(show)

    override suspend fun setLockApp(lock: Boolean) = preferences.setLockApp(lock)

    override suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode.name)
}
