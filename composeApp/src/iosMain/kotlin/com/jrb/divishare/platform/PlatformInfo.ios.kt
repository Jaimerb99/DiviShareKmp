package com.jrb.divishare.platform

import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleCountryCode
import platform.Foundation.countryCode
import platform.Foundation.currentLocale
import platform.Foundation.preferredLanguages

actual fun deviceCountryIso(): String? = NSLocale.currentLocale.countryCode

actual fun deviceLanguageTag(): String = NSLocale.preferredLanguages.firstOrNull() as? String ?: "en"

actual fun countryDisplayName(isoCode: String): String =
    NSLocale.currentLocale.displayNameForKey(NSLocaleCountryCode, value = isoCode) ?: isoCode

actual fun supportsFlagEmoji(): Boolean = true

actual val webSocketSendsHeaders: Boolean = true

actual val fieldNameHidesItsText: Boolean = false
