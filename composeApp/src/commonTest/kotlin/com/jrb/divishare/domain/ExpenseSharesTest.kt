package com.jrb.divishare.domain

import com.jrb.divishare.domain.model.ExpenseSettlement
import com.jrb.divishare.domain.model.Payer
import com.jrb.divishare.domain.model.TicketItem
import com.jrb.divishare.domain.model.computeBalances
import com.jrb.divishare.domain.model.memberBalanceDetail
import com.jrb.divishare.domain.model.payerAmounts
import com.jrb.divishare.domain.model.settlementOf
import com.jrb.divishare.domain.model.sharesByItems
import com.jrb.divishare.domain.model.sharesByWeight
import com.jrb.divishare.domain.model.statsOf
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExpenseSharesTest {
    private val dinner = expense("1", "a", 10L, "a" to 5_000L, "b" to 5_000L).copy(payers = listOf(Payer("a", 7_000L), Payer("b", 3_000L)))

    @Test
    fun `each one pays the products they took`() {
        val items = listOf(TicketItem("Wine", 2_000, listOf("a", "b")), TicketItem("Fish", 1_500, listOf("b")), TicketItem("Soup", 500, listOf("c")))
        assertEquals(mapOf("a" to 1_000L, "b" to 2_500L, "c" to 500L), sharesByItems(items, 4_000))
    }

    @Test
    fun `a tip or a discount is shared in proportion`() {
        val items = listOf(TicketItem("Steak", 3_000, listOf("a")), TicketItem("Salad", 1_000, listOf("b")))
        assertEquals(mapOf("a" to 3_300L, "b" to 1_100L), sharesByItems(items, 4_400))
        assertEquals(mapOf("a" to 1_500L, "b" to 500L), sharesByItems(items, 2_000))
    }

    @Test
    fun `whatever the ticket is the shares add up to the total`() {
        val random = Random(7)
        repeat(2_000) {
            val people = List(random.nextInt(1, 8)) { "p$it" }
            val items = List(random.nextInt(1, 12)) { TicketItem("x", random.nextLong(1, 5_000), people.shuffled(random).take(random.nextInt(1, people.size + 1))) }
            val total = if (random.nextBoolean()) items.sumOf { it.amountCents } else random.nextLong(1, 60_000)
            val shares = sharesByItems(items, total)
            assertEquals(total, shares.values.sum())
            assertTrue(shares.values.all { it >= 0 })
            val inYens = sharesByItems(items.map { it.copy(amountCents = it.amountCents * 100) }, total * 100, 100)
            assertEquals(total * 100, inYens.values.sum())
            assertTrue(inYens.values.all { it >= 0 && it % 100 == 0L })
        }
    }

    @Test
    fun `the usual split gives each one their part`() {
        assertEquals(mapOf("a" to 6_000L, "b" to 4_000L), sharesByWeight(mapOf("a" to 60.0, "b" to 40.0), 10_000))
        assertEquals(mapOf("family" to 5_000L, "b" to 2_500L, "c" to 2_500L), sharesByWeight(mapOf("family" to 2.0, "b" to 1.0, "c" to 1.0, "child" to 0.0), 10_000))
        assertEquals(emptyMap(), sharesByWeight(mapOf("a" to 0.0), 10_000))
        val random = Random(3)
        repeat(2_000) {
            val weights = List(random.nextInt(1, 9)) { "p$it" to random.nextInt(1, 100_000) / 100.0 }.toMap()
            val total = random.nextLong(1, 100_000_000_000)
            val shares = sharesByWeight(weights, total)
            assertEquals(total, shares.values.sum())
            assertTrue(shares.values.all { it >= 0 })
        }
    }

    @Test
    fun `whoever has typed nothing puts in what is missing`() {
        assertEquals(mapOf<String, Long?>("a" to 5_000L, "b" to 5_000L), payerAmounts(listOf("a", "b"), emptyMap(), 10_000))
        assertEquals(mapOf<String, Long?>("a" to 7_000L, "b" to 3_000L), payerAmounts(listOf("a", "b"), mapOf("a" to 7_000L), 10_000))
        assertEquals(mapOf<String, Long?>("a" to 12_000L, "b" to 0L), payerAmounts(listOf("a", "b"), mapOf("a" to 12_000L), 10_000))
    }

    @Test
    fun `several payers count in the balances and in the summary`() {
        assertEquals(mapOf("a" to 2_000L, "b" to -2_000L), computeBalances(emptyList(), listOf(dinner), emptyList()))
        assertEquals(7_000L, memberBalanceDetail("a", listOf(dinner), 2_000L).paidCents)
        assertEquals(listOf(7_000L, 3_000L), statsOf(listOf(dinner)).members.map { it.paidCents })
    }

    @Test
    fun `an expense with several payers is settled when the difference is paid`() {
        assertEquals(ExpenseSettlement.UNSETTLED, settlementOf("1", listOf(dinner), emptyList()))
        assertEquals(ExpenseSettlement.PARTIAL, settlementOf("1", listOf(dinner), listOf(payment("b", "a", 500, createdAt = 20))))
        assertEquals(ExpenseSettlement.SETTLED, settlementOf("1", listOf(dinner), listOf(payment("b", "a", 2_000, createdAt = 20))))
    }
}
