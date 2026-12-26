package com.example.core

import androidx.annotation.StringRes
import com.example.R

enum class ConverterCategory(@StringRes val labelRes: Int) {
    LENGTH(R.string.cat_length),
    WEIGHT(R.string.cat_weight),
    TEMPERATURE(R.string.cat_temperature),
    AREA(R.string.cat_area),
    DATA(R.string.cat_data),
    TIME(R.string.cat_time),
}

data class UnitDef(
    val id: String,
    val labelAr: String,
    val symbol: String,
    val toBaseFactor: Double,
)

object UnitConverter {

    val unitsByCategory: Map<ConverterCategory, List<UnitDef>> = mapOf(
        ConverterCategory.LENGTH to listOf(
            UnitDef("m", "متر", "m", 1.0),
            UnitDef("km", "كيلومتر", "km", 1000.0),
            UnitDef("cm", "سنتيمتر", "cm", 0.01),
            UnitDef("mm", "مليمتر", "mm", 0.001),
            UnitDef("in", "بوصة", "in", 0.0254),
            UnitDef("ft", "قدم", "ft", 0.3048),
            UnitDef("yd", "ياردة", "yd", 0.9144),
            UnitDef("mi", "ميل", "mi", 1609.344),
        ),
        ConverterCategory.WEIGHT to listOf(
            UnitDef("kg", "كيلوغرام", "kg", 1.0),
            UnitDef("g", "غرام", "g", 0.001),
            UnitDef("mg", "مليغرام", "mg", 0.000001),
            UnitDef("t", "طن متري", "t", 1000.0),
            UnitDef("lb", "رطل", "lb", 0.45359237),
            UnitDef("oz", "أونصة", "oz", 0.028349523125),
        ),
        ConverterCategory.TEMPERATURE to listOf(
            UnitDef("c", "مئوية", "°C", 1.0),
            UnitDef("f", "فهرنهايت", "°F", 1.0),
            UnitDef("k", "كلفن", "K", 1.0),
        ),
        ConverterCategory.AREA to listOf(
            UnitDef("m2", "متر مربع", "m²", 1.0),
            UnitDef("km2", "كيلومتر مربع", "km²", 1_000_000.0),
            UnitDef("ha", "هكتار", "ha", 10_000.0),
            UnitDef("cm2", "سنتيمتر مربع", "cm²", 0.0001),
            UnitDef("ft2", "قدم مربع", "ft²", 0.09290304),
            UnitDef("acre", "فدان إنجليزي", "ac", 4046.8564224),
        ),
        ConverterCategory.DATA to listOf(
            UnitDef("mb", "ميغابايت", "MB", 1024.0 * 1024.0),
            UnitDef("gb", "غيغابايت", "GB", 1024.0 * 1024.0 * 1024.0),
            UnitDef("tb", "تيرابايت", "TB", 1024.0 * 1024.0 * 1024.0 * 1024.0),
            UnitDef("kb", "كيلوبايت", "KB", 1024.0),
            UnitDef("b", "بايت", "B", 1.0),
        ),
        ConverterCategory.TIME to listOf(
            UnitDef("h", "ساعة", "h", 3600.0),
            UnitDef("min", "دقيقة", "min", 60.0),
            UnitDef("s", "ثانية", "s", 1.0),
            UnitDef("d", "يوم", "d", 86400.0),
            UnitDef("wk", "أسبوع", "wk", 604800.0),
        ),
    )

    fun convert(
        category: ConverterCategory,
        value: Double,
        from: UnitDef,
        to: UnitDef,
    ): Double {
        if (from.id == to.id) return value
        return if (category == ConverterCategory.TEMPERATURE) {
            val celsius = when (from.id) {
                "c" -> value
                "f" -> (value - 32.0) * 5.0 / 9.0
                "k" -> value - 273.15
                else -> value
            }
            when (to.id) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                "k" -> celsius + 273.15
                else -> celsius
            }
        } else {
            val inBase = value * from.toBaseFactor
            inBase / to.toBaseFactor
        }
    }

    fun ratioHint(category: ConverterCategory, from: UnitDef, to: UnitDef): String {
        val convertedOne = convert(category, 1.0, from, to)
        val formatted = NumberFormatter.formatCompactConverterValue(convertedOne)
        return "1 ${from.symbol} = $formatted ${to.symbol}"
    }
}
