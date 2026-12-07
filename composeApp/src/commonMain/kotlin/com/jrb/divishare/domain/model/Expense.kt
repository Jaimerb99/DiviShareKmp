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
    val syncState: SyncState = SyncState.SYNCED
)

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
    val receiptUrl: String? = null
)

// The payer cannot be changed after creation (the API does not accept it)
data class ExpenseChanges(
    val description: String,
    val amountCents: Long,
    val category: String,
    val splits: List<NewSplit>,
    val receiptUrl: String? = null
)