package com.jrb.divishare

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.jrb.divishare.di.appModule
import com.jrb.divishare.di.dbModuleJvm
import divishare.composeapp.generated.resources.Res
import divishare.composeapp.generated.resources.app_icon
import org.jetbrains.compose.resources.painterResource
import org.koin.core.context.startKoin
import org.koin.mp.KoinPlatformTools

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "DiviShare",
        icon = painterResource(Res.drawable.app_icon)
    ) {


        var isKoinInitialized by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            val alreadyExists = KoinPlatformTools.defaultContext().getOrNull() != null
            if (!alreadyExists) {
                startKoin {
                    modules(dbModuleJvm, appModule)
                }
            }
            if (System.getenv("CLEAN_START") == "true") {
                val dataStore = KoinPlatformTools.defaultContext().get().get<DataStore<Preferences>>()
                dataStore.edit { it.clear() }
            }
            isKoinInitialized = true
        }
        if (isKoinInitialized) {
            App()
        }

    }
}


