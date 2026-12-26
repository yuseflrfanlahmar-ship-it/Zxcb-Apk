package com.example.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object NumberFormatter {
    private val westernDigits = charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9')
    private val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

    fun formatValue(value: Double, fixedDecimals: Int? = null): String {
        if (value.isNaN() || value.isInfinite()) return ""
        val clean = if (abs(value) < 1e-13) 0.0 else value
        val absVal = abs(clean)

        if (fixedDecimals != null && absVal < 1e12) {
            val bd = BigDecimal.valueOf(clean).setScale(fixedDecimals, RoundingMode.HALF_UP)
            val stripped = bd.stripTrailingZeros()
            val plain = if (stripped.compareTo(BigDecimal.ZERO) == 0) "0" else stripped.toPlainString()
            return addGroupingSeparators(plain)
        }

        if (absVal != 0.0 && (absVal >= 1e12 || absVal < 1e-9)) {
            val symbols = DecimalFormatSymbols(Locale.US)
            val fmt = DecimalFormat("0.########E0", symbols)
            return fmt.format(clean).replace("E", "×10^")
        }

        val bd = BigDecimal.valueOf(clean)
            .setScale(10, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val plain = if (bd.compareTo(BigDecimal.ZERO) == 0) "0" else bd.toPlainString()
        return addGroupingSeparators(plain)
    }

    fun formatCompactConverterValue(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return ""
        val clean = if (abs(value) < 1e-14) 0.0 else value
        val absVal = abs(clean)
        if (absVal == 0.0) return "0"
        if (absVal >= 1e12 || absVal < 1e-7) {
            val symbols = DecimalFormatSymbols(Locale.US)
            return DecimalFormat("0.######E0", symbols).format(clean).replace("E", "×10^")
        }
        val bd = BigDecimal.valueOf(clean)
            .setScale(8, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        return addGroupingSeparators(bd.toPlainString())
    }

    fun addGroupingSeparators(numberText: String): String {
        val isNegative = numberText.startsWith("-")
        val unsigned = if (isNegative) numberText.substring(1) else numberText
        val parts = unsigned.split('.')
        val intPart = parts[0]
        val grouped = buildString {
            val len = intPart.length
            for (i in intPart.indices) {
                if (i > 0 && (len - i) % 3 == 0) {
                    append(',')
                }
                append(intPart[i])
            }
        }
        val result = if (parts.size > 1) "$grouped.${parts[1]}" else grouped
        return if (isNegative) "−$result" else result
    }

    /**
     * Adds thousands grouping commas to integer tokens inside a live calculator expression,
     * preserving operators, decimals, and trailing zeros as the user types.
     */
    fun formatExpressionForDisplay(expression: String, digitSystem: DigitSystem): String {
        if (expression.isEmpty()) return ""
        val out = StringBuilder(expression.length + 8)
        var i = 0
        while (i < expression.length) {
            val c = expression[i]
            if (c.isDigit() || c == '.') {
                val start = i
                var hasDot = false
                while (i < expression.length && (expression[i].isDigit() || (expression[i] == '.' && !hasDot))) {
                    if (expression[i] == '.') hasDot = true
                    i++
                }
                val token = expression.substring(start, i)
                out.append(groupLiveNumberToken(token))
            } else {
                out.append(c)
                i++
            }
        }
        return localizeDigits(out.toString(), digitSystem)
    }

    private fun groupLiveNumberToken(token: String): String {
        val dotIndex = token.indexOf('.')
        val intPart = if (dotIndex >= 0) token.substring(0, dotIndex) else token
        val fracPart = if (dotIndex >= 0) token.substring(dotIndex) else ""
        if (intPart.length <= 3) return intPart + fracPart
        val grouped = buildString {
            val len = intPart.length
            for (idx in intPart.indices) {
                if (idx > 0 && (len - idx) % 3 == 0) append(',')
                append(intPart[idx])
            }
        }
        return grouped + fracPart
    }

    fun localizeDigits(text: String, digitSystem: DigitSystem): String {
        if (digitSystem == DigitSystem.WESTERN) return text
        val sb = StringBuilder(text.length)
        for (ch in text) {
            if (ch in '0'..'9') {
                sb.append(arabicIndicDigits[ch - '0'])
            } else if (ch == '.') {
                sb.append('٫')
            } else if (ch == ',') {
                sb.append('٬')
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun normalizeToCanonical(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            val arabicIdx = arabicIndicDigits.indexOf(ch)
            when {
                arabicIdx >= 0 -> sb.append(westernDigits[arabicIdx])
                ch == '٫' -> sb.append('.')
                ch == '٬' || ch == ',' -> Unit
                ch == '−' -> sb.append('-')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
