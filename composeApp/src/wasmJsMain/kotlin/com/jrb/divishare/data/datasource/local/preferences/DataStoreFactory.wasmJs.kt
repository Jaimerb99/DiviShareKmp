package com.jrb.divishare.data.datasource.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.WebLocalStorage
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer

/** Preferences and session kept in the localStorage of the browser, under [DATA_STORE_FILE_NAME]. */
fun createDataStore(): DataStore<Preferences> = DataStoreFactory.create(
    storage = WebLocalStorage(
        serializer = PreferencesSerializer,
        name = DATA_STORE_FILE_NAME
    )
)
