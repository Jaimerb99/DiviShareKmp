package com.jrb.divishare.platform

import androidx.compose.runtime.Composable

/** Intercepts the system back gesture while [enabled]; platforms without one ignore it. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
