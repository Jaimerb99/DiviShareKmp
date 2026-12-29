package com.jrb.divishare.platform

/**
 * How the browser gives the app back what it has after signing in with Google (docs/GOOGLE.md of the server). Nothing is opened until [address] is read.
 * Whoever makes one has to [close] it, also when the person gives up.
 */
interface SignInReturn {
    /** Where the browser has to come back. The server only accepts the ones of our apps (services/GoogleSignIn.kt). */
    val address: String

    /** On the web the app itself is what leaves: true, and it goes on when it is loaded again ([takeSignInReturn]). [ticket] is what it has to remember. */
    fun leave(url: String, ticket: String): Boolean = false

    /** What the address brought after the question mark: "code=...", or "error=...". Null when there is nothing else to wait for. */
    suspend fun wait(): String?

    fun close()
}

/** Null where it is not offered. */
expect fun createSignInReturn(): SignInReturn?

/** On the web, the ticket and the answer of whoever has just come back from Google. Once. */
expect fun takeSignInReturn(): Pair<String, String>?
