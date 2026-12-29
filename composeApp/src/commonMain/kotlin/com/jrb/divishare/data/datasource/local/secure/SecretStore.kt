package com.jrb.divishare.data.datasource.local.secure

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/** Where the tokens of the session are kept: whoever has them is that person for the server. */
interface SecretStore {
    /** False when it is the same place as the rest of the preferences. */
    val isApart: Boolean

    suspend fun read(name: String): String?

    /** All or none: a session with half of its tokens is no use. */
    suspend fun write(values: Map<String, String>)
    suspend fun clear(names: Set<String>)
}

/**
 * On a phone: the system keeps the key (Keystore on Android) or the text itself (Keychain on iOS), and neither leaves the
 * device, not even in a backup.
 */
abstract class SystemSecretStore : SecretStore {
    override val isApart = true
    private val mutex = Mutex()
    private var known: Map<String, String>? = null

    /** Null when there is nothing or it cannot be read now. */
    protected abstract suspend fun load(): String?

    /** False when the system refuses. [text] is null to delete it. */
    protected abstract suspend fun save(text: String?): Boolean

    override suspend fun read(name: String): String? = mutex.withLock { current()[name] }

    // If the system fails (it happens on some phones) the session lasts until the app is closed, which is better than not
    // letting anybody in and than writing the tokens unprotected
    override suspend fun write(values: Map<String, String>) = mutex.withLock {
        val all = current() + values
        known = all
        save(Json.encodeToString(all))
        Unit
    }

    override suspend fun clear(names: Set<String>) = mutex.withLock {
        val left = current() - names
        known = left
        save(if (left.isEmpty()) null else Json.encodeToString(left))
        Unit
    }

    // Not being able to read is not remembered: a phone that has just been turned on gives nothing until it is unlocked
    private suspend fun current(): Map<String, String> = known ?: load()
        ?.let { text -> runCatching { Json.decodeFromString<Map<String, String>>(text) }.getOrNull() }
        ?.also { known = it }
        .orEmpty()
}

/**
 * With the rest of the preferences. On a computer they are in a folder that only its user can open (AppDataDirectory). In a
 * browser there is nowhere safer that JavaScript can reach: what protects it is that no foreign script runs (the
 * Content-Security-Policy of deploy/Caddyfile.example).
 */
class PreferencesSecretStore(private val dataStore: DataStore<Preferences>) : SecretStore {
    override val isApart = false

    override suspend fun read(name: String): String? = dataStore.data.first()[stringPreferencesKey(name)]

    override suspend fun write(values: Map<String, String>) {
        dataStore.edit { preferences -> values.forEach { (name, value) -> preferences[stringPreferencesKey(name)] = value } }
    }

    override suspend fun clear(names: Set<String>) {
        // With -= and not remove(): in the browser remove() fails when the key is not there
        dataStore.edit { preferences -> names.forEach { preferences -= stringPreferencesKey(it) } }
    }
}
