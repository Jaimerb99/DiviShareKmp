package com.jrb.divishare.utils

import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.domain.model.ImportedExpense
import com.jrb.divishare.domain.model.ImportedLedger
import com.jrb.divishare.domain.model.ImportedPayment
import com.jrb.divishare.domain.model.SplitwiseImport
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlin.math.abs
import kotlin.time.ExperimentalTime

// Date, Description, Category, Cost, Currency; and then one column for each person
private const val FIXED_COLUMNS = 5
private const val FEWEST_PEOPLE = 2
private const val DESCRIPTION_MAX_LENGTH = 255
private const val ISO_DATE_LENGTH = 10
private const val SECONDS_A_DAY = 86_400
private const val NOON = 43_200

private val PaymentNames = setOf("payment", "pago", "zahlung", "paiement", "pagamento", "betaling")

private val Categories = mapOf(
    ExpenseCategory.FOOD to listOf("dining out", "liquor", "food and drink"),
    ExpenseCategory.GROCERIES to listOf("groceries"),
    ExpenseCategory.TRANSPORT to listOf("taxi", "gas/fuel", "parking", "bus/train", "car", "bicycle", "transportation"),
    ExpenseCategory.TRAVEL to listOf("hotel", "plane"),
    ExpenseCategory.BILLS to listOf("electricity", "heat/gas", "water", "tv/phone/internet", "trash", "utilities", "insurance", "taxes"),
    ExpenseCategory.HOME to listOf("rent", "mortgage", "household supplies", "furniture", "maintenance", "home", "cleaning", "services", "pets"),
    ExpenseCategory.LEISURE to listOf("games", "movies", "music", "sports", "entertainment"),
    ExpenseCategory.SHOPPING to listOf("clothing", "electronics"),
    ExpenseCategory.HEALTH to listOf("medical expenses"),
    ExpenseCategory.GIFTS to listOf("gifts")
).flatMap { (category, names) -> names.map { it to category } }.toMap()

/**
 * Reads the spreadsheet (CSV) that Splitwise exports of a group. Null when it is not one of those.
 *
 * Each person has what they paid less what they had to pay, and not the two amounts. With one payer that says it all. With
 * several, what they paid and their shares are made up so that what each one is owed is exactly the same.
 */
fun parseSplitwiseCsv(bytes: ByteArray): SplitwiseImport? {
    val text = bytes.decodeToString().removePrefix("\uFEFF")
    val firstLine = text.lineSequence().firstOrNull { it.isNotBlank() } ?: return null
    val separator = listOf(',', ';', '\t').maxBy { mark -> firstLine.count { it == mark } }
    val rows = readCsv(text, separator).filter { row -> row.any { it.isNotBlank() } }
    val header = rows.firstOrNull() ?: return null
    val people = header.drop(FIXED_COLUMNS).dropLastWhile { it.isBlank() }.map(::personName)
    if (people.size < FEWEST_PEOPLE || people.any { it.isEmpty() }) return null

    var skipped = 0
    val expenses = mutableMapOf<String, MutableList<ImportedExpense>>()
    val payments = mutableMapOf<String, MutableList<ImportedPayment>>()
    rows.drop(1).forEachIndexed { index, row ->
        // The last one is the balance of each person, with no amount of its own
        val cost = row.getOrNull(3)?.toNumber() ?: return@forEachIndexed
        val date = row[0].toDate(index)
        val currency = row.getOrNull(4)?.trim()?.uppercase().orEmpty()
        val nets = people.indices.map { row.getOrNull(FIXED_COLUMNS + it)?.toNumber() ?: 0.0 }.toExactCents()
        if (date == null || currency.length != 3 || currency.any { it !in 'A'..'Z' } || nets == null) {
            skipped++
            return@forEachIndexed
        }
        val category = row[2].trim().lowercase()
        val owed = nets.withIndex().filter { it.value > 0 }
        val owing = nets.withIndex().filter { it.value < 0 }
        when {
            // Somebody's own expense: it moves nothing between them, and it does not say whose it was
            owed.isEmpty() -> skipped++
            category in PaymentNames && owed.size == 1 && owing.size == 1 ->
                payments.getOrPut(currency) { mutableListOf() } += ImportedPayment(owed[0].index, owing[0].index, owed[0].value, date)
            else -> {
                val total = maxOf(cost.toCents(), owed.sumOf { it.value })
                if (total > MAX_AMOUNT_CENTS) {
                    skipped++
                    return@forEachIndexed
                }
                // What nobody owes was for those who paid
                val own = owed.map { it.index }.zip(splitCentsEqually(total - owed.sumOf { it.value }, owed.size)).toMap()
                expenses.getOrPut(currency) { mutableListOf() } += ImportedExpense(
                    description = row[1].filter { it != '\u0000' }.trim().take(DESCRIPTION_MAX_LENGTH).ifEmpty { "Splitwise" },
                    category = Categories[category] ?: ExpenseCategory.GENERAL,
                    amountCents = total,
                    createdAt = date,
                    paidCents = owed.associate { it.index to it.value + own.getValue(it.index) },
                    shareCents = own.filterValues { it > 0 } + owing.associate { it.index to -it.value }
                )
            }
        }
    }
    val ledgers = (expenses.keys + payments.keys).map { ImportedLedger(it, expenses[it].orEmpty(), payments[it].orEmpty()) }
        .sortedByDescending { it.expenses.size + it.payments.size }
    return if (ledgers.isEmpty()) null else SplitwiseImport(people, ledgers, skipped)
}

