package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.Desktop
import java.net.URI
import java.net.URLEncoder

@Composable
actual fun rememberTextSharer(): TextSharer = remember {
    TextSharer { text ->
        runCatching { Desktop.getDesktop().browse(URI("https://wa.me/?text=" + URLEncoder.encode(text, "UTF-8").replace("+", "%20"))) }
    }
}
