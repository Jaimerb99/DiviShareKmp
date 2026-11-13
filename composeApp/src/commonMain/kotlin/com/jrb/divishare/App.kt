package com.jrb.divishare

import androidx.compose.runtime.Composable
import com.jrb.divishare.presentation.navigation.AppNavigation
import com.jrb.divishare.presentation.theme.DiviShareTheme

@Composable
fun App() {
    DiviShareTheme {
        AppNavigation()
    }
}