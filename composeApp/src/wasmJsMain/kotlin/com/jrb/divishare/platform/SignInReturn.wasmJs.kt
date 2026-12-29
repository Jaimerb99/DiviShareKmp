package com.jrb.divishare.platform

import kotlinx.coroutines.awaitCancellation

actual fun createSignInReturn(): SignInReturn? = PageReturn

actual fun takeSignInReturn(): Pair<String, String>? = takeAnswer().takeIf { '\n' in it }?.let { it.substringBefore('\n') to it.substringAfter('\n') }

/** In the same tab: another window would be stopped by the browsers that do not like them. google.js keeps the answer and loads the app again. */
private object PageReturn : SignInReturn {
    override val address: String get() = pageAddress()

    override fun leave(url: String, ticket: String): Boolean {
        // Whoever was invited does not lose the invitation for having to sign in
        (AppLinks.pending.value as? AppLink.Join)?.let { keepLink("?join=${it.code}") }
        goAway(url, ticket)
        return true
    }

    override suspend fun wait(): String? = awaitCancellation()

    override fun close() = Unit
}

@JsFun("() => new URL('google.html', location.href.split(/[?#]/)[0]).href")
private external fun pageAddress(): String

@JsFun("(link) => sessionStorage.setItem('divishare-link', link)")
private external fun keepLink(link: String)

// Of this tab, and gone with it
@JsFun("(url, ticket) => { sessionStorage.setItem('divishare-google-ticket', ticket); location.assign(url); }")
private external fun goAway(url: String, ticket: String)

@JsFun(
    """() => {
        const ticket = sessionStorage.getItem('divishare-google-ticket') || '', answer = sessionStorage.getItem('divishare-google-answer') || '';
        if (!answer) return '';
        sessionStorage.removeItem('divishare-google-ticket'); sessionStorage.removeItem('divishare-google-answer');
        return ticket + '\n' + answer;
    }"""
)
private external fun takeAnswer(): String
