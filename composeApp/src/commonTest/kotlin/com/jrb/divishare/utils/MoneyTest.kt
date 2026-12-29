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

    @Test
    fun amountsAreWrittenAsInEachCountry() {
        fun spain(cents: Long, currency: String = "EUR") = formatMoney(cents, currency, "es-ES").replace('\u00A0', ' ')
        assertEquals("1234,50 €", spain(123_450))
        assertEquals("12.345,00 €", spain(1_234_500))
        assertEquals("-0,05 €", spain(-5))
        assertEquals("1500 ¥", spain(150_000, "JPY"))
        assertEquals("1,234.50 MXN", formatMoney(123_450, "MXN", "es-MX").replace('\u00A0', ' '))
        assertEquals("€1,234.50", formatMoney(123_450, "EUR", "en-GB"))
        assertEquals("-€999.00", formatMoney(-99_900, "EUR", "en"))
    }

    @Test
    fun onlyAnAmountCanBeTyped() {
        assertEquals("12,34", "12,345".cleanAmountInput())
        assertEquals("12.34", "-12.3.4x".cleanAmountInput())
        assertEquals("1500", "1500 €".cleanAmountInput())
        assertEquals(",5", ",5".cleanAmountInput())
    }

    @Test
    fun anAmountCopiedWithThousandsIsNotCutShort() {
        assertEquals("1234,56", "1.234,56 €".cleanAmountInput())
        assertEquals("1234.56", "€1,234.56".cleanAmountInput())
        assertEquals("12345678", "12.345.678".cleanAmountInput())
        assertEquals("1234567,8", "1.234.567,8".cleanAmountInput())
        assertEquals("123456.00", "₹1,23,456.00".cleanAmountInput())
        // With one alone it cannot be told, and while typing it is the decimals
        assertEquals("1.23", "1.234".cleanAmountInput())
        assertEquals("1,23", "1,23.".cleanAmountInput())
    }

    @Test
    fun theDigitsOfOtherAlphabetsAreUnderstood() {
        assertEquals("12.5", "١٢٫٥".cleanAmountInput())
        assertEquals("120", "१२०".cleanAmountInput())
    }

    @Test
    fun nobodyOwesAPartOfAYen() {
        val yen = smallestShare("JPY")
        assertEquals(listOf(33_400L, 33_300L, 33_300L), splitCentsEqually(100_000L, 3, yen))
        assertEquals(listOf(100L, 100L, 0L), splitCentsEqually(200L, 3, yen))
        assertEquals(listOf(34L, 33L, 33L), splitCentsEqually(100L, 3, smallestShare("EUR")))
        // Written with cents, not one is lost
        assertEquals(10_050L, splitCentsEqually(10_050L, 3, yen).sum())
        assertEquals(listOf(33_400L, 33_300L, 33_300L), giveOutRounding(listOf(33_300L, 33_300L, 33_300L), listOf(33.33, 33.33, 33.33), 100_000L, yen))
    }

    @Test
    fun aNameIsNotCutThroughAnEmoji() {
        assertEquals("ab", "ab😀".cutTo(3))
        assertEquals("ab😀", "ab😀".cutTo(4))
        assertEquals("", "".cutTo(4))
    }

    @Test
    fun theCentsThatPercentagesLeaveOverAreGivenOut() {
        assertEquals(listOf(334L, 333L, 333L), giveOutRounding(listOf(333L, 333L, 333L), listOf(33.33, 33.33, 33.33), 1000L))
        assertEquals(listOf(500L, 500L), giveOutRounding(listOf(500L, 500L), listOf(0.0, 0.0), 1000L))
        // These do not add up because something is missing, and not because of the rounding
        assertNull(giveOutRounding(listOf(300L, 300L), listOf(30.0, 30.0), 1000L))
        assertNull(giveOutRounding(listOf(333L, 333L, 333L), listOf(33.3, 33.3, 33.3), 1000L))
    }

    @Test
    fun theFieldsWriteTheDecimalsAsTheRestOfTheScreen() {
        assertEquals("16,67", "16.67".asWrittenHere("es-ES"))
        assertEquals("12,", "12.".asWrittenHere("es"))
        assertEquals("16.67", "16,67".asWrittenHere("es-MX"))
        assertEquals("16.67", "16.67".asWrittenHere("en-GB"))
        assertEquals(1667, "16,67".toCentsOrNull())
    }
}
