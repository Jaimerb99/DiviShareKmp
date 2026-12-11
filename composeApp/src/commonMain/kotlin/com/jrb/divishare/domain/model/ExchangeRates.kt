package com.jrb.divishare.domain.model

import kotlin.math.roundToLong

const val DEFAULT_CURRENCY = "EUR"
const val USD = "USD"
private const val CENTS_PER_UNIT = 100.0

// Used until the server's list arrives (or when it never does)
val FallbackCurrencies = listOf(
    "EUR", "USD", "GBP", "CHF", "JPY", "CNY", "CAD", "AUD", "MXN", "BRL", "ARS", "COP", "CLP", "SEK", "NOK", "DKK"
)

// Only currencies whose symbol is unambiguous: "$" is also the Canadian, Australian, Mexican... dollar, so those show their code
private val CurrencySymbols = mapOf(
    "EUR" to "€", "USD" to "$", "GBP" to "£", "JPY" to "¥", "INR" to "₹", "KRW" to "₩", "RUB" to "₽",
    "TRY" to "₺", "ILS" to "₪", "PLN" to "zł", "UAH" to "₴", "THB" to "฿", "VND" to "₫", "NGN" to "₦", "PHP" to "₱"
)

fun currencySymbol(currency: String): String = CurrencySymbols[currency] ?: currency

// Units of account and currencies that were replaced: the server still publishes them, but nobody keeps expenses in them
val CurrenciesNotForExpenses = setOf("XDR", "CLF", "HRK", "SLL", "ZWL")

// What the currency picker draws inside the circle: the symbols above plus the short ones people recognise for the
// ambiguous currencies ("$" stands for every peso here; the name next to it tells them apart)
private val CurrencyBadges = mapOf(
    "AUD" to "A$", "CAD" to "C$", "BRL" to "R$", "NZD" to "NZ$", "HKD" to "HK$", "SGD" to "S$", "CHF" to "Fr",
    "ARS" to "$", "CLP" to "$", "COP" to "$", "MXN" to "$", "UYU" to "$", "CUP" to "$"
)

fun currencyBadge(currency: String): String = CurrencySymbols[currency] ?: CurrencyBadges[currency] ?: currency

/** [perUsd] holds how many units of each currency are worth one US dollar, as the server publishes them. */
data class ExchangeRates(
    val perUsd: Map<String, Double>,
    val updatedAt: Long
) {
    val currencies: List<String> get() = perUsd.keys.sorted()

    /** Null when either currency has no usable rate. */
    fun convert(amount: Double, from: String, to: String): Double? {
        val fromRate = perUsd[from]?.takeIf { it > 0 } ?: return null
        val toRate = perUsd[to] ?: return null
        return amount / fromRate * toRate
    }

    fun convertCents(cents: Long, from: String, to: String): Long? =
        convert(cents / CENTS_PER_UNIT, from, to)?.let { (it * CENTS_PER_UNIT).roundToLong() }
}
