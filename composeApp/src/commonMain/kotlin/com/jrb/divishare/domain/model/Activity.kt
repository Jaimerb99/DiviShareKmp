package com.jrb.divishare.domain.model

data class ActivityEntry(
    val id: String,
    val actorUserId: String,
    val actorName: String?,
    val entityType: String,
    val entityId: String,
    val action: String,
    // The name the server wrote with the entry: the expense, the member or the person it is about
    val detail: String? = null,
    val createdAt: Long,
    val changes: List<ActivityChange> = emptyList(),
    // Of the lines about a payment, also when it was undone later
    val payment: ActivityPayment? = null
)

data class ActivityPayment(val payerId: String, val receiverId: String, val amountCents: Long, val method: String)

/** What an edit changed. [field] is one of [ActivityField]; amounts go in units and dates in milliseconds. */
data class ActivityChange(val field: String, val before: String?, val after: String?)

object ActivityField {
    const val DESCRIPTION = "description"
    const val AMOUNT = "amount"
    const val PAYER = "payer"
    const val DATE = "date"
    const val CATEGORY = "category"
    const val SHARES = "shares"
}

data class ActivityPage(
    val entries: List<ActivityEntry>,
    val hasMore: Boolean
)

// Values the server writes in the audit trail
object ActivityEntity {
    const val GROUP = "GROUP"
    const val MEMBER = "MEMBER"
    const val EXPENSE = "EXPENSE"
    const val SETTLEMENT = "SETTLEMENT"
    const val RECEIPT = "RECEIPT"
}

object ActivityAction {
    const val CREATE = "CREATE"
    const val UPDATE = "UPDATE"
    const val DELETE = "DELETE"
    const val JOIN = "JOIN"
    const val LEAVE = "LEAVE"
    const val RESTORE = "RESTORE"
    const val CONFIRM = "CONFIRM"
}
