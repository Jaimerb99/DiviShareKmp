package com.jrb.divishare.utils

import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.Settlement
import com.jrb.divishare.domain.model.shownCategory

/** The headings, already in the language of the person. [categoryOf] gives the name of a category. */
class CsvLabels(
    val date: String, val expense: String, val category: String, val paidBy: String, val amount: String,
    val payment: String, val former: String, val categoryOf: (ExpenseCategory) -> String
)

// So that a spreadsheet reads the accents well
private const val BYTE_ORDER_MARK = "\uFEFF"

/**
 * The expenses and payments of a group, to open in a spreadsheet: a row for each one and a column for each person with
 * what falls to them. A payment is a row in which who pays gives and who receives gets.
 */
fun groupCsv(group: Group, expenses: List<Expense>, settlements: List<Settlement>, labels: CsvLabels, decimalComma: Boolean): ByteArray {
    // Spreadsheets split by ; where the comma is for the decimals
    val separator = if (decimalComma) ";" else ","
    fun money(cents: Long) = cents.formatCents().let { if (decimalComma) it.replace('.', ',') else it }
    val names = group.members.associate { it.id to it.displayName }
    fun name(id: String) = names[id] ?: labels.former
    fun payers(expense: Expense) =
        if (expense.payers.isEmpty()) name(expense.paidById) else expense.payers.joinToString(" + ") { "${name(it.memberId)} ${money(it.amountCents)}" }
    val header = listOf(labels.date, labels.expense, labels.category, labels.paidBy, "${labels.amount} (${group.currency})") + group.members.map { it.displayName }
    val rows = expenses.map { expense ->
        val shares = expense.splits.associate { it.owedById to it.amountCents }
        expense.createdAt to listOf(
            isoDate(expense.createdAt), expense.description, labels.categoryOf(expense.shownCategory), payers(expense), money(expense.amountCents)
        ) + group.members.map { member -> shares[member.id]?.let(::money).orEmpty() }
    } + settlements.map { payment ->
        payment.createdAt to listOf(
            isoDate(payment.createdAt), "${name(payment.payerId)} → ${name(payment.receiverId)}", labels.payment, name(payment.payerId), money(payment.amountCents)
        ) + group.members.map { "" }
    }
    val text = (listOf(header) + rows.sortedBy { it.first }.map { it.second }).joinToString("\r\n") { row -> row.joinToString(separator) { cell(it, separator) } }
    return (BYTE_ORDER_MARK + text + "\r\n").encodeToByteArray()
}

private fun cell(text: String, separator: String): String {
    // What starts like a formula would be run by the spreadsheet: with a quote in front it is only text
    val safe = if (text.firstOrNull() in setOf('=', '+', '-', '@', '\t', '\r')) "'$text" else text
    return if (separator in safe || '"' in safe || '\n' in safe || '\r' in safe) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
}
