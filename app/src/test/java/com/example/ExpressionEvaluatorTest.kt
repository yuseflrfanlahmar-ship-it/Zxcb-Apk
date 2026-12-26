package com.example

import com.example.core.AngleUnit
import com.example.core.ConverterCategory
import com.example.core.DigitSystem
import com.example.core.EvalError
import com.example.core.EvalResult
import com.example.core.ExpressionEvaluator
import com.example.core.NumberFormatter
import com.example.core.UnitConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class ExpressionEvaluatorTest {

    private fun evalOk(expr: String, angle: AngleUnit = AngleUnit.DEG): Double {
        val result = ExpressionEvaluator.evaluate(expr, angle)
        assertTrue("Expected success for '$expr' but got $result", result is EvalResult.Success)
        return (result as EvalResult.Success).value
    }

    private fun evalErr(expr: String, expected: EvalError, angle: AngleUnit = AngleUnit.DEG) {
        val result = ExpressionEvaluator.evaluate(expr, angle)
        assertEquals("Wrong error for '$expr'", EvalResult.Error(expected), result)
    }

    @Test
    fun basicArithmeticAndPrecedence() {
        assertEquals(14.0, evalOk("2+3×4"), 1e-9)
        assertEquals(20.0, evalOk("(2+3)×4"), 1e-9)
        assertEquals(5.0, evalOk("20÷4"), 1e-9)
        assertEquals(7.5, evalOk("15÷2"), 1e-9)
        assertEquals(-5.0, evalOk("3−8"), 1e-9)
        assertEquals(2.5, evalOk("−2.5+5"), 1e-9)
    }

    @Test
    fun implicitMultiplicationAndPowers() {
        assertEquals(6.0, evalOk("2(3)"), 1e-9)
        assertEquals(12.0, evalOk("(2+1)(3+1)"), 1e-9)
        assertEquals(2.0 * PI, evalOk("2π"), 1e-9)
        assertEquals(9.0, evalOk("3√9"), 1e-9)
        assertEquals(512.0, evalOk("2^3^2"), 1e-9) // right-associative: 2^(3^2) = 512
        assertEquals(25.0, evalOk("5²"), 1e-9)
    }

    @Test
    fun smartPercentCalculation() {
        assertEquals(0.5, evalOk("50%"), 1e-9)
        assertEquals(110.0, evalOk("100+10%"), 1e-9)
        assertEquals(75.0, evalOk("100−25%"), 1e-9)
        assertEquals(50.0, evalOk("200×25%"), 1e-9)
    }

    @Test
    fun scientificFunctionsDegAndRad() {
        assertEquals(0.5, evalOk("sin(30)", AngleUnit.DEG), 1e-9)
        assertEquals(0.0, evalOk("cos(90)", AngleUnit.DEG), 1e-9)
        assertEquals(1.0, evalOk("tan(45)", AngleUnit.DEG), 1e-9)
        assertEquals(30.0, evalOk("sin⁻¹(0.5)", AngleUnit.DEG), 1e-9)
        assertEquals(1.0, evalOk("sin(π÷2)", AngleUnit.RAD), 1e-9)
        assertEquals(2.0, evalOk("log(100)"), 1e-9)
        assertEquals(1.0, evalOk("ln(e)"), 1e-9)
        assertEquals(120.0, evalOk("5!"), 1e-9)
        assertEquals(3.0, evalOk("∛27"), 1e-9)
        assertEquals(7.0, evalOk("abs(−7)"), 1e-9)
    }

    @Test
    fun errorHandling() {
        evalErr("10÷0", EvalError.DIVIDE_BY_ZERO)
        evalErr("√(−4)", EvalError.OUT_OF_DOMAIN)
        evalErr("ln(0)", EvalError.OUT_OF_DOMAIN)
        evalErr("tan(90)", EvalError.OUT_OF_DOMAIN, AngleUnit.DEG)
        evalErr("sin⁻¹(2)", EvalError.OUT_OF_DOMAIN)
        evalErr("(−1)!", EvalError.OUT_OF_DOMAIN)
        evalErr("171!", EvalError.OVERFLOW)
    }

    @Test
    fun livePreviewAndDigitLocalization() {
        assertNull(ExpressionEvaluator.evaluatePreview("12+"))
        assertEquals(14.0, ExpressionEvaluator.evaluatePreview("2×(3+4")!!, 1e-9)
        assertEquals("١٬٢٣٤٫٥", NumberFormatter.localizeDigits("1,234.5", DigitSystem.ARABIC_INDIC))
        assertEquals("1,234.5", NumberFormatter.formatValue(1234.5))
        assertEquals("1234.5", NumberFormatter.normalizeToCanonical("١٬٢٣٤٫٥"))
    }

    @Test
    fun unitConverterAccuracy() {
        val lenUnits = UnitConverter.unitsByCategory.getValue(ConverterCategory.LENGTH)
        val km = lenUnits.first { it.id == "km" }
        val m = lenUnits.first { it.id == "m" }
        assertEquals(1500.0, UnitConverter.convert(ConverterCategory.LENGTH, 1.5, km, m), 1e-9)

        val tempUnits = UnitConverter.unitsByCategory.getValue(ConverterCategory.TEMPERATURE)
        val c = tempUnits.first { it.id == "c" }
        val f = tempUnits.first { it.id == "f" }
        val k = tempUnits.first { it.id == "k" }
        assertEquals(212.0, UnitConverter.convert(ConverterCategory.TEMPERATURE, 100.0, c, f), 1e-9)
        assertEquals(0.0, UnitConverter.convert(ConverterCategory.TEMPERATURE, 273.15, k, c), 1e-9)
    }
}
