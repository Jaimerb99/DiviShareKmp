package com.jrb.divishare.data.datasource.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Values of tens of KB (pictures, groups waiting to be uploaded). In the browser they cannot go in the DataStore: a write
 * with one of them can lose the whole file, session included.
 */
interface LargeValues {
    fun observe(name: String): Flow<String?>
    suspend fun put(name: String, value: String)
    suspend fun remove(names: List<String>)
}

class DataStoreLargeValues(private val dataStore: DataStore<Preferences>) : LargeValues {
    override fun observe(name: String): Flow<String?> = dataStore.data.map { it[stringPreferencesKey(name)] }

    override suspend fun put(name: String, value: String) {
        dataStore.edit { it[stringPreferencesKey(name)] = value }
    }

    override suspend fun remove(names: List<String>) {
        dataStore.edit { preferences -> names.forEach { preferences -= stringPreferencesKey(it) } }
    }
}
