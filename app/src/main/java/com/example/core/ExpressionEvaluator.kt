package com.example.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Recursive-descent mathematical expression evaluator supporting operator precedence,
 * implicit multiplication, smart calculator percentages, trig (DEG/RAD), logarithms,
 * roots, factorials, and scientific constants.
 */
object ExpressionEvaluator {

    private class ParserException(val error: EvalError) : RuntimeException()

    fun evaluate(rawExpression: String, angleUnit: AngleUnit = AngleUnit.DEG): EvalResult {
        val cleaned = preprocess(rawExpression)
        if (cleaned.isEmpty()) return EvalResult.Error(EvalError.INVALID_EXPRESSION)

        return try {
            val parser = Parser(cleaned, angleUnit)
            val value = parser.parseExpression()
            if (!parser.isAtEnd()) {
                return EvalResult.Error(EvalError.INVALID_EXPRESSION)
            }
            if (value.isNaN()) {
                EvalResult.Error(EvalError.OUT_OF_DOMAIN)
            } else if (value.isInfinite()) {
                EvalResult.Error(EvalError.OVERFLOW)
            } else {
                val snapped = if (abs(value) < 1e-13) 0.0 else value
                EvalResult.Success(snapped)
            }
        } catch (e: ParserException) {
            EvalResult.Error(e.error)
        } catch (_: Exception) {
            EvalResult.Error(EvalError.INVALID_EXPRESSION)
        }
    }

    /**
     * Attempts to evaluate a live expression for instant preview.
     * Auto-closes unclosed parentheses so `sin(30` or `2*(3+4` previews cleanly.
     */
    fun evaluatePreview(rawExpression: String, angleUnit: AngleUnit = AngleUnit.DEG): Double? {
        if (rawExpression.isBlank()) return null
        val trimmed = rawExpression.trimEnd()
        // Wait for operand if expression ends with a binary operator or '('
        val last = trimmed.last()
        if (last in charArrayOf('+', '-', '−', '×', '÷', '*', '/', '^', '(', '√', '∛')) {
            return null
        }
        val openParens = trimmed.count { it == '(' }
        val closeParens = trimmed.count { it == ')' }
        val balanced = if (openParens > closeParens) {
            trimmed + ")".repeat(openParens - closeParens)
        } else {
            trimmed
        }
        val result = evaluate(balanced, angleUnit)
        return (result as? EvalResult.Success)?.value
    }

