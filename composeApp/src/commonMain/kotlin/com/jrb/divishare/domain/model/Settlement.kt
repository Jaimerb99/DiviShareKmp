package com.jrb.divishare.domain.model

data class Settlement(
    val id: String,
    val groupId: String,
    val payerId: String,
    val receiverId: String,
    val amountCents: Long,
    val method: String,
    val createdAt: Long,
    val syncState: SyncState = SyncState.SYNCED,
    // Whoever is paid has still to confirm it: until then it does not count
    val isPending: Boolean = false,
    // The day everything it went with was paid in full
    val closedAt: Long? = null
)

// Methods the server understands: WAIVED means the receiver forgave the debt
object SettlementMethod {
    const val PAID = "PAID"
    const val WAIVED = "WAIVED"
}

/** What comes of registering or confirming a payment. */
enum class PaymentOutcome { NOTED, TO_CONFIRM, ACCOUNT_CLOSED }

data class NewSettlement(
    val groupId: String,
    val payerId: String,
    val receiverId: String,
    val amountCents: Long,
    val method: String
)