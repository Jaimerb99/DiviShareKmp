package com.jrb.divishare.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.jrb.divishare.data.datasource.local.preferences.DATA_STORE_FILE_NAME
import com.jrb.divishare.contacts.AndroidContactsReader
import com.jrb.divishare.data.datasource.local.preferences.createDataStore
import com.jrb.divishare.data.datasource.local.secure.KeystoreSecretStore
import com.jrb.divishare.data.datasource.local.secure.SecretStore
import com.jrb.divishare.data.sync.BackgroundSync
import com.jrb.divishare.domain.repo.ContactsReader
import com.jrb.divishare.platform.NoticePoller
import com.jrb.divishare.sync.WorkManagerBackgroundSync
import com.jrb.divishare.sync.WorkManagerNoticePoller
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val dbModuleAndroid = module {

    single<ContactsReader> { AndroidContactsReader(androidContext()) }

    single<SecretStore> { KeystoreSecretStore(androidContext()) }

    single<NoticePoller> { WorkManagerNoticePoller(androidContext()) }

    single<BackgroundSync> { WorkManagerBackgroundSync(androidContext()) }

    single<DataStore<Preferences>> {
        createDataStore(
            producePath = {
                val context = androidContext()
                context.filesDir.resolve(DATA_STORE_FILE_NAME).absolutePath
            }
        )
    }
}