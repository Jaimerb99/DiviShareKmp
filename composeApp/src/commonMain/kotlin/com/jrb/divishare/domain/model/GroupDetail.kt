package com.jrb.divishare.domain.model

data class GroupDetail(
    val group: Group,
    val expenses: List<Expense>,
    val settlements: List<Settlement>,
    // Member id -> balance in cents. Positive: the member is owed money. Negative: the member owes money.
    val balances: Map<String, Long>
) {
    val totalSpentCents: Long get() = expenses.sumOf { it.amountCents }
}

fun computeBalances(
    members: List<GroupMember>,
    expenses: List<Expense>,
    settlements: List<Settlement>
): Map<String, Long> {
    val balances = members.associate { it.id to 0L }.toMutableMap()

    fun add(memberId: String, delta: Long) {
        balances[memberId] = (balances[memberId] ?: 0L) + delta
    }

    expenses.forEach { expense ->
        expense.balances().forEach { (memberId, cents) -> add(memberId, cents) }
    }
    settlements.filter { !it.isPending }.forEach { settlement ->
        add(settlement.payerId, settlement.amountCents)
        add(settlement.receiverId, -settlement.amountCents)
    }
    return balances
}

/** Where a member's balance comes from: what they put in, what they owe, and what payments between members changed. */
data class MemberBalanceDetail(
    val paidCents: Long,
    val shareCents: Long,
    val settledCents: Long,
    val balanceCents: Long
)

fun memberBalanceDetail(memberId: String, expenses: List<Expense>, balanceCents: Long): MemberBalanceDetail {
    val paid = expenses.sumOf { it.paidCents[memberId] ?: 0L }
    val share = expenses.sumOf { expense -> expense.splits.filter { it.owedById == memberId }.sumOf { it.amountCents } }
    return MemberBalanceDetail(paidCents = paid, shareCents = share, settledCents = balanceCents - (paid - share), balanceCents = balanceCents)
}

// Balance as the server computes it, to contrast it with the one computed on the device
data class GroupBalance(
    val balances: Map<String, Long>,
    val transfers: List<Transfer>
)

data class Transfer(
    val fromMemberId: String,
    val toMemberId: String,
    val amountCents: Long
)

// Same steps as the server (BalanceCalculator): creditors and debtors sorted by amount (largest first,
// then by id) and paired in order, each transfer moving the smaller of the two remaining amounts.
fun suggestTransfers(balances: Map<String, Long>): List<Transfer> {
    val order = compareByDescending<Pair<String, Long>> { it.second }.thenBy { it.first.lowercase() }
    val creditors = balances.filterValues { it > 0 }.toList().sortedWith(order).toMutableList()
    val debtors = balances.filterValues { it < 0 }.map { it.key to -it.value }.sortedWith(order).toMutableList()

    val transfers = mutableListOf<Transfer>()
    var c = 0
    var d = 0
    while (c < creditors.size && d < debtors.size) {
        val cents = minOf(creditors[c].second, debtors[d].second)
        transfers += Transfer(fromMemberId = debtors[d].first, toMemberId = creditors[c].first, amountCents = cents)
        creditors[c] = creditors[c].first to creditors[c].second - cents
        debtors[d] = debtors[d].first to debtors[d].second - cents
        if (creditors[c].second == 0L) c++
        if (debtors[d].second == 0L) d++
    }
    return transfers
}

/** When something last happened in each group: an expense that is written down or a payment. Without any, when it was made. */
fun lastMovements(groups: List<Group>, expenses: List<Expense>, settlements: List<Settlement>): Map<String, Long> {
    val spent = expenses.groupBy { it.groupId }.mapValues { (_, own) -> own.maxOf { it.createdAt } }
    val paid = settlements.groupBy { it.groupId }.mapValues { (_, own) -> own.maxOf { it.createdAt } }
    return groups.associate { it.id to maxOf(it.createdAt, spent[it.id] ?: 0L, paid[it.id] ?: 0L) }
}

/** What a person has between all their groups in one currency: what they are owed and what they owe go apart. */
data class CurrencyTotal(val currency: String, val owedCents: Long, val owesCents: Long)

/** The currency with more groups goes first. Without the ones where everything is even. */
fun totalsOf(groups: List<Group>, balances: Map<String, Long>): List<CurrencyTotal> = groups.groupBy { it.currency }
    .entries.sortedByDescending { it.value.size }
    .map { (currency, own) ->
        val cents = own.map { balances[it.id] ?: 0L }
        CurrencyTotal(currency, cents.filter { it > 0 }.sum(), -cents.filter { it < 0 }.sum())
    }
    .filter { it.owedCents != 0L || it.owesCents != 0L }

/**
 * What [userId] is owed (positive) or owes (negative) in each group, in cents. A group without expenses is left out: there
 * is nothing to say about it yet.
 */
fun ownBalances(userId: String, groups: List<Group>, expenses: List<Expense>, settlements: List<Settlement>): Map<String, Long> {
    val expensesByGroup = expenses.groupBy { it.groupId }
    val settlementsByGroup = settlements.groupBy { it.groupId }
    return groups.mapNotNull { group ->
        val me = group.memberOf(userId) ?: return@mapNotNull null
        val spent = expensesByGroup[group.id] ?: return@mapNotNull null
        group.id to (computeBalances(group.members, spent, settlementsByGroup[group.id].orEmpty())[me.id] ?: 0L)
    }.toMap()
}
