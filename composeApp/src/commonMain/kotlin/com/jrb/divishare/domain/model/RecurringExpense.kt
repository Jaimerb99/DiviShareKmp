package com.jrb.divishare.domain.model

enum class RepeatPeriod { WEEKLY, MONTHLY, YEARLY }

/** An expense that the server adds again every so often. */
data class RecurringExpense(
    val id: String,
    val paidById: String,
    val description: String,
    val amountCents: Long,
    val period: RepeatPeriod,
    val nextAt: Long
)
