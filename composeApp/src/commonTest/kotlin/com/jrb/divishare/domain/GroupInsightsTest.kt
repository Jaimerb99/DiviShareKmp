package com.jrb.divishare.domain

import com.jrb.divishare.domain.model.CurrencyTotal
import com.jrb.divishare.domain.model.ExpenseCategory
import com.jrb.divishare.domain.model.Group
import com.jrb.divishare.domain.model.Month
import com.jrb.divishare.domain.model.PaymentTotals
import com.jrb.divishare.domain.model.categoriesOf
import com.jrb.divishare.domain.model.lastMovements
import com.jrb.divishare.domain.model.matching
import com.jrb.divishare.domain.model.monthTotalsOf
import com.jrb.divishare.domain.model.monthsOf
import com.jrb.divishare.domain.model.paymentTotalsOf
import com.jrb.divishare.domain.model.statsOf
import com.jrb.divishare.domain.model.suggestCategory
import com.jrb.divishare.domain.model.totalsOf
import com.jrb.divishare.utils.CsvLabels
import com.jrb.divishare.utils.groupCsv
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GroupInsightsTest {
    private val dinner = expense("1", "ana", 1_000, "ana" to 1_000, "luis" to 1_000).copy(description = "Cena; con \"postre\"", category = "general")
    private val taxi = expense("2", "luis", 2_000, "ana" to 500, "luis" to 500).copy(description = "=Taxi", category = "transport")
    private val old = expense("3", "ana", 3_000, "luis" to 300).copy(category = "something new")

    @Test
    fun theTotalsAddUp() {
        val stats = statsOf(listOf(dinner, taxi, old))
        assertEquals(3_300, stats.totalCents)
        assertEquals(listOf(ExpenseCategory.FOOD to 2_000L, ExpenseCategory.TRANSPORT to 1_000L, ExpenseCategory.GENERAL to 300L), stats.categories.map { it.category to it.cents })
        assertEquals(listOf("ana" to 2_300L, "luis" to 1_000L), stats.members.map { it.memberId to it.paidCents })
        assertEquals(stats.totalCents, stats.members.sumOf { it.shareCents })
    }

    @Test
    fun anExpenseIsFoundByItsNameWhoPaidOrWhatItWas() {
        val all = listOf(dinner, taxi, old)
        assertEquals(listOf(dinner), all.matching("cena", null) { it })
        assertEquals(listOf(taxi), all.matching(" LUIS ", null) { it })
        assertEquals(listOf(taxi), all.matching("", ExpenseCategory.TRANSPORT) { it })
        assertEquals(emptyList(), all.matching("cena", ExpenseCategory.TRANSPORT) { it })
    }

    @Test
    fun theMonthsGoFromTheLastOneBack() {
        val day = 86_400_000L
        val january = taxi.copy(createdAt = 1_767_700_000_000)
        val all = listOf(january, january.copy(createdAt = january.createdAt + day), january.copy(createdAt = january.createdAt - 40 * day), january.copy(createdAt = january.createdAt + 40 * day))
        assertEquals(listOf(Month(2026, 2), Month(2026, 1), Month(2025, 11)), monthsOf(all))
    }

    @Test
    fun whatIsOwedAndWhatOwesAreNotMixedNorAreTheCurrencies() {
        fun group(id: String, currency: String) = Group(id, id, currency, "general", "ana", createdAt = 5, updatedAt = 5)
        val groups = listOf(group("yen", "JPY"), group("trip", "EUR"), group("flat", "EUR"), group("even", "USD"))
        val totals = totalsOf(groups, mapOf("yen" to -300L, "trip" to 1_000L, "flat" to -400L, "even" to 0L))
        assertEquals(listOf(CurrencyTotal("EUR", 1_000, 400), CurrencyTotal("JPY", 0, 300)), totals)
        assertEquals(mapOf("yen" to 5L, "trip" to 2_000L), lastMovements(groups.take(2), listOf(taxi.copy(groupId = "trip", createdAt = 2_000)), emptyList()))
    }

    @Test
    fun theNameGivesTheCategoryAway() {
        assertEquals(ExpenseCategory.FOOD, suggestCategory("Cena en el hotel"))
        assertEquals(ExpenseCategory.TRAVEL, suggestCategory("Hotel"))
        assertEquals(ExpenseCategory.BILLS, suggestCategory("Factura de la luz"))
        assertEquals(ExpenseCategory.GROCERIES, suggestCategory("compras Mercadona"))
        // "bar" is a hint, and "barco" is not a bar
        assertNull(suggestCategory("barco"))
        assertNull(suggestCategory(""))
    }

    @Test
    fun theSpreadsheetOpensWellAndRunsNothing() {
        val group = Group("g", "Viaje", "EUR", "general", "u", 0, 0, listOf(member("ana"), member("luis")))
        val labels = CsvLabels("Fecha", "Concepto", "Categoría", "Pagado por", "Importe", "Pago", "Antiguo", { it.key })
        val lines = groupCsv(group, listOf(taxi, dinner), listOf(payment("luis", "ana", 700, createdAt = 5_000)), labels, decimalComma = true)
            .decodeToString().removePrefix("\uFEFF").trimEnd().split("\r\n")
        assertEquals("Fecha;Concepto;Categoría;Pagado por;Importe (EUR);ana;luis", lines[0])
        assertContains(lines[1], "\"Cena; con \"\"postre\"\"\";food;ana;20,00;10,00;10,00")
        assertContains(lines[2], ";'=Taxi;")
        assertContains(lines[3], "luis → ana;Pago;luis;7,00;;")
    }

    @Test
    fun eachPersonHasTheirOwnFigures() {
        val day = 24 * 3_600_000L
        val june = 1_781_000_000_000L
        val dinner = expense("d", "a", june, "a" to 1_000L, "b" to 3_000L)
        val taxi = expense("t", "b", june + 62 * day, "a" to 500L)
        val both = listOf(dinner, taxi)
        assertEquals(1_500, categoriesOf(both, "a").sumOf { it.cents })
        assertEquals(4_500, categoriesOf(both, null).sumOf { it.cents })
        assertEquals(emptyList(), categoriesOf(both, "z"))

        // The month in between is there, empty
        val months = monthTotalsOf(both, "a", atMost = 6)
        assertEquals(listOf(4_000L to 1_000L, 0L to 0L, 0L to 500L), months.map { it.paidCents to it.shareCents })
        assertEquals(listOf(0L, 500L), monthTotalsOf(both, "a", atMost = 2).map { it.shareCents })
        assertEquals(listOf(4_000L, 0L, 500L), monthTotalsOf(both, null, atMost = 6).map { it.paidCents })
        assertEquals(Month(2027, 1), Month.at(Month(2026, 12).index + 1))
    }

    @Test
    fun whatWasForgivenOrIsWaitingIsNotMoneyGiven() {
        val payments = listOf(payment("a", "b", 100), payment("b", "a", 30), payment("a", "b", 50).copy(method = "WAIVED"), payment("a", "b", 70).copy(isPending = true))
        assertEquals(PaymentTotals(100, 30), paymentTotalsOf(payments, "a"))
    }
}
