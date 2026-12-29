package com.jrb.divishare.domain.model

/**
 * Whether an expense has been paid, so deleting it does not change what people owe. Payments are not tied to an
 * expense, so they are given out in order: what one person paid another covers the oldest expenses between them
 * first. The server follows the same steps, so both sides agree.
 */
enum class ExpenseSettlement { UNSETTLED, SETTLED, PARTIAL }

fun settlementOf(expenseId: String, allExpenses: List<Expense>, allSettlements: List<Settlement>): ExpenseSettlement {
    val target = allExpenses.firstOrNull { it.id == expenseId } ?: return ExpenseSettlement.UNSETTLED
    // What was closed is paid, and its payments say nothing about the rest
    if (target.isClosed) return ExpenseSettlement.SETTLED
    val expenses = allExpenses.filter { !it.isClosed }
    val settlements = allSettlements.filter { it.closedAt == null && !it.isPending }
    // Who owes whom because of the expense: with one payer, each one their share to that person
    val owing = suggestTransfers(target.balances())
    if (owing.isEmpty()) return ExpenseSettlement.UNSETTLED

    val paid = mutableMapOf<Pair<String, String>, Long>()
    settlements.forEach { paid[it.payerId to it.receiverId] = (paid[it.payerId to it.receiverId] ?: 0L) + it.amountCents }

    val covered = mutableMapOf<Transfer, Long>()
    expenses.sortedWith(compareBy<Expense> { it.createdAt }.thenBy { it.id }).forEach { expense ->
        suggestTransfers(expense.balances()).forEach { transfer ->
            val key = transfer.fromMemberId to transfer.toMemberId
            val used = minOf(paid[key] ?: 0L, transfer.amountCents)
            paid[key] = (paid[key] ?: 0L) - used
            if (expense.id == expenseId) covered[transfer] = used
        }
    }

    // The app suggests who pays whom so that there are as few payments as possible, so a debt can be settled through
    // somebody else. When everybody in the expense is even after a payment made later, it is paid too
    val balances = computeBalances(emptyList(), expenses, settlements)
    val areEven = target.balances().keys.all { (balances[it] ?: 0L) == 0L }
    if (areEven && settlements.any { it.createdAt >= target.createdAt }) return ExpenseSettlement.SETTLED

    val fullyPaid = owing.count { (covered[it] ?: 0L) >= it.amountCents }
    val unpaid = owing.count { (covered[it] ?: 0L) == 0L }
    return when {
        fullyPaid == owing.size -> ExpenseSettlement.SETTLED
        unpaid == owing.size -> ExpenseSettlement.UNSETTLED
        else -> ExpenseSettlement.PARTIAL
    }
}