// What is in parentheses is what a member was called before, so nobody can have them in the name
private fun personName(text: String): String = text.filter { it != '(' && it != ')' && it != '\u0000' }.trim().take(PERSON_NAME_MAX_LENGTH)

private fun String.toNumber(): Double? {
    val clean = trim().filter { it.isDigit() || it == '-' || it == '.' || it == ',' }
    // With both, the last one is that of the decimals
    val decimal = clean.lastIndexOfAny(charArrayOf('.', ','))
    val number = clean.filterIndexed { index, char -> index == decimal || (char != '.' && char != ',') }.replace(',', '.')
    return number.toDoubleOrNull()?.takeIf { it.isFinite() }
}

// Everybody's cents add up to zero. Null when what is missing is not a matter of rounding
private fun List<Double>.toExactCents(): List<Long>? {
    val cents = map { it.toCents() }
    val missing = -cents.sum()
    if (abs(missing) > size) return null
    val biggest = indices.maxBy { abs(cents[it]) }
    return cents.mapIndexed { index, own -> if (index == biggest) own + missing else own }
}

/** The day at noon, and each row a little after the one before: the list keeps the order of the file. */
@OptIn(ExperimentalTime::class)
private fun String.toDate(row: Int): Long? {
    val day = runCatching { LocalDate.parse(trim().take(ISO_DATE_LENGTH).replace('/', '-')) }.getOrNull() ?: return null
    val second = minOf(NOON + row, SECONDS_A_DAY - 1)
    return day.atTime(LocalTime.fromSecondOfDay(second)).toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
}

/** The cells of a CSV: one in quotes may have the separator, quotes written twice and even several lines. */
internal fun readCsv(text: String, separator: Char): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    var row = mutableListOf<String>()
    val cell = StringBuilder()
    var isQuoted = false
    var i = 0
    fun endCell() {
        row += cell.toString()
        cell.clear()
    }
    fun endRow() {
        endCell()
        rows += row
        row = mutableListOf()
    }
    while (i < text.length) {
        val char = text[i]
        when {
            isQuoted && char == '"' && text.getOrNull(i + 1) == '"' -> { cell.append('"'); i++ }
            char == '"' && (isQuoted || cell.isBlank()) -> isQuoted = !isQuoted
            isQuoted -> cell.append(char)
            char == separator -> endCell()
            char == '\n' -> endRow()
            char != '\r' -> cell.append(char)
        }
        i++
    }
    if (cell.isNotEmpty() || row.isNotEmpty()) endRow()
    return rows
}
