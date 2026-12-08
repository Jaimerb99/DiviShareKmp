package com.jrb.divishare.data.datasource.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jrb.divishare.utils.generateUuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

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
    private val profileKey = stringPreferencesKey("PROFILE")
    private val avatarKey = stringPreferencesKey("OWN_AVATAR")
    private val localAccountKey = booleanPreferencesKey("LOCAL_ACCOUNT")
    private val pendingSyncKey = stringPreferencesKey("PENDING_LOCAL_SYNC")
    private val pendingAvatarKey = stringPreferencesKey("PENDING_AVATAR")

    suspend fun getSession(): Session? {
        val preferences = dataStore.data.first()
        return Session(
            userId = preferences[userIdKey] ?: return null,
            email = preferences[emailKey] ?: return null,
            // An account that only exists on this device has no tokens
            accessToken = preferences[accessTokenKey].orEmpty(),
            refreshToken = preferences[refreshTokenKey].orEmpty()
        )
    }

    /** True while the account was created without a connection and has not been activated yet. */
    suspend fun isLocalAccount(): Boolean = dataStore.data.first()[localAccountKey] == true

    fun observeLocalAccount(): Flow<Boolean> = dataStore.data.map { it[localAccountKey] == true }

    suspend fun saveLocalAccount(userId: String, email: String) {
        dataStore.edit {
            it[userIdKey] = userId
            it[emailKey] = email
            it[localAccountKey] = true
        }
    }

    /** What still has to be uploaded after the account was activated (JSON), kept until the server has it all. */
    suspend fun getPendingSync(): String? = dataStore.data.first()[pendingSyncKey]

    suspend fun savePendingSync(json: String) {
        dataStore.edit { it[pendingSyncKey] = json }
    }

    suspend fun clearPendingSync() {
        dataStore.edit { it.remove(pendingSyncKey) }
    }

    /** Picture (base64 JPEG) chosen while it could not be uploaded, kept until the server has it. */
    suspend fun getPendingAvatar(): String? = dataStore.data.first()[pendingAvatarKey]

    fun observeHasPendingAvatar(): Flow<Boolean> = dataStore.data.map { it[pendingAvatarKey] != null }

    suspend fun savePendingAvatar(base64: String) {
        dataStore.edit { it[pendingAvatarKey] = base64 }
    }

    suspend fun clearPendingAvatar() {
        dataStore.edit { it.remove(pendingAvatarKey) }
    }

    fun observeSignedIn(): Flow<Boolean> = dataStore.data.map { it[userIdKey] != null }

    suspend fun getUserId(): String? = dataStore.data.first()[userIdKey]

    suspend fun isLoggedIn(): Boolean = getSession() != null

    suspend fun saveSession(session: Session) {
        dataStore.edit {
            it[userIdKey] = session.userId
            it[emailKey] = session.email
            it[accessTokenKey] = session.accessToken
            it[refreshTokenKey] = session.refreshToken
            it.remove(localAccountKey)
        }
    }

    /** Last known profile as JSON, so the app can show the user's name and picture without a connection. */
    fun observeProfile(): Flow<String?> = dataStore.data.map { it[profileKey] }

    suspend fun saveProfile(json: String) {
        dataStore.edit { it[profileKey] = json }
    }

    /** Small copy of the user's own picture (base64 JPEG): it stays available however long the app is offline. */
    fun observeAvatar(): Flow<String?> = dataStore.data.map { it[avatarKey] }

    suspend fun saveAvatar(base64: String) {
        dataStore.edit { it[avatarKey] = base64 }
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
            it.remove(profileKey)
            it.remove(avatarKey)
            it.remove(localAccountKey)
            it.remove(pendingSyncKey)
            it.remove(pendingAvatarKey)
        }
    }

    suspend fun getOrCreateDeviceId(): String {
        val preferences = dataStore.edit {
            if (it[deviceIdKey] == null) it[deviceIdKey] = generateUuid()
        }
        return requireNotNull(preferences[deviceIdKey])
    }
}
