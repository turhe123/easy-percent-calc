package io.github.turhe123.easypercentcalc

import java.math.BigDecimal
import java.math.RoundingMode

/** Pure logic: parsing, maths, formatting and history handling. No Android imports. */
object Logic {
    const val PLACEHOLDER = "Enter two numbers"
    const val ZERO_WHOLE = "Whole cannot be zero"
    const val TOO_LARGE = "Number is too large"
    const val MAX_HISTORY = 10
    const val MAX_INPUT_LENGTH = 20
    private val LIMIT = BigDecimal("1000000000000000")
    private val HUNDRED = BigDecimal(100)

    /** Parses text with a dot or comma decimal separator. Returns null when empty or malformed. */
    fun parse(input: String): BigDecimal? {
        val s = input.trim().replace(',', '.')
        if (!Regex("-?(\\d+\\.?\\d*|\\.\\d+)").matches(s)) return null
        return s.toBigDecimalOrNull()
    }

    /** Keeps only characters a number field accepts, and caps the length. */
    fun filterInput(input: String): String =
        input.filter { it.isDigit() && it.code < 128 || it == '.' || it == ',' || it == '-' }
            .take(MAX_INPUT_LENGTH)

    /** Rounds to at most 4 decimals, drops trailing zeros, never uses exponent notation. */
    fun format(value: BigDecimal): String {
        val rounded = value.setScale(4, RoundingMode.HALF_UP)
        if (rounded.signum() == 0) return "0"
        return rounded.stripTrailingZeros().toPlainString()
    }

    fun calculate(mode: Mode, first: String, second: String): CalcResult {
        val a = parse(first)
        val b = parse(second)
        if (a == null || b == null) return CalcResult.Empty
        if (a.abs() >= LIMIT || b.abs() >= LIMIT) return CalcResult.Error(TOO_LARGE)
        val answer: BigDecimal = when (mode) {
            Mode.PercentOf -> a.multiply(b).divide(HUNDRED)
            Mode.WhatPercent -> {
                if (b.signum() == 0) return CalcResult.Error(ZERO_WHOLE)
                a.multiply(HUNDRED).divide(b, 10, RoundingMode.HALF_UP)
            }
            Mode.Increase -> a.add(a.multiply(b).divide(HUNDRED))
            Mode.Decrease -> a.subtract(a.multiply(b).divide(HUNDRED))
        }
        if (answer.abs() >= LIMIT) return CalcResult.Error(TOO_LARGE)
        val x = format(a)
        val y = format(b)
        val r = format(answer)
        val text = when (mode) {
            Mode.PercentOf -> "$x% of $y = $r"
            Mode.WhatPercent -> "$x of $y = $r%"
            Mode.Increase -> "$x + $y% = $r"
            Mode.Decrease -> "$x − $y% = $r"
        }
        return CalcResult.Value(text)
    }

    /** Adds an entry at the top, removing an identical older one, keeping at most 10. */
    fun addToHistory(history: List<String>, entry: String): List<String> =
        (listOf(entry) + history.filter { it != entry }).take(MAX_HISTORY)

    fun encodeHistory(history: List<String>): String = history.joinToString("\n")

    fun decodeHistory(raw: String?): List<String> =
        raw.orEmpty().split("\n").filter { it.isNotBlank() }.take(MAX_HISTORY)

    fun modeFromName(name: String?): Mode = Mode.entries.firstOrNull { it.name == name } ?: Mode.PercentOf
}
