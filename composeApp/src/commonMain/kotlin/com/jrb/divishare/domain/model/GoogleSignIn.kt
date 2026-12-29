package com.jrb.divishare.domain.model

/** The [url] to open in the browser, and the [ticket] that only this device has. Without it, what the browser brings back is no use. */
data class GoogleStart(val url: String, val ticket: String)

/** The way back from Google, enough to ask for the session. It is good for a few minutes. */
data class GoogleReturn(val ticket: String, val code: String)

sealed interface GoogleResult {
    data object SignedIn : GoogleResult

    /** There is an account with that email already. Its password is asked for once, to join both. */
    data class PasswordNeeded(val email: String) : GoogleResult
}
