package com.jrb.divishare.domain

import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.ExpenseSplit
import com.jrb.divishare.domain.model.GroupMember
import com.jrb.divishare.domain.model.Settlement

internal const val GROUP_ID = "group"

internal fun member(id: String) = GroupMember(id = id, groupId = GROUP_ID, userId = "user-$id", name = id)

internal fun expense(id: String, paidBy: String, createdAt: Long, vararg owed: Pair<String, Long>) = Expense(
    id = id,
    groupId = GROUP_ID,
    paidById = paidBy,
    description = "expense $id",
    amountCents = owed.sumOf { it.second },
    category = "general",
    receiptUrl = null,
    createdAt = createdAt,
    splits = owed.map { (memberId, cents) ->
        ExpenseSplit(id = "$id-$memberId", expenseId = id, owedById = memberId, amountCents = cents, percentage = 0.0)
    }
)

internal fun payment(payer: String, receiver: String, cents: Long, id: String = "$payer-$receiver-$cents", createdAt: Long = 0L) = Settlement(
    id = id,
    groupId = GROUP_ID,
    payerId = payer,
    receiverId = receiver,
    amountCents = cents,
    method = "PAID",
    createdAt = createdAt
)
