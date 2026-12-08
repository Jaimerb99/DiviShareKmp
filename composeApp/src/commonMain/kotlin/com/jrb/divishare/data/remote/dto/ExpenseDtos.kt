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
    val splits: List<ExpenseSplitDto> = emptyList()
)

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
    val splits: List<CreateExpenseSplitRequestDto>
)

@Serializable
data class UploadReceiptRequestDto(
    val expenseId: String,
    val base64Image: String
)

@Serializable
data class UpdateExpenseRequestDto(
    val description: String,
    val amount: Double,
    val category: String,
    val receiptUrl: String?,
    val splits: List<CreateExpenseSplitRequestDto>
)