package com.jrb.divishare.platform

import java.util.Currency
import java.util.Locale

// An unknown code makes getInstance fail, and an unnamed one comes back as its own code
actual fun currencyName(code: String): String? =
    runCatching { Currency.getInstance(code).getDisplayName(Locale.getDefault()) }.getOrNull()?.takeIf { it != code }
