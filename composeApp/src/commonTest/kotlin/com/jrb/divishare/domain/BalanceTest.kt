package com.jrb.divishare.domain

import com.jrb.divishare.domain.model.ownBalances
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.computeBalances
import com.jrb.divishare.domain.model.memberBalanceDetail
import kotlin.test.Test
import kotlin.test.assertEquals

class BalanceTest {

    private val members = listOf(member("a"), member("b"), member("c"))
    private val dinner = expense("e1", "a", 1L, "a" to 1000L, "b" to 1000L, "c" to 1000L)

    @Test
    fun payerIsOwedWhatOthersOweAndOthersOweTheirShare() {
        val balances = computeBalances(members, listOf(dinner), emptyList())

        assertEquals(2000L, balances["a"])
        assertEquals(-1000L, balances["b"])
        assertEquals(-1000L, balances["c"])
    }

    @Test
    fun balancesAlwaysAddUpToZero() {
        val second = expense("e2", "b", 2L, "a" to 333L, "b" to 333L, "c" to 334L)
        val balances = computeBalances(members, listOf(dinner, second), listOf(payment("c", "a", 400L)))

        assertEquals(0L, balances.values.sum())
    }

    @Test
    fun aPaymentMovesTheBalanceFromThePayerToTheReceiver() {
        val balances = computeBalances(members, listOf(dinner), listOf(payment("b", "a", 1000L)))

        assertEquals(1000L, balances["a"])
        assertEquals(0L, balances["b"])
        assertEquals(-1000L, balances["c"])
    }

    @Test
    fun membersWithoutMovementsStayAtZero() {
        val balances = computeBalances(members, emptyList(), emptyList())

        assertEquals(mapOf("a" to 0L, "b" to 0L, "c" to 0L), balances)
    }

    @Test
    fun detailSeparatesWhatWasPaidWhatWasOwedAndWhatWasSettled() {
        val balances = computeBalances(members, listOf(dinner), listOf(payment("b", "a", 600L)))

        val detail = memberBalanceDetail("b", listOf(dinner), balances.getValue("b"))

        assertEquals(0L, detail.paidCents)
        assertEquals(1000L, detail.shareCents)
        assertEquals(600L, detail.settledCents)
        assertEquals(-400L, detail.balanceCents)
    }

    @Test
    fun theOwnBalanceOfEachGroupLeavesOutTheOnesWithoutExpenses() {
        fun group(id: String) = Group(
            id = id, name = id, currency = "EUR", icon = "general", createdById = "user-a", createdAt = 0L, updatedAt = 0L,
            members = listOf(member("a"), member("b"))
        )
        val expenses = listOf(expense("e1", "a", 1L, "a" to 500L, "b" to 500L))

        val balances = ownBalances("user-b", listOf(group(GROUP_ID), group("empty")), expenses, listOf(payment("b", "a", 200L)))

        assertEquals(mapOf(GROUP_ID to -300L), balances)
    }
}
