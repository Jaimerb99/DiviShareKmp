package com.jrb.divishare.domain.model

data class ActivityEntry(
    val id: String,
    val actorUserId: String,
    val actorName: String?,
    val entityType: String,
    val action: String,
    val createdAt: Long
)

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
}

object ActivityAction {
    const val CREATE = "CREATE"
    const val UPDATE = "UPDATE"
    const val DELETE = "DELETE"
    const val JOIN = "JOIN"
    const val LEAVE = "LEAVE"
}
