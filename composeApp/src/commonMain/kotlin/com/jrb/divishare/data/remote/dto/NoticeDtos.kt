package com.jrb.divishare.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class PushKeyDto(val publicKey: String, /** Whether the server can wake Android up. */ val hasFirebase: Boolean = false)

@Serializable
data class RegisterPushRequestDto(val deviceId: String, val address: String, val publicKey: String, val authSecret: String)

@Serializable
data class PushDeviceRequestDto(val deviceId: String)

@Serializable
data class NoticeCardDto(val title: String, val text: String, val kind: String = "", val lines: List<String> = emptyList(), val paymentId: String? = null)

/** [title] is the name of the group. A server from before gives no [cards], only [body]. */
@Serializable
data class NoticeDto(val title: String, val body: String, val groupId: String, val cards: List<NoticeCardDto> = emptyList())

@Serializable
data class NoticesDto(val lastId: Long, val items: List<NoticeDto> = emptyList())

@Serializable
data class RemindRequestDto(val memberId: String)

@Serializable
data class RecurringExpenseDto(
    val id: String,
    val paidById: String,
    val description: String,
    val amount: Double,
    val period: String,
    val nextAt: Long
)
