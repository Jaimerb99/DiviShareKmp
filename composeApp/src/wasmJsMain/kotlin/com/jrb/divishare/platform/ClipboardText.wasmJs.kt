package com.jrb.divishare.platform

import androidx.compose.ui.platform.Clipboard

// Straight to the browser: it only needs the page to be in front, which it is when a button has just been pressed
actual suspend fun Clipboard.copyPlainText(text: String) = writeText(text)

@JsFun("(text) => { if (navigator.clipboard) navigator.clipboard.writeText(text).catch(() => {}); }")
private external fun writeText(text: String)
