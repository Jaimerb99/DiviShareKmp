package com.jrb.divishare.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoneyTest {

    @Test
    fun anAmountIsSplitWithoutLosingCents() {
        assertEquals(listOf(34L, 33L, 33L), splitCentsEqually(100L, 3))
        assertEquals(listOf(50L, 50L), splitCentsEqually(100L, 2))
    }

    @Test
    fun theSharesAlwaysAddUpToTheTotal() {
        for (total in listOf(1L, 99L, 1001L, 123457L)) {
            for (parts in 1..9) {
                assertEquals(total, splitCentsEqually(total, parts).sum())
            }
        }
    }

    @Test
    fun noPartsGivesNoShares() {
        assertTrue(splitCentsEqually(100L, 0).isEmpty())
    }

    @Test
    fun centsAreFormattedWithTwoDecimalsAndSign() {
        assertEquals("12.34", 1234L.formatCents())
        assertEquals("0.05", 5L.formatCents())
        assertEquals("-12.34", (-1234L).formatCents())
        assertEquals("0.00", 0L.formatCents())
    }

    @Test
    fun aTypedAmountAcceptsCommaOrPoint() {
        assertEquals(1250L, "12,5".toCentsOrNull())
        assertEquals(1250L, "12.50".toCentsOrNull())
        assertNull("abc".toCentsOrNull())
    }

    @Test
    fun decimalsAreTrimmedWithoutTrailingZeros() {
        assertEquals("1.085", formatDecimal(1.0850, 4))
        assertEquals("100", formatDecimal(100.0, 2))
        assertEquals("-2.5", formatDecimal(-2.5, 2))
    }
}
