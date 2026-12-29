package com.jrb.divishare.platform

import kotlinx.browser.window

actual fun deviceLanguageTag(): String = window.navigator.language.ifBlank { "en" }

// "es-ES" says the country; "es" alone does not
actual fun deviceCountryIso(): String? =
    deviceLanguageTag().split('-').drop(1).lastOrNull { it.length == 2 }?.uppercase()

actual fun countryDisplayName(isoCode: String): String = displayName(isoCode, "region").ifBlank { isoCode }

// The fonts the browser draws the app with have no emoji: the flags are drawn as pictures
actual fun supportsFlagEmoji(): Boolean = false

actual val webSocketSendsHeaders: Boolean = false

@JsFun(
    """(code, type) => {
        try { return new Intl.DisplayNames([navigator.language || 'en'], { type: type }).of(code) || ''; } catch (e) { return ''; }
    }"""
)
internal external fun displayName(code: String, type: String): String

actual val fieldNameHidesItsText: Boolean = false
