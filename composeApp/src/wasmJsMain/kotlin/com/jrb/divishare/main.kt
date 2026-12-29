package com.jrb.divishare

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.jrb.divishare.di.startKoinIfNeeded
import com.jrb.divishare.platform.AppLinks
import com.jrb.divishare.platform.WithEmoji
import kotlinx.browser.document

/** Only by being loaded it teaches kotlinx-datetime the hours of every place. Without it, a browser only knows the ones of where it is. */
@JsModule("@js-joda/timezone")
private external object TimeZones : JsAny

// Used from main, or it would be left out of the published version for not being of any use
private fun loadTimeZones(): JsAny = TimeZones

// boot.js keeps the ones that came before the app had started
@JsFun("(open) => { const links = window.divishareLinks || (window.divishareLinks = []); links.splice(0).forEach((link) => open(link)); links.push = (link) => open(link); }")
private external fun listenLinks(open: (JsString) -> Unit)

/** Entry point of the browser version: draws the app in the page (index.html) once the WebAssembly has loaded. */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    loadTimeZones()
    listenLinks { AppLinks.open(it.toString()) }
    // The loading text of index.html is only for the seconds the WebAssembly takes to arrive
    document.getElementById("loading")?.remove()

    ComposeViewport(document.body!!) {
        var isKoinInitialized by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            startKoinIfNeeded()
            isKoinInitialized = true
        }

        if (isKoinInitialized) {
            WithEmoji { App() }
        }
    }
}
