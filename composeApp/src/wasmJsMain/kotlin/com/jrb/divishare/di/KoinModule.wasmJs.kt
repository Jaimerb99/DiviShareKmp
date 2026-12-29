package com.jrb.divishare.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.jrb.divishare.contacts.WebContactsReader
import com.jrb.divishare.data.datasource.local.preferences.BrowserLargeValues
import com.jrb.divishare.data.datasource.local.preferences.LargeValues
import com.jrb.divishare.data.datasource.local.preferences.createDataStore
import com.jrb.divishare.data.sync.BackgroundSync
import com.jrb.divishare.domain.repo.ContactsReader
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.koin.mp.KoinPlatformTools

/** What only the browser provides; the shared part is in appModule. */
val dbModuleWeb = module {

    single<ContactsReader> { WebContactsReader() }

    // A page cannot work while it is closed: changes are sent while it is open and the next time it opens
    single<BackgroundSync> { object : BackgroundSync { override fun schedule() = Unit } }

    single<DataStore<Preferences>> { createDataStore() }
    single<LargeValues> { BrowserLargeValues }
}

/** Starts Koin once. */
fun startKoinIfNeeded() {
    if (KoinPlatformTools.defaultContext().getOrNull() != null) return
    startKoin { modules(dbModuleWeb, appModule) }
}
