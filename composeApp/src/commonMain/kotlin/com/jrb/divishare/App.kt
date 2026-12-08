package com.jrb.divishare

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.jrb.divishare.data.sync.LiveUpdateClient
import com.jrb.divishare.presentation.component.ProvideRootImeHeight
import com.jrb.divishare.presentation.navigation.AppNavigation
import com.jrb.divishare.presentation.theme.DiviShareTheme
import org.koin.compose.koinInject

@Composable
fun App() {
    DiviShareTheme {
        KeepUpToDate()
        ProvideRootImeHeight { AppNavigation() }
    }
}

// The live connection only exists while the app is in front, so it costs no battery in the background
@Composable
private fun KeepUpToDate(liveUpdates: LiveUpdateClient = koinInject()) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { liveUpdates.run() }
    }
}
