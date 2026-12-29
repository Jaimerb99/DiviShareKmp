package com.jrb.divishare.platform

// The browser answers with the code itself when it does not know the currency
actual fun currencyName(code: String): String? = displayName(code, "currency").takeIf { it.isNotBlank() && it != code }
