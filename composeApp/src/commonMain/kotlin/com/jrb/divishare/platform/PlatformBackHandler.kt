package com.jrb.divishare.platform

import androidx.compose.runtime.Composable

/** Intercepts the system back gesture while [enabled]; platforms without one ignore it. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

/** For the sheets and dialogs: elsewhere the system closes them, but in the browser "back" would take the screen behind. */
@Composable
fun BrowserBackCloses(onDismiss: () -> Unit) {
    if (isBrowser) PlatformBackHandler(enabled = true, onBack = onDismiss)
}
