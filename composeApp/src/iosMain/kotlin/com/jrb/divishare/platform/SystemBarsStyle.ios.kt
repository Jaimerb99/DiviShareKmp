package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.uikit.LocalUIViewController
import platform.UIKit.UIUserInterfaceStyleDark
import platform.UIKit.UIUserInterfaceStyleLight
import platform.UIKit.UIUserInterfaceStyleUnspecified

// The status bar takes its style from the interface style of the screen. It is only forced when the person chose a
// theme: forcing it while following the system would hide the changes of the system theme from the app.
@Composable
actual fun SystemBarsStyle(isDark: Boolean, followSystem: Boolean) {
    val controller = LocalUIViewController.current
    SideEffect {
        controller.overrideUserInterfaceStyle = when {
            followSystem -> UIUserInterfaceStyleUnspecified
            isDark -> UIUserInterfaceStyleDark
            else -> UIUserInterfaceStyleLight
        }
    }
}
