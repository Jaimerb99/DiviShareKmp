package com.jrb.divishare

import android.app.Application
import com.jrb.divishare.di.appModule
import com.jrb.divishare.di.dbModuleAndroid
import com.jrb.divishare.platform.NoticeAlarm
import com.jrb.divishare.sync.NoticeSettings
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

class MyApp : Application() {

    override fun onCreate() {
        super.onCreate()
        NoticeSettings.icon = R.drawable.ic_notice

        startKoin {
            androidContext(this@MyApp) // Required for Android

            modules(
                dbModuleAndroid, // Android-specific modules
                appModule, // Common Koin modules
                module { single<NoticeAlarm> { FirebaseAlarm(androidContext()) } }
            )
        }
    }
}
