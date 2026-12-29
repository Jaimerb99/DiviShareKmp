package com.jrb.divishare.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class MemberBalanceDto(
    val memberId: String,
    val amount: Double
)

@Serializable
data class TransferDto(
    val fromMemberId: String,
    val toMemberId: String,
    val amount: Double
)

@Serializable
data class BalanceDto(
    val groupId: String,
    val currency: String,
    val computedAt: Long,
    val balances: List<MemberBalanceDto>,
    val transfers: List<TransferDto>
)

@Serializable
data class ActivityLogDto(
    val id: String,
    val groupId: String,
    val userId: String,
    val actorName: String? = null,
    val entityType: String,
    val entityId: String,
    val action: String,
    val changesSummary: String? = null,
    val createdAt: Long,
    val changes: List<ChangeDto> = emptyList(),
    val payment: ActivityPaymentDto? = null
)

@Serializable
data class ActivityPaymentDto(val payerId: String, val receiverId: String, val amount: Double, val method: String)

@Serializable
data class ChangeDto(val field: String, val before: String? = null, val after: String? = null)
