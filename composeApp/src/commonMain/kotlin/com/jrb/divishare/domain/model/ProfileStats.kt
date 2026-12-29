package com.jrb.divishare.domain.model

data class CurrencyAmount(val currency: String, val cents: Long)

data class ProfileStats(
    val groupCount: Int = 0,
    val expensesPaid: Int = 0,
    // People the user shares groups with, counted once however many groups they have in common
    val peopleCount: Int = 0,
    // Currencies are never mixed: each group keeps its own, so the total is shown per currency (largest first)
    val paidByCurrency: List<CurrencyAmount> = emptyList()
)

/** Null when some currency has no rate: a partial total would be misleading. */
fun List<CurrencyAmount>.approximateTotalCents(rates: ExchangeRates?, target: String): Long? {
    if (rates == null) return null
    return sumOf { rates.convertCents(it.cents, it.currency, target) ?: return null }
}

fun computeProfileStats(userId: String, groups: List<Group>, expenses: List<Expense>): ProfileStats {
    val own = groups.mapNotNull { group -> group.memberOf(userId)?.let { group to it } }
    val memberIdByGroup = own.associate { (group, member) -> group.id to member.id }
    val currencyByGroup = own.associate { (group, _) -> group.id to group.currency }

    // Of what several paid, only the part of the person
    val paid = expenses.mapNotNull { expense -> expense.paidCents[memberIdByGroup[expense.groupId]]?.let { expense to it } }
    val paidByCurrency = paid
        .groupBy { (expense, _) -> currencyByGroup.getValue(expense.groupId) }
        .map { (currency, list) -> CurrencyAmount(currency, list.sumOf { (_, cents) -> cents }) }
        .sortedByDescending { it.cents }

    val people = own
        .flatMap { (group, me) -> group.members.filter { it.id != me.id && !it.hasLeft }.map { it.avatarKey } }
        .toSet()

    return ProfileStats(
        groupCount = own.size,
        expensesPaid = paid.size,
        peopleCount = people.size,
        paidByCurrency = paidByCurrency
    )
}
