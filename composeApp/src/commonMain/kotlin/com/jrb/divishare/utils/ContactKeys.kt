package com.jrb.divishare.utils

// What is sent to the server to find accounts: phones in international format and lower-case emails.

private val PhoneSeparators = Regex("[\\s().\\-]")
private val InternationalPhone = Regex("^\\+[1-9][0-9]{6,14}$")

private const val INTERNATIONAL_PREFIX = "+"
private const val DIALING_PREFIX = "00"
private const val TRUNK_PREFIX = "0"

/**
 * Turns a phone as saved in the address book into international format, or null when it cannot be.
 * A number without country code gets [defaultDialCode] (digits only, for example "34").
 */
fun phoneKeyOf(raw: String, defaultDialCode: String?): String? {
    val cleaned = raw.replace(PhoneSeparators, "")
    val international = when {
        cleaned.startsWith(INTERNATIONAL_PREFIX) -> cleaned
        cleaned.startsWith(DIALING_PREFIX) -> INTERNATIONAL_PREFIX + cleaned.removePrefix(DIALING_PREFIX)
        defaultDialCode != null -> INTERNATIONAL_PREFIX + defaultDialCode + cleaned.removePrefix(TRUNK_PREFIX)
        else -> return null
    }
    return international.takeIf { InternationalPhone.matches(it) }
}

fun hasNoCountryCode(raw: String): Boolean {
    val cleaned = raw.replace(PhoneSeparators, "")
    return cleaned.isNotEmpty() && !cleaned.startsWith(INTERNATIONAL_PREFIX) && !cleaned.startsWith(DIALING_PREFIX)
}

fun emailKeyOf(raw: String): String? =
    raw.trim().lowercase().takeIf { '@' in it && it.length > 2 }

private val OneDigitDialCodes = setOf('1', '7')
private val TwoDigitDialCodes = setOf(
    "20", "27", "30", "31", "32", "33", "34", "36", "39", "40", "41", "43", "44", "45", "46", "47", "48", "49",
    "51", "52", "53", "54", "55", "56", "57", "58", "60", "61", "62", "63", "64", "65", "66",
    "81", "82", "84", "86", "90", "91", "92", "93", "94", "95", "98"
)
private const val THREE_DIGITS = 3
private const val TWO_DIGITS = 2

/**
 * Country calling code of a phone in international format ("+34666666666" gives "34"), or null when the
 * text is not one. Calling codes are prefix-free, so the first match is the right one.
 */
fun dialCodeOf(internationalPhone: String): String? {
    if (!InternationalPhone.matches(internationalPhone)) return null
    val digits = internationalPhone.removePrefix(INTERNATIONAL_PREFIX)
    return when {
        digits.first() in OneDigitDialCodes -> digits.take(1)
        digits.take(TWO_DIGITS) in TwoDigitDialCodes -> digits.take(TWO_DIGITS)
        else -> digits.take(THREE_DIGITS)
    }
}
