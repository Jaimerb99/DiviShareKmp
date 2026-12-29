package com.jrb.divishare.platform

import java.util.Locale

actual fun deviceCountryIso(): String? = Locale.getDefault().country.takeIf { it.isNotBlank() }

actual fun deviceLanguageTag(): String = Locale.getDefault().toLanguageTag()

actual fun countryDisplayName(isoCode: String): String =
    Locale.Builder().setRegion(isoCode).build().getDisplayCountry(Locale.getDefault()).ifBlank { isoCode }

actual fun supportsFlagEmoji(): Boolean = !System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)

actual val webSocketSendsHeaders: Boolean = true

actual val fieldNameHidesItsText: Boolean = false
