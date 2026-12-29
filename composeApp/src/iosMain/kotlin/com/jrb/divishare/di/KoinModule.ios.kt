package com.jrb.divishare.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.jrb.divishare.data.datasource.local.preferences.DATA_STORE_FILE_NAME
import com.jrb.divishare.contacts.IosContactsReader
import com.jrb.divishare.data.datasource.local.preferences.createDataStore
import com.jrb.divishare.data.datasource.local.secure.KeychainSecretStore
import com.jrb.divishare.data.datasource.local.secure.SecretStore
import com.jrb.divishare.data.sync.BackgroundSync
import com.jrb.divishare.domain.repo.ContactsReader
import com.jrb.divishare.sync.BgTaskBackgroundSync
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
val dbModuleiOS = module {

    single<ContactsReader> { IosContactsReader() }
    single<SecretStore> { KeychainSecretStore() }
    single<BackgroundSync> { BgTaskBackgroundSync() }
    single<DataStore<Preferences>> {
        createDataStore(
            producePath = {
                val documentDirectory: NSURL? = NSFileManager.defaultManager.URLForDirectory(
                    directory = NSDocumentDirectory,
                    inDomain = NSUserDomainMask,
                    appropriateForURL = null,
                    create = false,
                    error = null,
                )
                requireNotNull(documentDirectory?.path) + "/$DATA_STORE_FILE_NAME"
            }
        )
    }
}