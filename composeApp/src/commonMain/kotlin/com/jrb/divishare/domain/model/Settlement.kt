package com.jrb.divishare.domain.model

data class Settlement(
    val id: String,
    val groupId: String,
    val payerId: String,
    val receiverId: String,
    val amountCents: Long,
    val method: String,
    val createdAt: Long,
    val syncState: SyncState = SyncState.SYNCED
)

// Methods the server understands: WAIVED means the receiver forgave the debt
object SettlementMethod {
    const val PAID = "PAID"
    const val WAIVED = "WAIVED"
}

data class NewSettlement(
    val groupId: String,
    val payerId: String,
    val receiverId: String,
    val amountCents: Long,
    val method: String
)