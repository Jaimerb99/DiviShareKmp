package com.jrb.divishare.domain

import com.jrb.divishare.domain.model.ExpenseSettlement
import com.jrb.divishare.domain.model.Transfer
import com.jrb.divishare.domain.model.computeBalances
import com.jrb.divishare.domain.model.finishedAmong
import com.jrb.divishare.domain.model.settledAccountsOf
import com.jrb.divishare.domain.model.settlementOf
import com.jrb.divishare.domain.model.transfersLeft
import kotlin.test.Test
import kotlin.test.assertEquals

class SettledAccountsTest {
    private val dinner = expense("dinner", "me", 10, "me" to 1_000L, "ana" to 1_000L, "luis" to 1_000L)
    private val taxi = expense("taxi", "me", 20, "ana" to 500L, "luis" to 500L)

    private fun finished(expenses: List<com.jrb.divishare.domain.model.Expense>, payments: List<com.jrb.divishare.domain.model.Settlement>, used: Set<Long> = emptySet(), now: Long = 1_000) =
        finishedAmong(expenses, payments, used, now)

    @Test
    fun itIsFinishedWhenTheTwoWhoOwedHavePaid() {
        val ana = payment("ana", "me", 1_500, createdAt = 30)
        val luis = payment("luis", "me", 1_500, createdAt = 40)
        assertEquals(emptyList(), finished(listOf(dinner, taxi), listOf(ana)))
        val account = finished(listOf(dinner, taxi), listOf(ana, luis)).single()
        assertEquals(40, account.closedAt)
        assertEquals(4_000, account.spentCents)
        assertEquals(setOf("me", "ana", "luis"), account.memberIds)
    }

    @Test
    fun whatIsWaitingToBeConfirmedDoesNotCount() {
        val waiting = payment("ana", "me", 1_000, createdAt = 30).copy(isPending = true)
        val own = expense("own", "me", 10, "ana" to 1_000L)
        assertEquals(emptyList(), finished(listOf(own), listOf(waiting)))
        val balances = computeBalances(emptyList(), listOf(own), listOf(waiting))
        assertEquals(mapOf("me" to 1_000L, "ana" to -1_000L), balances)
        // But nobody is asked for the same money again
        assertEquals(emptyList(), transfersLeft(balances, listOf(waiting)))
        assertEquals(listOf(Transfer("ana", "me", 600)), transfersLeft(balances, listOf(waiting.copy(amountCents = 400))))
        assertEquals(ExpenseSettlement.UNSETTLED, settlementOf("own", listOf(own), listOf(waiting)))
    }

    @Test
    fun peopleWithNothingInCommonCloseApart() {
        val theirs = expense("theirs", "eva", 10, "leo" to 700L)
        val mine = expense("mine", "me", 10, "ana" to 300L)
        val payments = listOf(payment("leo", "eva", 700, createdAt = 50), payment("ana", "me", 300, createdAt = 50))
        assertEquals(listOf("theirs"), finished(listOf(theirs, mine), payments.take(1)).single().expenses.map { it.id })
        // Paid in the same moment, each one keeps its own date
        assertEquals(setOf(51L, 52L), finished(listOf(theirs, mine), payments, used = setOf(50L)).map { it.closedAt }.toSet())
    }

    @Test
    fun withoutPaymentsThereIsNothingToClose() {
        val one = expense("one", "me", 10, "ana" to 500L)
        val other = expense("other", "ana", 10, "me" to 500L)
        assertEquals(emptyList(), finished(listOf(one, other), emptyList()))
    }

    @Test
    fun whatIsClosedIsPaidAndDoesNotPayForWhatComesLater() {
        val old = expense("old", "me", 10, "ana" to 500L).copy(closedAt = 20)
        val paid = payment("ana", "me", 500, createdAt = 20).copy(closedAt = 20)
        // With an earlier day than the payment
        val forgotten = expense("forgotten", "me", 5, "ana" to 500L)
        assertEquals(ExpenseSettlement.SETTLED, settlementOf("old", listOf(old, forgotten), listOf(paid)))
        assertEquals(ExpenseSettlement.UNSETTLED, settlementOf("forgotten", listOf(old, forgotten), listOf(paid)))
        assertEquals(emptyList(), finished(listOf(old, forgotten), listOf(paid)))
        assertEquals(listOf(20L), settledAccountsOf(listOf(old, forgotten), listOf(paid)).map { it.closedAt })
    }

    @Test
    fun theDayIsNeverInTheFuture() {
        val later = expense("later", "me", 5_000, "ana" to 500L)
        assertEquals(1_000, finished(listOf(later), listOf(payment("ana", "me", 500, createdAt = 20))).single().closedAt)
    }
}
