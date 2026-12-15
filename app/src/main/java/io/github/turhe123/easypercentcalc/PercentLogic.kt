package io.github.turhe123.easypercentcalc

/** The four questions the calculator can answer. */
enum class Mode(val chip: String, val firstLabel: String, val secondLabel: String) {
    PercentOf("What is X% of Y", "Percent", "Number"),
    WhatPercent("X is what % of Y", "Part", "Whole"),
    Increase("Increase by %", "Number", "Percent"),
    Decrease("Decrease by %", "Number", "Percent"),
}

/** Outcome of a calculation, shown on the result line. */
sealed interface CalcResult {
    data object Empty : CalcResult
    data class Error(val message: String) : CalcResult
    data class Value(val text: String) : CalcResult
}
