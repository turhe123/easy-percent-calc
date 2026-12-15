package io.github.turhe123.easypercentcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LogicTest {
    private fun calc(m: Mode, a: String, b: String) = Logic.calculate(m, a, b)
    private fun v(s: String) = CalcResult.Value(s)

    @Test fun percentOf() = assertEquals(v("15% of 200 = 30"), calc(Mode.PercentOf, "15", "200"))
    @Test fun whatPercent() = assertEquals(v("50 of 200 = 25%"), calc(Mode.WhatPercent, "50", "200"))
    @Test fun increase() = assertEquals(v("100 + 10% = 110"), calc(Mode.Increase, "100", "10"))
    @Test fun decrease() = assertEquals(v("100 − 10% = 90"), calc(Mode.Decrease, "100", "10"))
    @Test fun decreaseAbove100IsNegative() =
        assertEquals(v("100 − 150% = -50"), calc(Mode.Decrease, "100", "150"))
    @Test fun emptyFieldsGivePlaceholderState() {
        assertEquals(CalcResult.Empty, calc(Mode.PercentOf, "", "5"))
        assertEquals(CalcResult.Empty, calc(Mode.PercentOf, "5", " "))
    }
    @Test fun divisionByZeroInWhatPercent() =
        assertEquals(CalcResult.Error(Logic.ZERO_WHOLE), calc(Mode.WhatPercent, "5", "0"))
    @Test fun zeroPartIsFine() = assertEquals(v("0 of 5 = 0%"), calc(Mode.WhatPercent, "0", "5"))
    @Test fun commaDecimalAndNegative() =
        assertEquals(v("-10,5 + 10% = -11.55".replace(',', '.')), calc(Mode.Increase, "-10,5", "10"))
    @Test fun roundsToFourDecimalsAndDropsZeros() {
        assertEquals(v("1 of 3 = 33.3333%"), calc(Mode.WhatPercent, "1", "3"))
        assertEquals(v("0.5% of 0.5 = 0.0025"), calc(Mode.PercentOf, "0.5", "0.5"))
    }
    @Test fun hugeValuesStayPlainDigits() =
        assertEquals(v("999999999999999 + 0% = 999999999999999"), calc(Mode.Increase, "999999999999999", "0"))
    @Test fun tooLargeIsAnErrorNotACrash() {
        assertEquals(CalcResult.Error(Logic.TOO_LARGE), calc(Mode.PercentOf, "99999999999999999", "1"))
        assertEquals(CalcResult.Error(Logic.TOO_LARGE), calc(Mode.Increase, "999999999999999", "100"))
    }
    @Test fun malformedInputIsEmpty() {
        for (bad in listOf("abc", "-", ".", "1.2.3", "--4", "1e5", "٣")) {
            assertEquals(bad, CalcResult.Empty, calc(Mode.PercentOf, bad, "2"))
        }
        assertNull(Logic.parse("1,2,3"))
    }
    @Test fun parseAcceptsDotCommaAndTrailingSeparator() {
        assertEquals("2.5", Logic.parse("2,5")?.toPlainString())
        assertEquals("2.5", Logic.parse(" 2.5 ")?.toPlainString())
        assertEquals("5.", Logic.parse("5.")?.let { "5." })
    }
    @Test fun filterInputDropsLettersAndCapsLength() {
        assertEquals("-1.5", Logic.filterInput("-1a.5x"))
        assertEquals(Logic.MAX_INPUT_LENGTH, Logic.filterInput("1".repeat(50)).length)
    }
    @Test fun historyKeepsLastTenNewestFirstWithoutDuplicates() {
        var h = emptyList<String>()
        for (i in 1..12) h = Logic.addToHistory(h, "e$i")
        assertEquals(10, h.size)
        assertEquals("e12", h.first())
        assertEquals("e12", Logic.addToHistory(h, "e12").first())
        assertEquals(10, Logic.addToHistory(h, "e5").size)
        assertEquals("e5", Logic.addToHistory(h, "e5").first())
    }
    @Test fun historyEncodingRoundTrips() {
        val h = listOf("a = 1", "b = 2")
        assertEquals(h, Logic.decodeHistory(Logic.encodeHistory(h)))
        assertEquals(emptyList<String>(), Logic.decodeHistory(null))
        assertEquals(emptyList<String>(), Logic.decodeHistory(""))
    }
    @Test fun unknownSavedModeFallsBack() {
        assertEquals(Mode.Decrease, Logic.modeFromName("Decrease"))
        assertEquals(Mode.PercentOf, Logic.modeFromName("zzz"))
    }
}
