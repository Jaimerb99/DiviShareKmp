package com.jrb.divishare.platform

/** Name of a currency in the language of the device, or null when the system does not know that currency. */
expect fun currencyName(code: String): String?
