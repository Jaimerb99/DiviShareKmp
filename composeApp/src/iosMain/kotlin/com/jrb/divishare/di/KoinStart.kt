package com.jrb.divishare.di

import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatformTools

/** Starts Koin once, whether the app was opened by the person or woken up by the system. */
fun startKoinIfNeeded() {
    if (KoinPlatformTools.defaultContext().getOrNull() != null) return
    startKoin { modules(dbModuleiOS, appModule) }
}
