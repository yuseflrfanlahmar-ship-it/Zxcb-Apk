package com.example.core

import androidx.annotation.StringRes
import com.example.R

enum class AppMode {
    CALCULATOR,
    CONVERTER,
}

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark),
}

enum class DigitSystem(@StringRes val labelRes: Int) {
    WESTERN(R.string.digits_western),
    ARABIC_INDIC(R.string.digits_arabic_indic),
}

enum class AngleUnit(@StringRes val labelRes: Int, @StringRes val shortRes: Int) {
    DEG(R.string.angle_deg, R.string.angle_deg_short),
    RAD(R.string.angle_rad, R.string.angle_rad_short),
}

data class CalculationHistoryItem(
    val id: Long,
    val expression: String,
    val result: String,
    val timestampMillis: Long,
)

enum class EvalError(@StringRes val messageRes: Int) {
    DIVIDE_BY_ZERO(R.string.error_divide_by_zero),
    INVALID_EXPRESSION(R.string.error_invalid_expression),
    OUT_OF_DOMAIN(R.string.error_out_of_domain),
    OVERFLOW(R.string.error_overflow),
}

sealed interface EvalResult {
    data class Success(val value: Double) : EvalResult
    data class Error(val reason: EvalError) : EvalResult
}
