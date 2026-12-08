package com.jrb.divishare.platform

import androidx.compose.ui.platform.Clipboard

/** Puts plain text on the clipboard; building the clip entry is different on every platform. */
expect suspend fun Clipboard.copyPlainText(text: String)
