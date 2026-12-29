package com.jrb.divishare.domain.model

const val DEFAULT_EXPENSE_CATEGORY = "general"

data class Expense(
    val id: String,
    val groupId: String,
    val paidById: String,
    val description: String,
    val amountCents: Long,
    val category: String,
    val receiptUrl: String?,
    val createdAt: Long,
    val splits: List<ExpenseSplit>,
    val syncState: SyncState = SyncState.SYNCED,
    // Set when it was paid in full and taken off the list; the balances still count it
    val archivedAt: Long? = null,
    // Who put the money in when they were several: then [paidById] is the one who put the most. Empty when it was one
    val payers: List<Payer> = emptyList(),
    // The products of the ticket, when it was shared out by them
    val items: List<TicketItem> = emptyList(),
    // The day everything it went with was paid in full: then it is not changed any more
    val closedAt: Long? = null
) {
    val isArchived: Boolean get() = archivedAt != null
    val isClosed: Boolean get() = closedAt != null

    /** What each one put in. */
    val paidCents: Map<String, Long>
        get() = if (payers.isEmpty()) mapOf(paidById to amountCents) else payers.associate { it.memberId to it.amountCents }

    /** What each one is owed (positive) or owes (negative) for this expense alone. */
    fun balances(): Map<String, Long> {
        val result = paidCents.toMutableMap()
        splits.forEach { result[it.owedById] = (result[it.owedById] ?: 0L) - it.amountCents }
        return result
    }
}

/** What falls to [memberId] of this expense. */
fun Expense.shareOf(memberId: String?): Long = splits.filter { it.owedById == memberId }.sumOf { it.amountCents }

data class Payer(val memberId: String, val amountCents: Long)

/** A product of the ticket and who it was for: its price is shared equally among them. */
data class TicketItem(val name: String, val amountCents: Long, val memberIds: List<String>)

data class ExpenseSplit(
    val id: String,
    val expenseId: String,
    val owedById: String,
    val amountCents: Long,
    val percentage: Double
)

data class NewSplit(
    val owedById: String,
    val amountCents: Long,
    val percentage: Double
)

data class NewExpense(
    val groupId: String,
    val paidById: String,
    val description: String,
    val amountCents: Long,
    val category: String,
    val splits: List<NewSplit>,
    val receiptUrl: String? = null,
    // A picture taken on the device, as base64 of a JPEG; it reaches the server when there is a connection
    val receiptBase64: String? = null,
    // The server adds it again every so often
    val repeat: RepeatPeriod? = null,
    val payers: List<Payer> = emptyList(),
    val items: List<TicketItem> = emptyList(),
    // The day of the expense; null is now
    val createdAt: Long? = null
)

data class ExpenseChanges(
    val paidById: String,
    val description: String,
    val amountCents: Long,
    val category: String,
    val splits: List<NewSplit>,
    val receiptUrl: String? = null,
    val receiptBase64: String? = null,
    val payers: List<Payer> = emptyList(),
    val items: List<TicketItem> = emptyList(),
    // Null leaves the day as it was
    val createdAt: Long? = null
)