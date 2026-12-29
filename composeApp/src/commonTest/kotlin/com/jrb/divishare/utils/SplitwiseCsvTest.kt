package com.jrb.divishare.utils

import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.domain.model.computeBalances
import com.jrb.divishare.domain.model.Expense
import com.jrb.divishare.domain.model.ExpenseSplit
import com.jrb.divishare.domain.model.Settlement
import com.jrb.divishare.domain.model.toEntries
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SplitwiseCsvTest {
    private val sample = """
        Date,Description,Category,Cost,Currency,Ana García,Luis,Eva (ex)

        2026-07-06,"Cena, vino y ''postre''",Dining out,90.00,EUR,60.00,-30.00,-30.00
        2026-07-07,Hotel,Hotel,100.00,EUR,33.333,33.333,-66.666
        2026-07-08,Luis paid Ana G.,Payment,30.00,EUR,-30.00,30.00,0.00
        2026-07-09,Taxi,Taxi,20.00,USD,0.00,20.00,-20.00
        2026-07-10,Lo mío,General,15.00,EUR,0.00,0.00,0.00

        2026-07-11,Total balance, , ,EUR,63.33,63.33,-126.67
        2026-07-11,Total balance, , ,USD,0.00,20.00,-20.00
    """.trimIndent().replace("''", "\"\"")

    private fun read(text: String = sample) = parseSplitwiseCsv(text.encodeToByteArray())

    @Test
    fun `each currency becomes a group and the balances are left out`() {
        val found = assertNotNull(read())
        assertEquals(listOf("Ana García", "Luis", "Eva ex"), found.people)
        assertEquals(listOf("EUR", "USD"), found.ledgers.map { it.currency })
        assertEquals(1, found.skipped)
        assertEquals(19_000L, found.ledgers[0].totalCents)
        assertEquals(1, found.ledgers[0].payments.size)
    }

    @Test
    fun `one payer gets the whole cost and their own share`() {
        val dinner = read()!!.ledgers[0].expenses.first { it.category == ExpenseCategory.FOOD }
        assertEquals("Cena, vino y \"postre\"", dinner.description)
        assertEquals(mapOf(0 to 9_000L), dinner.paidCents)
        assertEquals(mapOf(0 to 3_000L, 1 to 3_000L, 2 to 3_000L), dinner.shareCents)
        assertEquals("2026-07-06", isoDate(dinner.createdAt))
    }

    @Test
    fun `whoever paid with somebody else is owed the same as in Splitwise`() {
        val hotel = read()!!.ledgers[0].expenses.first { it.category == ExpenseCategory.TRAVEL }
        assertEquals(10_000L, hotel.paidCents.values.sum())
        assertEquals(10_000L, hotel.shareCents.values.sum())
        assertEquals(6_666L, hotel.shareCents[2])
        assertEquals(2, hotel.paidCents.size)
    }

    @Test
    fun `a payment goes from whoever paid to whoever got it`() {
        val payment = read()!!.ledgers[0].payments.single()
        assertEquals(1 to 0, payment.from to payment.to)
        assertEquals(3_000L, payment.amountCents)
    }

    @Test
    fun `what is written down adds up to the balances of the file`() {
        val ids = listOf("a", "l", "e")
        val (expenses, payments) = read()!!.ledgers[0].toEntries("g", ids)
        val balances = computeBalances(
            emptyList(),
            expenses.mapIndexed { i, e ->
                Expense("$i", "g", e.paidById, e.description, e.amountCents, e.category, null, e.createdAt!!,
                    e.splits.map { ExpenseSplit("", "$i", it.owedById, it.amountCents, it.percentage) }, payers = e.payers)
            },
            payments.map { (p, at) -> Settlement("", "g", p.payerId, p.receiverId, p.amountCents, p.method, at) }
        )
        // 60 + 33.33 - 30, -30 + 33.33 + 30, -30 - 66.66
        assertEquals(0L, balances.values.sum())
        assertTrue(balances.getValue("a") in 6_333L..6_334L)
        assertTrue(balances.getValue("l") in 3_333L..3_334L)
        assertEquals(-9_666L, balances.getValue("e"))
        expenses.forEach { assertEquals(it.amountCents, it.splits.sumOf { s -> s.amountCents }) }
    }

    @Test
    fun `semicolons and decimal commas are read too`() {
        val found = assertNotNull(read("\uFEFFFecha;Descripción;Categoría;Coste;Moneda;Ana;Luis\r\n2026-07-06;Luz;Electricity;1.234,50;EUR;617,25;-617,25\r\n"))
        assertEquals(123_450L, found.ledgers.single().totalCents)
        assertEquals(ExpenseCategory.BILLS, found.ledgers.single().expenses.single().category)
    }

    @Test
    fun `anything else is not taken for one of those files`() {
        assertNull(read(""))
        assertNull(read("hola"))
        assertNull(read("Date,Description,Category,Cost,Currency,Ana,Luis\n"))
        assertNull(read("a,b,c,d,e,f,g\n1,2,3,4,5,6,7\n"))
        assertNull(parseSplitwiseCsv(ByteArray(2_000) { (it * 7).toByte() }))
    }

    @Test
    fun `a row that does not add up is left out`() {
        val found = assertNotNull(read(sample.replace("60.00,-30.00,-30.00", "60.00,-10.00,-30.00")))
        assertEquals(2, found.skipped)
    }
}
