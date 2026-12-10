package com.jrb.divishare.platform

import androidx.compose.runtime.Composable

// A desktop window has no status bar
@Composable
actual fun SystemBarsStyle(isDark: Boolean, followSystem: Boolean) = Unit
