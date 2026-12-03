package com.jrb.divishare.data.datasource.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

class PreferencesLocalDataSource(
    private val dataStore: DataStore<Preferences>
) {
    private val hasSeenOnboardingKey = booleanPreferencesKey("HAS_SEEN_ONBOARDING")

    suspend fun getHasSeenOnboarding(): Boolean {
        return dataStore.data.map { it[hasSeenOnboardingKey] ?: false }.firstOrNull() ?: false
    }

    suspend fun setHasSeenOnboarding(hasSeen: Boolean) {
        dataStore.edit { it[hasSeenOnboardingKey] = hasSeen }
    }

    suspend fun clearPreferences() {
        dataStore.edit { it.clear() }
    }
}
