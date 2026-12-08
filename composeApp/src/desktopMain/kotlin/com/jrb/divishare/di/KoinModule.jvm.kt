package com.jrb.divishare.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.jrb.divishare.data.datasource.local.db.AppDatabase
import com.jrb.divishare.data.datasource.local.preferences.DATA_STORE_FILE_NAME
import com.jrb.divishare.contacts.DesktopContactsReader
import com.jrb.divishare.data.datasource.local.preferences.createDataStore
import com.jrb.divishare.data.sync.BackgroundSync
import com.jrb.divishare.domain.repo.ContactsReader
import com.jrb.divishare.storage.AppDataDirectory
import org.koin.dsl.module
import java.io.File

val dbModuleJvm = module {

    single<ContactsReader> { DesktopContactsReader() }

    // A computer has no system scheduler for this: changes are sent while the app is open and on its next start
    single<BackgroundSync> { object : BackgroundSync { override fun schedule() = Unit } }

    single<DataStore<Preferences>> {
        createDataStore(
            producePath = {
                // Earlier versions kept it directly in the home folder
                val previous = File(System.getProperty("user.home"), DATA_STORE_FILE_NAME)
                AppDataDirectory.file(DATA_STORE_FILE_NAME, previous).absolutePath
            }
        )
    }
}
