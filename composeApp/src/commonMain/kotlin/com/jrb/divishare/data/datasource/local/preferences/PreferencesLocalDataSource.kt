package com.jrb.divishare.data.datasource.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

class PreferencesLocalDataSource(
    private val dataStore: DataStore<Preferences>
) {
    private val hasSeenOnboardingKey = booleanPreferencesKey("HAS_SEEN_ONBOARDING")
    private val defaultCurrencyKey = stringPreferencesKey("DEFAULT_CURRENCY")
    private val showPreviousNamesKey = booleanPreferencesKey("SHOW_PREVIOUS_NAMES")
    private val showSyncIndicatorKey = booleanPreferencesKey("SHOW_SYNC_INDICATOR")
    private val themeModeKey = stringPreferencesKey("THEME_MODE")
    private val noticesOnKey = booleanPreferencesKey("NOTICES_ON")
    private val noticesOfferedKey = booleanPreferencesKey("NOTICES_OFFERED")
    private val lastNoticeKey = longPreferencesKey("LAST_NOTICE")
    private val lockAppKey = booleanPreferencesKey("LOCK_APP")
    private val ratesKey = stringPreferencesKey("EXCHANGE_RATES")

    suspend fun getHasSeenOnboarding(): Boolean {
        return dataStore.data.map { it[hasSeenOnboardingKey] ?: false }.firstOrNull() ?: false
    }

    suspend fun setHasSeenOnboarding(hasSeen: Boolean) {
        dataStore.edit { it[hasSeenOnboardingKey] = hasSeen }
    }

    fun observeDefaultCurrency(): Flow<String?> = dataStore.data.map { it[defaultCurrencyKey] }

    suspend fun setDefaultCurrency(currency: String) {
        dataStore.edit { it[defaultCurrencyKey] = currency }
    }

    fun observeShowPreviousNames(): Flow<Boolean?> = dataStore.data.map { it[showPreviousNamesKey] }

    suspend fun setShowPreviousNames(show: Boolean) {
        dataStore.edit { it[showPreviousNamesKey] = show }
    }

    fun observeShowSyncIndicator(): Flow<Boolean?> = dataStore.data.map { it[showSyncIndicatorKey] }

    suspend fun setShowSyncIndicator(show: Boolean) {
        dataStore.edit { it[showSyncIndicatorKey] = show }
    }

    fun observeThemeMode(): Flow<String?> = dataStore.data.map { it[themeModeKey] }

    suspend fun setThemeMode(mode: String) {
        dataStore.edit { it[themeModeKey] = mode }
    }

    /** Last exchange rates received, as JSON: the calculator keeps working offline with them. */
    fun observeRates(): Flow<String?> = dataStore.data.map { it[ratesKey] }

    suspend fun saveRates(json: String) {
        dataStore.edit { it[ratesKey] = json }
    }

    fun observeNoticesOn(): Flow<Boolean> = dataStore.data.map { it[noticesOnKey] == true }.distinctUntilChanged()

    suspend fun setNoticesOn(isOn: Boolean) {
        dataStore.edit { it[noticesOnKey] = isOn }
    }

    fun observeNoticesOffered(): Flow<Boolean> = dataStore.data.map { it[noticesOfferedKey] == true }.distinctUntilChanged()

    suspend fun setNoticesOffered() {
        dataStore.edit { it[noticesOfferedKey] = true }
    }

    /** The last thing this device was told, for asking only what came after. */
    suspend fun getLastNotice(): Long? = dataStore.data.first()[lastNoticeKey]

    suspend fun setLastNotice(id: Long) {
        dataStore.edit { it[lastNoticeKey] = id }
    }

    fun observeLockApp(): Flow<Boolean> = dataStore.data.map { it[lockAppKey] == true }.distinctUntilChanged()

    suspend fun setLockApp(lock: Boolean) {
        dataStore.edit { it[lockAppKey] = lock }
    }

    suspend fun clearPreferences() {
        dataStore.edit { it.clear() }
    }
}
