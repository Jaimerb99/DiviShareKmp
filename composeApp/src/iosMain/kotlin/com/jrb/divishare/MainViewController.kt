package com.jrb.divishare

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.ComposeUIViewController
import com.jrb.divishare.di.startKoinIfNeeded

fun MainViewController() = ComposeUIViewController {

    var isKoinInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        startKoinIfNeeded()
        isKoinInitialized = true
    }

    if(isKoinInitialized) {
        App()
    }


}