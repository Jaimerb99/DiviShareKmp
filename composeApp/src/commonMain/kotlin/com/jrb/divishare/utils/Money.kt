package com.jrb.divishare.utils

import com.jrb.divishare.domain.model.currencySymbol
import com.jrb.divishare.platform.deviceLanguageTag
import kotlin.math.abs
import kotlin.math.roundToLong

fun Double.toCents(): Long = (this * 100).roundToLong()

fun Long.toAmount(): Double = this / 100.0

// Accepts both "12.5" and "12,5" as typed by the user
fun String.toCentsOrNull(): Long? = replace(',', '.').toDoubleOrNull()?.toCents()

fun Long.formatCents(): String {
    val sign = if (this < 0) "-" else ""
    val absolute = abs(this)
    return "$sign${absolute / 100}.${(absolute % 100).toString().padStart(2, '0')}"
}

// Cents that cannot be divided exactly go one by one to the first parts, so every device gets the same shares
fun splitCentsEqually(totalCents: Long, parts: Int, smallest: Long = 1): List<Long> {
    if (parts <= 0) return emptyList()
    val piece = pieceOf(totalCents, smallest)
    val pieces = totalCents / piece
    val base = pieces / parts
    val remainder = (pieces % parts).toInt()
    return List(parts) { index -> (base + if (index < remainder) 1 else 0) * piece }
}

/** The least that can be paid in a currency, in cents: nobody can hand over a third of a yen. */
fun smallestShare(currency: String): Long = if (currency in WholeCurrencies) 100 else 1

/** What an amount is given out in: an amount with cents of a currency without them is shared to the cent all the same. */
fun pieceOf(totalCents: Long, smallest: Long): Long = if (totalCents % smallest == 0L) smallest else 1

// At most [maxDecimals] decimals, without trailing zeros: formatDecimal(1.0850, 4) is "1.085", 100.0 is "100"
fun formatDecimal(value: Double, maxDecimals: Int): String {
    var factor = 1L
    repeat(maxDecimals) { factor *= 10 }
    val scaled = (abs(value) * factor).roundToLong()
    val sign = if (value < 0 && scaled != 0L) "-" else ""
    val whole = scaled / factor
    val fraction = (scaled % factor).toString().padStart(maxDecimals, '0').trimEnd('0')
    return if (fraction.isEmpty()) "$sign$whole" else "$sign$whole.$fraction"
}

// At most two decimals, without trailing zeros: 33.33, 12.5, 100
fun formatPercentage(value: Double): String = formatDecimal(value, PERCENTAGE_DECIMALS)

private const val PERCENTAGE_DECIMALS = 2

// Accepts both "12.5" and "12,5" as typed by the user
fun String.toDecimalOrNull(): Double? = replace(',', '.').toDoubleOrNull()

fun String.toPercentageOrNull(): Double? = toDecimalOrNull()

private const val THOUSANDS = 3
private const val AMOUNT_DECIMALS = 2

/** The largest amount the server accepts. */
const val MAX_AMOUNT_CENTS = 100_000_000_000L

// Countries that speak Spanish and write 12.50, as in English
private val PointCountries = setOf("MX", "US", "PR", "DO", "GT", "HN", "NI", "SV", "PA")

// Currencies without cents: "1500 JPY" and not "1500.00 JPY"
private val WholeCurrencies = setOf("JPY", "KRW", "CLP", "VND", "ISK", "PYG", "UGX", "XAF", "XOF", "XPF")

private fun usesDecimalComma(languageTag: String): Boolean {
    val parts = languageTag.replace('_', '-').split('-')
    return parts.first().lowercase() == "es" && parts.drop(1).none { it.uppercase() in PointCountries }
}

/** A number of a field, with the decimals as they are written where the device is: "16,67" in Spain. */
fun String.asWrittenHere(languageTag: String = deviceLanguageTag()): String =
    if (usesDecimalComma(languageTag)) replace('.', ',') else replace(',', '.')

/** An amount to be read, as people write it where the device is: "1.234,50 €" in Spain, "€1,234.50" in English. */
fun formatMoney(cents: Long, currency: String, languageTag: String = deviceLanguageTag()): String {
    val usesComma = usesDecimalComma(languageTag)
    val absolute = abs(cents)
    val whole = (absolute / 100).toString()
    // In Spanish a number of four digits is not separated
    val grouped = if (usesComma && whole.length <= THOUSANDS + 1) whole
    else whole.reversed().chunked(THOUSANDS).joinToString(if (usesComma) "." else ",").reversed()
    val decimals = (absolute % 100).toString().padStart(2, '0')
    val number = if (currency in WholeCurrencies && absolute % 100 == 0L) grouped else grouped + (if (usesComma) "," else ".") + decimals
    val sign = if (cents < 0) "-" else ""
    val symbol = currencySymbol(currency)
    return if (usesComma || symbol == currency) "$sign$number\u00A0$symbol" else "$sign$symbol$number"
}

// "1.234,56", "1,234.56", "1.234.567" or "1,23,456.00": copied from the bank or from a bill, with the thousands separated
private val WithThousands = Regex("""\d{1,3}(?:(?:\.\d{2,3})*\.\d{3}(?:,\d*|(?<=\.\d{3}\.\d{3}))|(?:,\d{2,3})*,\d{3}(?:\.\d*|(?<=,\d{3},\d{3})))""")

private const val ARABIC_DECIMAL_SEPARATOR = '\u066B'

/** Leaves only what an amount can have while it is typed: digits and one decimal separator with two decimals at most. */
fun String.cleanAmountInput(): String {
    // Some keyboards write the digits of their own language
    val typed = mapNotNull { if (it == ',' || it == '.') it else if (it == ARABIC_DECIMAL_SEPARATOR) '.' else it.digitToIntOrNull()?.digitToChar() }.joinToString("")
    val clean = if (WithThousands.matches(typed)) typed.withoutThousands() else typed
    val separator = clean.indexOfFirst { it == ',' || it == '.' }
    if (separator < 0) return clean
    return clean.substring(0, separator + 1) + clean.substring(separator + 1).filter { it.isDigit() }.take(AMOUNT_DECIMALS)
}

private fun String.withoutThousands(): String {
    val thousands = first { !it.isDigit() }
    return filter { it != thousands }
}

/**
 * The cents that rounding the percentages leaves over (33.33 % of 10.00, three times, is 9.99), given out one by one from the
 * first share. Null when what is missing is not a matter of rounding.
 */
fun giveOutRounding(shares: List<Long>, percentages: List<Double>, totalCents: Long, smallest: Long = 1): List<Long>? {
    val missing = totalCents - shares.sum()
    val piece = pieceOf(missing, smallest)
    if (missing == 0L) return shares
    if (abs(percentages.sum() - 100) > ROUNDING_PER_SHARE * shares.size || abs(missing) / piece > shares.size) return null
    val step = if (missing > 0) piece else -piece
    return shares.mapIndexed { index, cents -> if (index < abs(missing) / piece) cents + step else cents }.takeIf { all -> all.all { it >= 0 } }
}

private const val ROUNDING_PER_SHARE = 0.0101
