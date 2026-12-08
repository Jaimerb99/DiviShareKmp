package com.jrb.divishare.platform

/** ISO 3166 code of the country set on the device (for example "ES"), or null when it is unknown. */
expect fun deviceCountryIso(): String?

/** Language of the device as a BCP 47 tag (for example "es-ES"), sent to the server so its messages come in that language. */
expect fun deviceLanguageTag(): String

/** Name of the country in the language of the device. */
expect fun countryDisplayName(isoCode: String): String

/** False where the system fonts have no flag emoji (Windows), so flags are drawn as pictures there. */
expect fun supportsFlagEmoji(): Boolean
