package io.github.skavos.calmlauncher.feature.search

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Tiny calculator for the search field: + - * / ^ %, parentheses, unary minus and both
 * decimal separators ("2,5*4"). Returns null unless the input is a complete expression with
 * at least one operator, so plain numbers or app names never show a result.
 */
object Calculator {

    private val ALLOWED = Regex("^[0-9.,+\\-*/×÷:^%()\\s]+$")
    private val HAS_OPERATOR = Regex("[0-9)%]\\s*[+\\-*/×÷:^]\\s*[0-9(.,-]|%")

    fun evaluate(input: String): Double? {
        val text = input.trim()
        if (text.isEmpty() || !ALLOWED.matches(text) || !HAS_OPERATOR.containsMatchIn(text)) return null
        val normalized = text
            .replace('×', '*').replace('÷', '/').replace(':', '/')
            .replace(',', '.')
            .filter { !it.isWhitespace() }
        return try {
            Parser(normalized).parse().takeIf { it.isFinite() }
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    /** German formatting, at most 10 significant decimals, no trailing zeros ("2,5", "1.000"). */
    fun format(value: Double, locale: Locale = Locale.GERMANY): String {
        val rounded = BigDecimal(value).round(MathContext(12, RoundingMode.HALF_UP)).stripTrailingZeros()
        val pattern = DecimalFormat("#,##0.##########", DecimalFormatSymbols(locale))
        return pattern.format(rounded)
    }

    /** Recursive-descent parser: expr = term (('+'|'-') term)*, term = power (('*'|'/') power)*. */
    private class Parser(private val s: String) {
        private var pos = 0

        fun parse(): Double {
            val value = expression()
            require(pos == s.length) { "Unexpected '${s[pos]}'" }
            return value
        }

        private fun expression(): Double {
            var value = term()
            while (true) {
                value = when (peek()) {
                    '+' -> { pos++; value + term() }
                    '-' -> { pos++; value - term() }
                    else -> return value
                }
            }
        }

        private fun term(): Double {
            var value = power()
            while (true) {
                value = when (peek()) {
                    '*' -> { pos++; value * power() }
                    '/' -> { pos++; value / power() }
                    else -> return value
                }
            }
        }

        private fun power(): Double {
            val base = unary()
            if (peek() == '^') {
                pos++
                return Math.pow(base, power()) // right-associative
            }
            return base
        }

        private fun unary(): Double = when (peek()) {
            '-' -> { pos++; -unary() }
            '+' -> { pos++; unary() }
            else -> percent()
        }

        private fun percent(): Double {
            var value = primary()
            while (peek() == '%') {
                pos++
                value /= 100
            }
            return value
        }

        private fun primary(): Double {
            if (peek() == '(') {
                pos++
                val value = expression()
                require(peek() == ')') { "Missing ')'" }
                pos++
                return value
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            require(pos > start) { "Number expected" }
            return s.substring(start, pos).toDoubleOrNull() ?: throw IllegalArgumentException("Bad number")
        }

        private fun peek(): Char? = s.getOrNull(pos)
    }
}
