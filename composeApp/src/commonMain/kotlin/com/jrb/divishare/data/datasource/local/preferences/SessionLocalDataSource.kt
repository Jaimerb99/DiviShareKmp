package com.jrb.divishare.data.datasource.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jrb.divishare.utils.generateUuid
import kotlinx.coroutines.flow.first

data class Session(
    val userId: String,
    val email: String,
    val accessToken: String,
    val refreshToken: String
)

// FIXME: tokens are stored in plain DataStore; move them to platform secure storage (Keystore / Keychain)
class SessionLocalDataSource(
    private val dataStore: DataStore<Preferences>
) {
    private val userIdKey = stringPreferencesKey("USER_ID")
    private val emailKey = stringPreferencesKey("USER_EMAIL")
    private val accessTokenKey = stringPreferencesKey("ACCESS_TOKEN")
    private val refreshTokenKey = stringPreferencesKey("REFRESH_TOKEN")
    private val deviceIdKey = stringPreferencesKey("DEVICE_ID")

    suspend fun getSession(): Session? {
        val preferences = dataStore.data.first()
        return Session(
            userId = preferences[userIdKey] ?: return null,
            email = preferences[emailKey] ?: return null,
            accessToken = preferences[accessTokenKey] ?: return null,
            refreshToken = preferences[refreshTokenKey] ?: return null
        )
    }

    suspend fun getUserId(): String? = dataStore.data.first()[userIdKey]

    suspend fun isLoggedIn(): Boolean = getSession() != null

    suspend fun saveSession(session: Session) {
        dataStore.edit {
            it[userIdKey] = session.userId
            it[emailKey] = session.email
            it[accessTokenKey] = session.accessToken
            it[refreshTokenKey] = session.refreshToken
        }
    }

    suspend fun updateTokens(accessToken: String, refreshToken: String) {
        dataStore.edit {
            it[accessTokenKey] = accessToken
            it[refreshTokenKey] = refreshToken
        }
    }

    suspend fun clearSession() {
        dataStore.edit {
            it.remove(userIdKey)
            it.remove(emailKey)
            it.remove(accessTokenKey)
            it.remove(refreshTokenKey)
        }
    }

    suspend fun getOrCreateDeviceId(): String {
        val preferences = dataStore.edit {
            if (it[deviceIdKey] == null) it[deviceIdKey] = generateUuid()
        }
        return requireNotNull(preferences[deviceIdKey])
    }
}
