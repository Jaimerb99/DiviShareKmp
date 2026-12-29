package com.jrb.divishare.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ExpenseDto(
    val id: String,
    val groupId: String,
    val paidById: String,
    val description: String,
    val amount: Double,
    val category: String,
    val receiptUrl: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val archivedAt: Long? = null,
    val closedAt: Long? = null,
    val payers: List<PayerShareDto> = emptyList(),
    val items: List<ExpenseItemDto> = emptyList(),
    val splits: List<ExpenseSplitDto> = emptyList()
)

@Serializable
data class PayerShareDto(val memberId: String, val amount: Double)

@Serializable
data class ExpenseItemDto(val name: String, val amount: Double, val memberIds: List<String>)

@Serializable
data class ExpenseSplitDto(
    val id: String,
    val expenseId: String,
    val owedById: String,
    val amount: Double,
    val percentage: Double,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
data class CreateExpenseSplitRequestDto(
    val id: String,
    val owedById: String,
    val amount: Double,
    val percentage: Double
)

@Serializable
data class CreateExpenseRequestDto(
    val id: String,
    val groupId: String,
    val paidById: String,
    val description: String,
    val amount: Double,
    val category: String,
    val receiptUrl: String?,
    val createdAt: Long,
    // WEEKLY, MONTHLY or YEARLY when the server has to add it again
    val repeat: String? = null,
    // Where the days of the repetition are counted: just after midnight it is still the day before in UTC
    val timeZone: String? = null,
    val payers: List<PayerShareDto> = emptyList(),
    val items: List<ExpenseItemDto> = emptyList(),
    val splits: List<CreateExpenseSplitRequestDto>
)

@Serializable
data class UploadReceiptRequestDto(
    val expenseId: String,
    val base64Image: String
)

@Serializable
data class UpdateExpenseRequestDto(
    // Null in the changes queued before 1.1.0: the payer stays
    val paidById: String? = null,
    val description: String,
    val amount: Double,
    val category: String,
    val receiptUrl: String?,
    // Null in the changes queued before 1.1.0: the server leaves them as they were
    val createdAt: Long? = null,
    val payers: List<PayerShareDto>? = null,
    val items: List<ExpenseItemDto>? = null,
    val splits: List<CreateExpenseSplitRequestDto>
)