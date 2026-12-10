package com.jrb.divishare.platform

import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleCurrencyCode
import platform.Foundation.currentLocale

// An unknown code comes back as itself
actual fun currencyName(code: String): String? =
    NSLocale.currentLocale.displayNameForKey(NSLocaleCurrencyCode, code)?.takeIf { it != code }
