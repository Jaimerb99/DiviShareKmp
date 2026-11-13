package com.jrb.divishare.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.jrb.divishare.data.datasource.local.db.AppDatabase
import com.jrb.divishare.data.datasource.local.preferences.DATA_STORE_FILE_NAME
import com.jrb.divishare.data.datasource.local.preferences.createDataStore
import org.koin.dsl.module

val dbModuleJvm = module {


   single<DataStore<Preferences>> {
        createDataStore(
            producePath = {
                // Guarda las preferencias en la carpeta temporal o Home del usuario en PC/Mac
                val homeDir = System.getProperty("user.home")
                "$homeDir/$DATA_STORE_FILE_NAME"
            }
        )
    }
}