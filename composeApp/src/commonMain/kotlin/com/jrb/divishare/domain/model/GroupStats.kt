package com.jrb.divishare.domain.model

import com.jrb.divishare.utils.dayOf
import kotlinx.datetime.number

data class CategoryTotal(val category: ExpenseCategory, val cents: Long, val count: Int)
data class MemberTotal(val memberId: String, val paidCents: Long, val shareCents: Long)

data class GroupStats(val totalCents: Long, val categories: List<CategoryTotal>, val members: List<MemberTotal>)

/** The month an expense was in, where the device is. */
data class Month(val year: Int, val number: Int) {
    val index: Int get() = year * 12 + number - 1

    companion object {
        fun of(expense: Expense): Month = of(expense.createdAt)
        fun of(millis: Long): Month = dayOf(millis).let { Month(it.year, it.month.number) }
        fun at(index: Int): Month = Month(index / 12, index % 12 + 1)
    }
}

/** The months with some expense, the last one first. */
fun monthsOf(expenses: List<Expense>): List<Month> =
    expenses.map(Month::of).distinct().sortedWith(compareByDescending<Month> { it.year }.thenByDescending { it.number })

/** Where the money of the group has gone and who has put it in. The biggest go first. */
fun statsOf(expenses: List<Expense>): GroupStats {
    val categories = expenses.groupBy { it.shownCategory }
        .map { (category, own) -> CategoryTotal(category, own.sumOf { it.amountCents }, own.size) }
        .sortedByDescending { it.cents }
    val paid = expenses.flatMap { it.paidCents.entries }.groupBy { it.key }.mapValues { (_, own) -> own.sumOf { it.value } }
    val shares = expenses.flatMap { it.splits }.groupBy { it.owedById }.mapValues { (_, own) -> own.sumOf { it.amountCents } }
    val members = (paid.keys + shares.keys).map { MemberTotal(it, paid[it] ?: 0L, shares[it] ?: 0L) }
        .sortedWith(compareByDescending<MemberTotal> { it.paidCents }.thenByDescending { it.shareCents })
    return GroupStats(expenses.sumOf { it.amountCents }, categories, members)
}

/** What was put in and what was spent in a month. For the whole group they are the same. */
data class MonthTotal(val month: Month, val paidCents: Long, val shareCents: Long)

/** What of an expense counts for [memberId], or all of it when it is the whole group that is looked at. */
fun Expense.spentBy(memberId: String?): Long = if (memberId == null) amountCents else shareOf(memberId)

/** Where the money of a person, or of everybody, has gone. The biggest go first. */
fun categoriesOf(expenses: List<Expense>, memberId: String?): List<CategoryTotal> = expenses.filter { it.spentBy(memberId) > 0 }
    .groupBy { it.shownCategory }
    .map { (category, own) -> CategoryTotal(category, own.sumOf { it.spentBy(memberId) }, own.size) }
    .sortedByDescending { it.cents }

/** The last [atMost] months, from the oldest to the newest. One without expenses in the middle is there too, empty. */
fun monthTotalsOf(expenses: List<Expense>, memberId: String?, atMost: Int): List<MonthTotal> {
    val months = expenses.groupBy(Month::of)
    val last = months.keys.maxOfOrNull { it.index } ?: return emptyList()
    val first = maxOf(months.keys.minOf { it.index }, last - atMost + 1)
    return (first..last).map { index ->
        val month = Month.at(index)
        val own = months[month].orEmpty()
        val spent = own.sumOf { it.spentBy(memberId) }
        MonthTotal(month, if (memberId == null) spent else own.sumOf { it.paidCents[memberId] ?: 0L }, spent)
    }
}

/** What a person has given to others and has got from them to be even, without what was forgiven. */
data class PaymentTotals(val sentCents: Long, val receivedCents: Long)

fun paymentTotalsOf(payments: List<Settlement>, memberId: String): PaymentTotals {
    val real = payments.filter { !it.isPending && it.method != SettlementMethod.WAIVED }
    return PaymentTotals(real.filter { it.payerId == memberId }.sumOf { it.amountCents }, real.filter { it.receiverId == memberId }.sumOf { it.amountCents })
}

/** What a search leaves of the list. [query] is looked for in the name and in who paid. */
fun List<Expense>.matching(query: String, category: ExpenseCategory?, nameOf: (String) -> String): List<Expense> {
    val text = query.trim().lowercase()
    return filter { expense ->
        (category == null || expense.shownCategory == category) &&
            (text.isEmpty() || expense.description.lowercase().contains(text) || expense.paidCents.keys.any { nameOf(it).lowercase().contains(text) })
    }
}
