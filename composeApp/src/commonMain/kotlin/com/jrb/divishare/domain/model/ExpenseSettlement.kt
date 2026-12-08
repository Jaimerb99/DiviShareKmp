package com.jrb.divishare.domain.model

/**
 * Whether an expense has been paid, so deleting it does not change what people owe. Payments are not tied to an
 * expense, so they are given out in order: what one person paid another covers the oldest expenses between them
 * first. The server follows the same steps, so both sides agree.
 */
enum class ExpenseSettlement { UNSETTLED, SETTLED, PARTIAL }

fun settlementOf(expenseId: String, expenses: List<Expense>, settlements: List<Settlement>): ExpenseSettlement {
    val target = expenses.firstOrNull { it.id == expenseId } ?: return ExpenseSettlement.UNSETTLED
    val paid = mutableMapOf<Pair<String, String>, Long>()
    settlements.forEach { paid[it.payerId to it.receiverId] = (paid[it.payerId to it.receiverId] ?: 0L) + it.amountCents }

    val covered = mutableMapOf<String, Long>()
    expenses.filter { it.paidById == target.paidById }
        .sortedWith(compareBy<Expense> { it.createdAt }.thenBy { it.id })
        .forEach { expense ->
            expense.splits.forEach { split ->
                if (split.owedById == expense.paidById) return@forEach
                val key = split.owedById to expense.paidById
                val used = minOf(paid[key] ?: 0L, split.amountCents)
                paid[key] = (paid[key] ?: 0L) - used
                if (expense.id == expenseId) covered[split.owedById] = used
            }
        }

    val owing = target.splits.filter { it.owedById != target.paidById && it.amountCents > 0 }
    if (owing.isEmpty()) return ExpenseSettlement.UNSETTLED
    val fullyPaid = owing.count { (covered[it.owedById] ?: 0L) >= it.amountCents }
    val unpaid = owing.count { (covered[it.owedById] ?: 0L) == 0L }
    return when {
        fullyPaid == owing.size -> ExpenseSettlement.SETTLED
        unpaid == owing.size -> ExpenseSettlement.UNSETTLED
        else -> ExpenseSettlement.PARTIAL
    }
}
