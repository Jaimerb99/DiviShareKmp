package com.jrb.divishare.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SettlementDto(
    val id: String,
    val groupId: String,
    val payerId: String,
    val receiverId: String,
    val amount: Double,
    val method: String,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    val isPending: Boolean = false,
    val closedAt: Long? = null
)

@Serializable
data class CreateSettlementRequestDto(
    val id: String,
    val groupId: String,
    val payerId: String,
    val receiverId: String,
    val amount: Double,
    val method: String,
    val createdAt: Long
)