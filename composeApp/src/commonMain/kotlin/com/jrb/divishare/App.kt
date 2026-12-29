package com.jrb.divishare

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.jrb.divishare.data.sync.LiveUpdateClient
import com.jrb.divishare.domain.model.ThemeMode
import com.jrb.divishare.domain.repo.SettingsRepository
import com.jrb.divishare.platform.SystemBarsStyle
import com.jrb.divishare.presentation.component.AppLock
import com.jrb.divishare.presentation.component.ProvideRootImeHeight
import com.jrb.divishare.presentation.component.clearFocusOnTap
import com.jrb.divishare.presentation.navigation.AppNavigation
import com.jrb.divishare.presentation.theme.DiviShareTheme
import com.jrb.divishare.presentation.theme.themeVariantOf
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.compose.koinInject

@Composable
fun App(settingsRepository: SettingsRepository = koinInject()) {
    val themeModeFlow = remember(settingsRepository) {
        settingsRepository.observeSettings().map { it.themeMode }.distinctUntilChanged()
    }
    val lockFlow = remember(settingsRepository) { settingsRepository.observeSettings().map { it.lockApp }.distinctUntilChanged() }
    // Null for the moment it takes to be read: nothing is shown until it is known whether it has to be hidden
    val lockApp by lockFlow.collectAsState(initial = null)
    val themeMode by themeModeFlow.collectAsState(initial = ThemeMode.SYSTEM)
    DiviShareTheme(variant = themeVariantOf(themeMode, systemIsDark = isSystemInDarkTheme())) {
        SystemBarsStyle(isDark = DiviShareTheme.isDark, followSystem = themeMode == ThemeMode.SYSTEM)
        KeepUpToDate()
        ProvideRootImeHeight { // Everything ends above the keyboard, so what is being written is never behind it
            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding().clearFocusOnTap()) { lockApp?.let { isOn -> AppLock(isOn) { AppNavigation() } } } }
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
