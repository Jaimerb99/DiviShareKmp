package com.jrb.divishare.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * The back button of the browser (and the gesture of the phone) goes back inside the app instead of leaving the page.
 * The address does not change between screens, so there is always one entry of the history ahead of the first one: going
 * back takes it, whoever is on top answers, and it is put back. When nobody has where to go back to, the page is left.
 */
@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val current by rememberUpdatedState(onBack)
    val handler = remember { { current() } }
    DisposableEffect(enabled) {
        if (enabled) BrowserBack.add(handler)
        onDispose { BrowserBack.remove(handler) }
    }
}

private object BrowserBack {
    private val handlers = mutableListOf<() -> Unit>()
    private var isListening = false

    fun add(handler: () -> Unit) {
        handlers += handler
        if (!isListening) {
            isListening = true
            listenBack(::pressed)
        }
        guard()
    }

    fun remove(handler: () -> Unit) {
        handlers.remove(handler)
    }

    private fun pressed() {
        val last = handlers.lastOrNull() ?: return leave()
        guard()
        last()
    }
}

@JsFun("(onBack) => addEventListener('popstate', () => { if (!(history.state && history.state.divishare)) onBack(); })")
private external fun listenBack(onBack: () -> Unit)

@JsFun("() => { if (!(history.state && history.state.divishare)) history.pushState({ divishare: true }, ''); }")
private external fun guard()

@JsFun("() => history.back()")
private external fun leave()
