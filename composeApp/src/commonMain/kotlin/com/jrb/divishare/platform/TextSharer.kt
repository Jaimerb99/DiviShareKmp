package com.jrb.divishare.platform

import androidx.compose.runtime.Composable

/** Sends a text to whoever the person chooses: the share sheet where there is one, and if not WhatsApp in the browser. */
fun interface TextSharer {
    fun share(text: String)
}

@Composable
expect fun rememberTextSharer(): TextSharer