    private fun preprocess(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                ' ', '\u00A0', ',', '٬' -> Unit
                '×', '·', '✕' -> sb.append('*')
                '÷' -> sb.append('/')
                '−', '–' -> sb.append('-')
                '٫' -> sb.append('.')
                '٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩' -> sb.append(ch - '٠')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private class Parser(
        private val input: String,
        private val angleUnit: AngleUnit,
    ) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= input.length

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun consume(): Char = input[pos++]

        private data class TermValue(val value: Double, val isPercent: Boolean = false)

        fun parseExpression(): Double {
            var left = parseTerm().value
            while (!isAtEnd()) {
                val op = peek()
                if (op == '+' || op == '-') {
                    consume()
                    val right = parseTerm()
                    left = if (right.isPercent) {
                        // Smart calculator percent: 100 + 10% = 110, 100 - 10% = 90
                        if (op == '+') left + (left * right.value) else left - (left * right.value)
                    } else {
                        if (op == '+') left + right.value else left - right.value
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): TermValue {
            var left = parsePower()
            while (!isAtEnd()) {
                val next = peek() ?: break
                when {
                    next == '*' -> {
                        consume()
                        val right = parsePower()
                        left = TermValue(left.value * right.value, isPercent = false)
                    }
                    next == '/' -> {
                        consume()
                        val right = parsePower()
                        if (right.value == 0.0) throw ParserException(EvalError.DIVIDE_BY_ZERO)
                        left = TermValue(left.value / right.value, isPercent = false)
                    }
                    isImplicitMultiplicationStart(next) -> {
                        val right = parsePower()
                        left = TermValue(left.value * right.value, isPercent = false)
                    }
                    else -> break
                }
            }
            return left
        }

        private fun isImplicitMultiplicationStart(ch: Char): Boolean {
            return ch == '(' || ch == 'π' || ch == 'e' || ch == '√' || ch == '∛' ||
                ch.isLetter() || ch.isDigit() || ch == '.'
        }

        private fun parsePower(): TermValue {
            val base = parseUnary()
            if (!isAtEnd() && peek() == '^') {
                consume()
                val exponent = parsePower()
                val result = base.value.pow(exponent.value)
                if (result.isNaN()) throw ParserException(EvalError.OUT_OF_DOMAIN)
                if (result.isInfinite()) throw ParserException(EvalError.OVERFLOW)
                return TermValue(result, isPercent = false)
            }
            return base
        }

        private fun parseUnary(): TermValue {
            val ch = peek() ?: throw ParserException(EvalError.INVALID_EXPRESSION)
            return when (ch) {
                '+' -> {
                    consume()
                    parseUnary()
                }
                '-' -> {
                    consume()
                    val inner = parseUnary()
                    TermValue(-inner.value, isPercent = inner.isPercent)
                }
                else -> parsePostfix()
            }
        }

        private fun parsePostfix(): TermValue {
            var term = parsePrimary()
            while (!isAtEnd()) {
                when (peek()) {
                    '!' -> {
                        consume()
                        term = TermValue(factorial(term.value), isPercent = false)
                    }
                    '%' -> {
                        consume()
                        term = TermValue(term.value / 100.0, isPercent = true)
                    }
                    '²' -> {
                        consume()
                        term = TermValue(term.value * term.value, isPercent = false)
                    }
                    else -> break
                }
            }
            return term
        }

        private fun parsePrimary(): TermValue {
            val ch = peek() ?: throw ParserException(EvalError.INVALID_EXPRESSION)

            return when {
                ch == '(' -> {
                    consume()
                    val value = parseExpression()
                    if (peek() != ')') throw ParserException(EvalError.INVALID_EXPRESSION)
                    consume()
                    TermValue(value)
                }
                ch == 'π' -> {
                    consume()
                    TermValue(PI)
                }
                ch == 'e' && !isFollowedByLetter() -> {
                    consume()
                    TermValue(Math.E)
                }
                ch == '√' -> {
                    consume()
                    val inner = parseUnary().value
                    if (inner < 0.0) throw ParserException(EvalError.OUT_OF_DOMAIN)
                    TermValue(sqrt(inner))
                }
                ch == '∛' -> {
                    consume()
                    val inner = parseUnary().value
                    TermValue(cbrt(inner))
                }
                ch.isDigit() || ch == '.' -> TermValue(parseNumber())
                ch.isLetter() -> TermValue(parseFunction())
                else -> throw ParserException(EvalError.INVALID_EXPRESSION)
            }
        }

        private fun isFollowedByLetter(): Boolean {
            return pos + 1 < input.length && input[pos + 1].isLetter()
        }

        private fun parseNumber(): Double {
            val start = pos
            var hasDot = false
            while (!isAtEnd()) {
                val c = peek()!!
                if (c.isDigit()) {
                    consume()
                } else if (c == '.' && !hasDot) {
                    hasDot = true
                    consume()
                } else {
                    break
                }
            }
            val token = input.substring(start, pos)
            if (token == "." || token.isEmpty()) throw ParserException(EvalError.INVALID_EXPRESSION)
            return token.toDoubleOrNull() ?: throw ParserException(EvalError.INVALID_EXPRESSION)
        }

        private fun parseFunction(): Double {
            val start = pos
            while (!isAtEnd() && (peek()!!.isLetter() || peek() == '⁻' || peek() == '¹')) {
                consume()
            }
            val name = input.substring(start, pos).lowercase()
            // Support either func(expr) or func followed by unary operand (e.g., sin30)
            val arg = if (peek() == '(') {
                consume()
                val value = parseExpression()
                if (peek() != ')') throw ParserException(EvalError.INVALID_EXPRESSION)
                consume()
                value
            } else {
                parseUnary().value
            }

            return when (name) {
                "sin" -> cleanTrig(sin(toRadians(arg)))
                "cos" -> cleanTrig(cos(toRadians(arg)))
                "tan" -> {
                    val rad = toRadians(arg)
                    val c = cos(rad)
                    if (abs(c) < 1e-12) throw ParserException(EvalError.OUT_OF_DOMAIN)
                    cleanTrig(tan(rad))
                }
                "asin", "sin⁻¹" -> {
                    if (arg < -1.0 || arg > 1.0) throw ParserException(EvalError.OUT_OF_DOMAIN)
                    fromRadians(asin(arg))
                }
                "acos", "cos⁻¹" -> {
                    if (arg < -1.0 || arg > 1.0) throw ParserException(EvalError.OUT_OF_DOMAIN)
                    fromRadians(acos(arg))
                }
                "atan", "tan⁻¹" -> fromRadians(atan(arg))
                "ln" -> {
                    if (arg <= 0.0) throw ParserException(EvalError.OUT_OF_DOMAIN)
                    ln(arg)
                }
                "log" -> {
                    if (arg <= 0.0) throw ParserException(EvalError.OUT_OF_DOMAIN)
                    log10(arg)
                }
                "sqrt" -> {
                    if (arg < 0.0) throw ParserException(EvalError.OUT_OF_DOMAIN)
                    sqrt(arg)
                }
                "cbrt" -> cbrt(arg)
                "abs" -> abs(arg)
                else -> throw ParserException(EvalError.INVALID_EXPRESSION)
            }
        }

        private fun toRadians(value: Double): Double =
            if (angleUnit == AngleUnit.DEG) value * PI / 180.0 else value

        private fun fromRadians(value: Double): Double =
            if (angleUnit == AngleUnit.DEG) value * 180.0 / PI else value

        private fun cleanTrig(v: Double): Double = if (abs(v) < 1e-12) 0.0 else v

        private fun factorial(n: Double): Double {
            if (n < 0.0 || n != kotlin.math.floor(n)) {
                throw ParserException(EvalError.OUT_OF_DOMAIN)
            }
            if (n > 170.0) throw ParserException(EvalError.OVERFLOW)
            var result = 1.0
            for (i in 2..n.toInt()) {
                result *= i
            }
            return result
        }
    }
}
