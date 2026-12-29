package com.jrb.divishare.data.datasource.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jrb.divishare.utils.generateUuid
import com.jrb.divishare.data.datasource.local.secure.PreferencesSecretStore
import com.jrb.divishare.data.datasource.local.secure.SecretStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class Session(
    val userId: String,
    val email: String,
    val accessToken: String,
    val refreshToken: String
)

/** Everything that belongs to the signed-in account. The tokens are apart, in [secrets]: on a phone, protected by the system. */
class SessionLocalDataSource(
    private val dataStore: DataStore<Preferences>,
    private val largeValues: LargeValues = DataStoreLargeValues(dataStore),
    private val secrets: SecretStore = PreferencesSecretStore(dataStore)
) {
    private val userIdKey = stringPreferencesKey("USER_ID")
    private val emailKey = stringPreferencesKey("USER_EMAIL")
    private val expiredEmailKey = stringPreferencesKey("expired_email")
    private val deviceIdKey = stringPreferencesKey("DEVICE_ID")
    // Stays after signing out: it says whose the groups left on the device are
    private val lastUserIdKey = stringPreferencesKey("LAST_USER_ID")
    private val profileKey = stringPreferencesKey("PROFILE")
    private val avatarKey = "OWN_AVATAR"
    private val localAccountKey = booleanPreferencesKey("LOCAL_ACCOUNT")
    private val pendingSyncKey = "PENDING_LOCAL_SYNC"
    private val pendingAvatarKey = "PENDING_AVATAR"

    suspend fun getSession(): Session? {
        val preferences = dataStore.data.first()
        // An account that only exists on this device has no tokens
        val isLocal = preferences[localAccountKey] == true
        return Session(
            userId = preferences[userIdKey] ?: return null,
            email = preferences[emailKey] ?: return null,
            accessToken = secret(ACCESS_TOKEN) ?: if (isLocal) "" else return null,
            refreshToken = secret(REFRESH_TOKEN) ?: if (isLocal) "" else return null
        )
    }

    // Versions before 1.1.0 kept the tokens with the preferences: they are moved the first time they are needed
    private suspend fun secret(name: String): String? {
        secrets.read(name)?.let { return it }
        val preferences = dataStore.data.first()
        val old = TOKENS.associateWith { preferences[stringPreferencesKey(it)] ?: return null }
        secrets.write(old)
        forgetOldPlace()
        return old[name]
    }

    private suspend fun forgetOldPlace() {
        if (!secrets.isApart) return
        dataStore.edit { preferences -> TOKENS.forEach { preferences -= stringPreferencesKey(it) } }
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
    suspend fun getPendingSync(): String? = largeValues.observe(pendingSyncKey).first()

    suspend fun savePendingSync(json: String) = largeValues.put(pendingSyncKey, json)

    suspend fun clearPendingSync() = largeValues.remove(listOf(pendingSyncKey))

    /** Picture (base64 JPEG) chosen while it could not be uploaded, kept until the server has it. */
    suspend fun getPendingAvatar(): String? = largeValues.observe(pendingAvatarKey).first()

    fun observeHasPendingAvatar(): Flow<Boolean> = largeValues.observe(pendingAvatarKey).map { it != null }

    suspend fun savePendingAvatar(base64: String) = largeValues.put(pendingAvatarKey, base64)

    suspend fun clearPendingAvatar() = largeValues.remove(listOf(pendingAvatarKey))

    fun observeSignedIn(): Flow<Boolean> = dataStore.data.map { it[userIdKey] != null }

    suspend fun getUserId(): String? = dataStore.data.first()[userIdKey]

    suspend fun getLastUserId(): String? = dataStore.data.first().let { it[userIdKey] ?: it[lastUserIdKey] }

    suspend fun isLoggedIn(): Boolean = getSession() != null

    suspend fun saveSession(session: Session) {
        // First the tokens: whoever sees that there is somebody signed in will ask for them
        updateTokens(session.accessToken, session.refreshToken)
        dataStore.edit {
            it[userIdKey] = session.userId
            it[lastUserIdKey] = session.userId
            it[emailKey] = session.email
            it -= expiredEmailKey
            // Not remove(): it returns the value, and in the browser a missing Boolean cannot be cast
            it -= localAccountKey
        }
    }

    /** Last known profile as JSON, so the app can show the user's name and picture without a connection. */
    fun observeProfile(): Flow<String?> = dataStore.data.map { it[profileKey] }

    suspend fun saveProfile(json: String) {
        dataStore.edit { it[profileKey] = json }
    }

    /** Small copy of the user's own picture (base64 JPEG): it stays available however long the app is offline. */
    fun observeAvatar(): Flow<String?> = largeValues.observe(avatarKey)

    suspend fun saveAvatar(base64: String) = largeValues.put(avatarKey, base64)

    suspend fun updateTokens(accessToken: String, refreshToken: String) {
        secrets.write(mapOf(ACCESS_TOKEN to accessToken, REFRESH_TOKEN to refreshToken))
        forgetOldPlace()
    }

    /** The server does not accept it any more. Unlike when they leave themselves, the login screen will say why they are there. */
    suspend fun expireSession() {
        val email = dataStore.data.first()[emailKey]
        // Before it is cleared: as soon as it is, the login screen opens and asks for it
        if (email != null) dataStore.edit { it[expiredEmailKey] = email }
        clearSession()
    }

    /** The email of the session that has expired, only once. */
    suspend fun takeExpiredEmail(): String? {
        val email = dataStore.data.first()[expiredEmailKey]
        if (email != null) dataStore.edit { it -= expiredEmailKey }
        return email
    }

    suspend fun clearSession() {
        largeValues.remove(listOf(avatarKey, pendingSyncKey, pendingAvatarKey))
        secrets.clear(TOKENS)
        forgetOldPlace()
        dataStore.edit {
            it -= userIdKey
            it -= emailKey
            it -= profileKey
            it -= localAccountKey
        }
    }

    suspend fun getOrCreateDeviceId(): String {
        val preferences = dataStore.edit {
            if (it[deviceIdKey] == null) it[deviceIdKey] = generateUuid()
        }
        return requireNotNull(preferences[deviceIdKey])
    }

    private companion object {
        const val ACCESS_TOKEN = "ACCESS_TOKEN"
        const val REFRESH_TOKEN = "REFRESH_TOKEN"
        val TOKENS = setOf(ACCESS_TOKEN, REFRESH_TOKEN)
    }
}
