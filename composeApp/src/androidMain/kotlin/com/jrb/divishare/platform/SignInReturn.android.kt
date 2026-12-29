package com.jrb.divishare.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

actual fun createSignInReturn(): SignInReturn? = IntentReturn()

actual fun takeSignInReturn(): Pair<String, String>? = null

/** The address with which the browser opens the app. MainActivity leaves it here. */
object OpenedWith {
    internal val address = MutableStateFlow<String?>(null)

    fun received(value: String?) {
        if (value != null && value.startsWith(APP_ADDRESS)) address.value = value
    }
}

// The same as in AndroidManifest.xml
private const val APP_ADDRESS = "divishare://google"

private class IntentReturn : SignInReturn {
    init { OpenedWith.address.value = null }

    override val address = APP_ADDRESS

    override suspend fun wait(): String? = OpenedWith.address.filterNotNull().first().substringAfter('?', "")

    override fun close() { OpenedWith.address.value = null }
}
