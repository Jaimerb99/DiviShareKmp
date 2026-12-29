package com.jrb.divishare.domain.model

import com.jrb.divishare.utils.pieceOf
import com.jrb.divishare.utils.splitCentsEqually

/**
 * What falls to each one by the products they took. When [totalCents] is not what the products add up to (a tip, delivery, a
 * discount...), the difference is shared in the same proportion. It always adds up to the total, to the cent.
 */
fun sharesByItems(items: List<TicketItem>, totalCents: Long, smallest: Long = 1): Map<String, Long> {
    val taken = linkedMapOf<String, Long>()
    items.forEachIndexed { index, item ->
        if (item.memberIds.isEmpty()) return@forEachIndexed
        // The cents left over do not always go to the same person
        val first = index % item.memberIds.size
        val people = item.memberIds.drop(first) + item.memberIds.take(first)
        people.zip(splitCentsEqually(item.amountCents, people.size, smallest)).forEach { (memberId, cents) -> taken[memberId] = (taken[memberId] ?: 0L) + cents }
    }
    val sum = taken.values.sum()
    if (sum == 0L || sum == totalCents) return taken

    return inProportion(taken.mapValues { it.value.toDouble() }, totalCents, smallest)
}

/** What falls to each one by their part of the usual split. Whoever has no part is left out. */
fun sharesByWeight(weights: Map<String, Double>, totalCents: Long, smallest: Long = 1): Map<String, Long> =
    inProportion(weights.filterValues { it > 0 }, totalCents, smallest)

// The cents that do not divide go to those who are closest to the next one: it always adds up to the total
private fun inProportion(parts: Map<String, Double>, totalCents: Long, smallest: Long): Map<String, Long> {
    val sum = parts.values.sum()
    if (sum <= 0.0) return emptyMap()
    val piece = pieceOf(totalCents, smallest)
    val pieces = totalCents / piece
    val exact = parts.mapValues { (_, part) -> part * pieces / sum }
    val whole = exact.mapValues { (_, share) -> share.toLong() }.toMutableMap()
    val left = (pieces - whole.values.sum()).toInt()
    exact.entries.sortedByDescending { it.value - it.value.toLong() }.take(left).forEach { whole[it.key] = whole.getValue(it.key) + 1 }
    return whole.mapValues { it.value * piece }
}

/**
 * What each payer put in, with what has been typed so far: those with nothing typed share equally what is missing.
 * Null in whoever has something typed that is not an amount.
 */
fun payerAmounts(chosen: List<String>, typed: Map<String, Long?>, totalCents: Long, smallest: Long = 1): Map<String, Long?> {
    val open = chosen.filter { it !in typed }
    val left = (totalCents - chosen.sumOf { typed[it] ?: 0L }).coerceAtLeast(0L)
    val rest = open.zip(splitCentsEqually(left, open.size, smallest)).toMap()
    return chosen.associateWith { if (it in typed) typed[it] else rest[it] }
}
