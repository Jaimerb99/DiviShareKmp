package com.jrb.divishare.domain.model

/**
 * What has been paid in full is closed: its expenses and its payments keep the day it was finished and leave the list of
 * what is still open. All those closed at once share the same date. The server follows the same steps, so both sides agree.
 */
data class SettledAccount(val closedAt: Long, val expenses: List<Expense>, val payments: List<Settlement>) {
    val spentCents: Long get() = expenses.sumOf { it.amountCents }

    /** Everybody who had something to do with it. */
    val memberIds: Set<String> get() = expenses.flatMap { it.balances().keys }.toSet() + payments.flatMap { listOf(it.payerId, it.receiverId) }
}

/** The ones already closed, the last one first. Without what was taken off the list. */
fun settledAccountsOf(expenses: List<Expense>, settlements: List<Settlement>): List<SettledAccount> {
    val spent = expenses.filter { !it.isArchived }.groupBy { it.closedAt }
    val paid = settlements.groupBy { it.closedAt }
    return (spent.keys + paid.keys).filterNotNull().sortedDescending().map { SettledAccount(it, spent[it].orEmpty(), paid[it].orEmpty()) }
}

/**
 * What is still open and is already finished, in groups that have nobody in common: each one is even and somebody has
 * paid in it. [used] are the dates of the ones closed before: two of the same moment would be taken for one.
 */
fun finishedAmong(expenses: List<Expense>, settlements: List<Settlement>, used: Set<Long>, now: Long): List<SettledAccount> {
    val spent = expenses.filter { it.closedAt == null }
    val paid = settlements.filter { it.closedAt == null && !it.isPending }
    if (paid.isEmpty()) return emptyList()

    val parent = mutableMapOf<String, String>()
    fun rootOf(id: String): String {
        var root = id
        while (true) root = parent.getOrPut(root) { root }.takeIf { it != root } ?: return root
    }
    (spent.map { it.balances().keys } + paid.map { setOf(it.payerId, it.receiverId) })
        .forEach { people -> people.zipWithNext { a, b -> parent[rootOf(a)] = rootOf(b) } }

    val expensesByRoot = spent.groupBy { rootOf(it.paidById) }
    val dates = used.toMutableSet()
    return paid.groupBy { rootOf(it.payerId) }.mapNotNull { (root, payments) ->
        val own = expensesByRoot[root].orEmpty()
        if (computeBalances(emptyList(), own, payments).values.any { it != 0L }) return@mapNotNull null
        var day = minOf((own.map { it.createdAt } + payments.map { it.createdAt }).max(), now)
        while (!dates.add(day)) day++
        SettledAccount(day, own, payments)
    }
}

/** Who has to pay whom once the payments that are waiting to be confirmed are: nobody is asked twice for the same money. */
fun transfersLeft(balances: Map<String, Long>, settlements: List<Settlement>): List<Transfer> {
    val left = balances.toMutableMap()
    settlements.filter { it.isPending }.forEach {
        left[it.payerId] = (left[it.payerId] ?: 0L) + it.amountCents
        left[it.receiverId] = (left[it.receiverId] ?: 0L) - it.amountCents
    }
    return suggestTransfers(left)
}
