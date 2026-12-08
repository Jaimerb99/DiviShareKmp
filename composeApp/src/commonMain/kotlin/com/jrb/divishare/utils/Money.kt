package com.jrb.divishare.utils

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
fun splitCentsEqually(totalCents: Long, parts: Int): List<Long> {
    if (parts <= 0) return emptyList()
    val base = totalCents / parts
    val remainder = (totalCents % parts).toInt()
    return List(parts) { index -> base + if (index < remainder) 1 else 0 }
}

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
