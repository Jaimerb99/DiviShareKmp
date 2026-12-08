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
        add(expense.paidById, expense.amountCents)
        expense.splits.forEach { add(it.owedById, -it.amountCents) }
    }
    settlements.forEach { settlement ->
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
    val paid = expenses.filter { it.paidById == memberId }.sumOf { it.amountCents }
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
