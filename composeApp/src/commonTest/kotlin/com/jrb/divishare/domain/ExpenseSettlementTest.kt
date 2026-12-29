package com.jrb.divishare.domain

import com.jrb.divishare.domain.model.ExpenseSettlement
import com.jrb.divishare.domain.model.settlementOf
import kotlin.test.Test
import kotlin.test.assertEquals

class ExpenseSettlementTest {

    private val dinner = expense("e1", "a", 1L, "a" to 1000L, "b" to 1000L, "c" to 1000L)

    @Test
    fun withoutPaymentsNobodyHasPaid() {
        assertEquals(ExpenseSettlement.UNSETTLED, settlementOf("e1", listOf(dinner), emptyList()))
    }

    @Test
    fun whenOnlySomeHavePaidItIsPartial() {
        val result = settlementOf("e1", listOf(dinner), listOf(payment("b", "a", 1000L)))

        assertEquals(ExpenseSettlement.PARTIAL, result)
    }

    @Test
    fun aPersonWhoPaidPartOfTheirShareMakesItPartial() {
        val result = settlementOf("e1", listOf(dinner), listOf(payment("b", "a", 500L)))

        assertEquals(ExpenseSettlement.PARTIAL, result)
    }

    @Test
    fun whenEveryoneHasPaidTheirShareItIsSettled() {
        val payments = listOf(payment("b", "a", 1000L), payment("c", "a", 1000L))

        assertEquals(ExpenseSettlement.SETTLED, settlementOf("e1", listOf(dinner), payments))
    }

    @Test
    fun paymentsCoverTheOldestExpenseFirst() {
        val older = expense("old", "a", 1L, "b" to 1000L)
        val newer = expense("new", "a", 2L, "b" to 1000L)
        val payments = listOf(payment("b", "a", 1000L))

        assertEquals(ExpenseSettlement.SETTLED, settlementOf("old", listOf(older, newer), payments))
        assertEquals(ExpenseSettlement.UNSETTLED, settlementOf("new", listOf(older, newer), payments))
    }

    @Test
    fun anExpenseOnlyTheCreatorTookPartInOwesNothing() {
        val own = expense("own", "a", 1L, "a" to 500L)

        assertEquals(ExpenseSettlement.UNSETTLED, settlementOf("own", listOf(own), emptyList()))
    }

    @Test
    fun anUnknownExpenseCountsAsUnsettled() {
        assertEquals(ExpenseSettlement.UNSETTLED, settlementOf("missing", listOf(dinner), emptyList()))
    }

    @Test
    fun aDebtSettledThroughSomebodyElseIsSettled() {
        // b owes a, and a owes c the same: the app suggests that b pays c
        val dinnerOfA = expense("e", "a", 1L, "b" to 1000L)
        val taxiOfC = expense("t", "c", 2L, "a" to 1000L)
        val payments = listOf(payment("b", "c", 1000L, createdAt = 3L))

        assertEquals(ExpenseSettlement.SETTLED, settlementOf("e", listOf(dinnerOfA, taxiOfC), payments))
        assertEquals(ExpenseSettlement.SETTLED, settlementOf("t", listOf(dinnerOfA, taxiOfC), payments))
    }

    @Test
    fun expensesThatCancelEachOtherOutWithoutPaymentsAreNotSettled() {
        val one = expense("one", "a", 1L, "b" to 1000L)
        val other = expense("other", "b", 2L, "a" to 1000L)

        assertEquals(ExpenseSettlement.UNSETTLED, settlementOf("one", listOf(one, other), emptyList()))
    }
}
