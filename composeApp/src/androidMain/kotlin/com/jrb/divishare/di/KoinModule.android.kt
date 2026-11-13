package com.jrb.divishare.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.jrb.divishare.data.datasource.local.preferences.DATA_STORE_FILE_NAME
import com.jrb.divishare.data.datasource.local.preferences.createDataStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val dbModuleAndroid = module {


    single<DataStore<Preferences>> {
        createDataStore(
            producePath = {
                val context = androidContext()
                context.filesDir.resolve(DATA_STORE_FILE_NAME).absolutePath
            }
        )
    }
}