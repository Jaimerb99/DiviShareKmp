package com.jrb.divishare.platform

import androidx.compose.runtime.Composable

/**
 * Makes the status bar icons readable on the theme in use: light icons when [isDark], dark ones otherwise.
 * With [followSystem] the platform keeps deciding by itself, so that a change of the system theme still reaches the app.
 */
@Composable
expect fun SystemBarsStyle(isDark: Boolean, followSystem: Boolean)
