package com.jrb.divishare.domain.model

/** What a file exported from Splitwise has inside. People are named by their position in [people]. */
data class SplitwiseImport(
    val people: List<String>,
    // One for each currency: here a group only has one
    val ledgers: List<ImportedLedger>,
    // Rows that change nothing, or that could not be read
    val skipped: Int
)

data class ImportedLedger(val currency: String, val expenses: List<ImportedExpense>, val payments: List<ImportedPayment>) {
    val totalCents: Long get() = expenses.sumOf { it.amountCents }
}

data class ImportedExpense(
    val description: String,
    val category: ExpenseCategory,
    val amountCents: Long,
    val createdAt: Long,
    val paidCents: Map<Int, Long>,
    val shareCents: Map<Int, Long>
)

data class ImportedPayment(val from: Int, val to: Int, val amountCents: Long, val createdAt: Long)

/** The same with the members the group already has, ready to be written down. */
data class ImportedEntries(val expenses: List<NewExpense>, val payments: List<Pair<NewSettlement, Long>>)

/** [memberIds] goes in the order of [SplitwiseImport.people]. */
fun ImportedLedger.toEntries(groupId: String, memberIds: List<String>) = ImportedEntries(
    expenses = expenses.map { expense ->
        val payers = expense.paidCents.map { (person, cents) -> Payer(memberIds[person], cents) }
        NewExpense(
            groupId = groupId,
            paidById = payers.maxBy { it.amountCents }.memberId,
            description = expense.description,
            amountCents = expense.amountCents,
            category = expense.category.key,
            splits = expense.shareCents.map { (person, cents) -> NewSplit(memberIds[person], cents, cents * 100.0 / expense.amountCents) },
            payers = payers.takeIf { it.size > 1 }.orEmpty(),
            createdAt = expense.createdAt
        )
    },
    payments = payments.map {
        NewSettlement(groupId, memberIds[it.from], memberIds[it.to], it.amountCents, SettlementMethod.PAID) to it.createdAt
    }
)
