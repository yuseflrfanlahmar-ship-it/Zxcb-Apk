package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.R
import com.example.core.AngleUnit
import com.example.core.AppMode
import com.example.core.CalculationHistoryItem
import com.example.core.CalculatorStore
import com.example.core.ConverterCategory
import com.example.core.DigitSystem
import com.example.core.EvalError
import com.example.core.EvalResult
import com.example.core.ExpressionEvaluator
import com.example.core.NumberFormatter
import com.example.core.ThemeMode
import com.example.core.UnitConverter
import com.example.core.UnitDef
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

data class ConverterUiState(
    val category: ConverterCategory = ConverterCategory.LENGTH,
    val fromUnit: UnitDef = UnitConverter.unitsByCategory.getValue(ConverterCategory.LENGTH)[1], // km
    val toUnit: UnitDef = UnitConverter.unitsByCategory.getValue(ConverterCategory.LENGTH)[0], // m
    val inputText: String = "1",
    val outputValue: Double = 1000.0,
)

data class HesabaUiState(
    val mode: AppMode = AppMode.CALCULATOR,
    val expression: String = "",
    val previousExpression: String = "",
    val resultText: String = "",
    val livePreview: String = "",
    val error: EvalError? = null,
    val justEvaluated: Boolean = false,
    val isScientificExpanded: Boolean = false,
    val isSecondFunction: Boolean = false,
    val memoryValue: Double = 0.0,
    val hasMemory: Boolean = false,
    val history: List<CalculationHistoryItem> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val digitSystem: DigitSystem = DigitSystem.WESTERN,
    val angleUnit: AngleUnit = AngleUnit.DEG,
    val fixedDecimals: Int? = null,
    val hapticsEnabled: Boolean = true,
    val showHistorySheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val converter: ConverterUiState = ConverterUiState(),
)

sealed interface UiFeedback {
    data class Message(val stringRes: Int) : UiFeedback
    data class CopyText(val text: String) : UiFeedback
}

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {
    private val store = CalculatorStore(application.applicationContext)

    private val _uiState = MutableStateFlow(
        HesabaUiState(
            history = store.loadHistory(),
            themeMode = store.loadThemeMode(),
            digitSystem = store.loadDigitSystem(),
            angleUnit = store.loadAngleUnit(),
            fixedDecimals = store.loadFixedDecimals(),
            hapticsEnabled = store.loadHapticsEnabled(),
        )
    )
    val uiState: StateFlow<HesabaUiState> = _uiState.asStateFlow()

    private val _feedback = MutableSharedFlow<UiFeedback>(extraBufferCapacity = 8)
    val feedback: SharedFlow<UiFeedback> = _feedback.asSharedFlow()

    private var lastNumericResult: Double? = null

    fun setMode(mode: AppMode) {
        _uiState.update { it.copy(mode = mode) }
    }

    fun toggleScientific() {
        _uiState.update { it.copy(isScientificExpanded = !it.isScientificExpanded) }
    }

    fun toggleSecondFunction() {
        _uiState.update { it.copy(isSecondFunction = !it.isSecondFunction) }
    }

    fun toggleAngleUnit() {
        val next = if (_uiState.value.angleUnit == AngleUnit.DEG) AngleUnit.RAD else AngleUnit.DEG
        store.saveAngleUnit(next)
        _uiState.update { state ->
            val updated = state.copy(angleUnit = next)
            recalculatePreview(updated)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        store.saveThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setDigitSystem(system: DigitSystem) {
        store.saveDigitSystem(system)
        _uiState.update { it.copy(digitSystem = system) }
    }

    fun setAngleUnit(unit: AngleUnit) {
        store.saveAngleUnit(unit)
        _uiState.update { state -> recalculatePreview(state.copy(angleUnit = unit)) }
    }

    fun setFixedDecimals(decimals: Int?) {
        store.saveFixedDecimals(decimals)
        _uiState.update { state ->
            val refreshedResult = if (state.justEvaluated && lastNumericResult != null) {
                NumberFormatter.formatValue(lastNumericResult!!, decimals)
            } else {
                state.resultText
            }
            recalculatePreview(state.copy(fixedDecimals = decimals, resultText = refreshedResult))
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        store.saveHapticsEnabled(enabled)
        _uiState.update { it.copy(hapticsEnabled = enabled) }
    }

    fun setHistorySheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showHistorySheet = visible) }
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = visible) }
    }

    // ---- Calculator Input ----

    fun onDigit(digit: String) {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            if (base.length >= MAX_EXPRESSION_LENGTH) return@update state
            // Avoid redundant leading zeros like "00" on an empty operand
            val currentToken = lastNumberSegment(base)
            val nextExpr = when {
                currentToken == "0" && digit == "0" -> base
                currentToken == "0" && digit != "0" -> base.dropLast(1) + digit
                else -> base + digit
            }
            recalculatePreview(
                state.copy(
                    expression = nextExpr,
                    previousExpression = if (state.justEvaluated) "" else state.previousExpression,
                    resultText = "",
                    error = null,
                    justEvaluated = false,
                )
            )
        }
    }

    fun onDecimalPoint() {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            val token = lastNumberSegment(base)
            if (token.contains('.')) return@update state
            val nextExpr = when {
                base.isEmpty() || isOperator(base.last()) || base.last() == '(' -> "${base}0."
                base.last() in charArrayOf(')', 'π', 'e', '%', '!', '²') -> "${base}×0."
                else -> "$base."
            }
            recalculatePreview(
                state.copy(
                    expression = nextExpr,
                    previousExpression = if (state.justEvaluated) "" else state.previousExpression,
                    resultText = "",
                    error = null,
                    justEvaluated = false,
                )
            )
        }
    }

    fun onOperator(op: String) {
        _uiState.update { state ->
            val startingExpr = when {
                state.error != null -> return@update state
                state.justEvaluated && lastNumericResult != null ->
                    NumberFormatter.formatValue(lastNumericResult!!).replace(",", "").replace("٬", "")
                else -> state.expression
            }
            if (startingExpr.isEmpty()) {
                return@update if (op == "−") {
                    state.copy(expression = "−", justEvaluated = false, error = null)
                } else {
                    state
                }
            }
            val last = startingExpr.last()
            val nextExpr = when {
                last == '(' && op == "−" -> "$startingExpr−"
                last == '(' -> startingExpr
                isOperator(last) && op == "−" && last != '−' && last != '+' -> "$startingExpr−"
                isOperator(last) -> {
                    // Replace trailing operator(s), e.g., ×− replaced with +
                    var trimmed = startingExpr
                    while (trimmed.isNotEmpty() && isOperator(trimmed.last())) {
                        trimmed = trimmed.dropLast(1)
                    }
                    if (trimmed.isEmpty()) {
                        if (op == "−") "−" else return@update state
                    } else {
                        trimmed + op
                    }
                }
                last == '.' -> startingExpr.dropLast(1) + op
                else -> startingExpr + op
            }
            recalculatePreview(
                state.copy(
                    expression = nextExpr,
                    previousExpression = "",
                    resultText = "",
                    error = null,
                    justEvaluated = false,
                )
            )
        }
    }

    fun onSmartParenthesis() {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            val openCount = base.count { it == '(' }
            val closeCount = base.count { it == ')' }
            val shouldClose = openCount > closeCount &&
                base.isNotEmpty() &&
                !isOperator(base.last()) &&
                base.last() != '(' &&
                base.last() != '√' &&
                base.last() != '∛'

            val nextExpr = if (shouldClose) {
                "$base)"
            } else {
                val needsImplicitMul = base.isNotEmpty() &&
                    (base.last().isDigit() || base.last() in charArrayOf(')', 'π', 'e', '%', '!', '²'))
                if (needsImplicitMul) "$base×(" else "$base("
            }
            recalculatePreview(
                state.copy(
                    expression = nextExpr,
                    previousExpression = if (state.justEvaluated) "" else state.previousExpression,
                    resultText = "",
                    error = null,
                    justEvaluated = false,
                )
            )
        }
    }

    fun onPercent() {
        _uiState.update { state ->
            val base = if (state.justEvaluated && lastNumericResult != null) {
                NumberFormatter.formatValue(lastNumericResult!!).replace(",", "")
            } else if (state.error != null) {
                return@update state
            } else {
                state.expression
            }
            if (base.isEmpty() || isOperator(base.last()) || base.last() == '(') return@update state
            val nextExpr = "$base%"
            recalculatePreview(
                state.copy(
                    expression = nextExpr,
                    resultText = "",
                    error = null,
                    justEvaluated = false,
                )
            )
        }
    }

    fun onConstant(symbol: String) {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            val needsMul = base.isNotEmpty() &&
                (base.last().isDigit() || base.last() in charArrayOf(')', 'π', 'e', '%', '!', '²'))
            val nextExpr = if (needsMul) "$base×$symbol" else "$base$symbol"
            recalculatePreview(
                state.copy(
                    expression = nextExpr,
                    previousExpression = if (state.justEvaluated) "" else state.previousExpression,
                    resultText = "",
                    error = null,
                    justEvaluated = false,
                )
            )
        }
    }

    fun onFunction(funcToken: String) {
        _uiState.update { state ->
            val base = if (state.justEvaluated || state.error != null) "" else state.expression
            val nextExpr = when (funcToken) {
                "x²" -> {
                    if (state.justEvaluated && lastNumericResult != null) {
                        val v = NumberFormatter.formatValue(lastNumericResult!!).replace(",", "")
                        "($v)²"
                    } else if (base.isEmpty() || isOperator(base.last()) || base.last() == '(') {
                        return@update state
                    } else {
                        "$base²"
                    }
                }
                "x³" -> {
                    if (state.justEvaluated && lastNumericResult != null) {
                        val v = NumberFormatter.formatValue(lastNumericResult!!).replace(",", "")
                        "($v)^3"
                    } else if (base.isEmpty() || isOperator(base.last()) || base.last() == '(') {
                        return@update state
                    } else {
                        "$base^3"
                    }
                }
                "1/x" -> {
                    if (state.justEvaluated && lastNumericResult != null) {
                        val v = NumberFormatter.formatValue(lastNumericResult!!).replace(",", "")
                        "1÷($v)"
                    } else if (base.isEmpty() || isOperator(base.last()) || base.last() == '(') {
                        "${base}1÷("
                    } else {
                        "1÷($base)"
                    }
                }
                "e^" -> {
                    val needsMul = base.isNotEmpty() &&
                        (base.last().isDigit() || base.last() in charArrayOf(')', 'π', 'e', '%', '!', '²'))
                    if (needsMul) "${base}×e^(" else "${base}e^("
                }
                "10^" -> {
                    val needsMul = base.isNotEmpty() &&
                        (base.last().isDigit() || base.last() in charArrayOf(')', 'π', 'e', '%', '!', '²'))
                    if (needsMul) "${base}×10^(" else "${base}10^("
                }
                "!" -> {
                    if (state.justEvaluated && lastNumericResult != null) {
                        val v = NumberFormatter.formatValue(lastNumericResult!!).replace(",", "")
                        "$v!"
                    } else if (base.isEmpty() || isOperator(base.last()) || base.last() == '(') {
                        return@update state
                    } else {
                        "$base!"
                    }
                }
                "√", "∛" -> {
                    val needsMul = base.isNotEmpty() &&
                        (base.last().isDigit() || base.last() in charArrayOf(')', 'π', 'e', '%', '!', '²'))
                    if (needsMul) "$base×$funcToken(" else "$base$funcToken("
                }
                "^" -> {
                    if (state.justEvaluated && lastNumericResult != null) {
                        val v = NumberFormatter.formatValue(lastNumericResult!!).replace(",", "")
                        "$v^"
                    } else if (base.isEmpty() || isOperator(base.last()) || base.last() == '(') {
                        return@update state
                    } else {
                        "$base^"
                    }
                }
                else -> {
                    // trig, log, ln, abs
                    val needsMul = base.isNotEmpty() &&
                        (base.last().isDigit() || base.last() in charArrayOf(')', 'π', 'e', '%', '!', '²'))
                    if (needsMul) "$base×$funcToken(" else "$base$funcToken("
                }
            }
            recalculatePreview(
                state.copy(
                    expression = nextExpr,
                    previousExpression = if (state.justEvaluated) "" else state.previousExpression,
                    resultText = "",
                    error = null,
                    justEvaluated = false,
                )
            )
        }
    }

    fun onClearAll() {
        lastNumericResult = null
        _uiState.update {
            it.copy(
                expression = "",
                previousExpression = "",
                resultText = "",
                livePreview = "",
                error = null,
                justEvaluated = false,
            )
        }
    }

    fun onBackspace() {
        _uiState.update { state ->
            if (state.error != null) {
                return@update state.copy(error = null, resultText = "")
            }
            if (state.expression.isEmpty()) return@update state

            // Remove known multi-character function tokens as a single unit
            val tokens = listOf("sin⁻¹(", "cos⁻¹(", "tan⁻¹(", "sin(", "cos(", "tan(", "log(", "ln(", "abs(", "√(", "∛(")
            val matchedToken = tokens.firstOrNull { state.expression.endsWith(it) }
            val nextExpr = if (matchedToken != null) {
                state.expression.dropLast(matchedToken.length)
            } else {
                state.expression.dropLast(1)
            }
            recalculatePreview(
                state.copy(
                    expression = nextExpr,
                    previousExpression = if (state.justEvaluated) "" else state.previousExpression,
                    resultText = "",
                    error = null,
                    justEvaluated = false,
                )
            )
        }
    }

    fun onEquals() {
        val state = _uiState.value
        val raw = state.expression
        if (raw.isBlank()) return

        // Auto-close unmatched parentheses on equals
        val openCount = raw.count { it == '(' }
        val closeCount = raw.count { it == ')' }
        val balanced = if (openCount > closeCount) raw + ")".repeat(openCount - closeCount) else raw

        when (val eval = ExpressionEvaluator.evaluate(balanced, state.angleUnit)) {
            is EvalResult.Success -> {
                val formatted = NumberFormatter.formatValue(eval.value, state.fixedDecimals)
                lastNumericResult = eval.value

                val newItem = CalculationHistoryItem(
                    id = System.currentTimeMillis(),
                    expression = balanced,
                    result = formatted,
                    timestampMillis = System.currentTimeMillis(),
                )
                val updatedHistory = if (state.history.firstOrNull()?.expression == balanced &&
                    state.history.firstOrNull()?.result == formatted
                ) {
                    state.history
                } else {
                    (listOf(newItem) + state.history).take(CalculatorStore.MAX_HISTORY_ITEMS)
                }
                store.saveHistory(updatedHistory)

                _uiState.update {
                    it.copy(
                        expression = balanced,
                        previousExpression = balanced,
                        resultText = formatted,
                        livePreview = "",
                        error = null,
                        justEvaluated = true,
                        history = updatedHistory,
                    )
                }
            }
            is EvalResult.Error -> {
                _uiState.update {
                    it.copy(
                        error = eval.reason,
                        livePreview = "",
                        resultText = "",
                        justEvaluated = false,
                    )
                }
            }
        }
    }

    // ---- Memory Controls ----

    fun onMemoryClear() {
        _uiState.update { it.copy(memoryValue = 0.0, hasMemory = false) }
        _feedback.tryEmit(UiFeedback.Message(R.string.memory_cleared))
    }

    fun onMemoryRecall() {
        val state = _uiState.value
        if (!state.hasMemory) return
        val memText = NumberFormatter.formatValue(state.memoryValue).replace(",", "")
        _uiState.update { current ->
            val base = if (current.justEvaluated || current.error != null) "" else current.expression
            val needsMul = base.isNotEmpty() &&
                (base.last().isDigit() || base.last() in charArrayOf(')', 'π', 'e', '%', '!', '²'))
            val nextExpr = if (needsMul) "$base×$memText" else "$base$memText"
            recalculatePreview(
                current.copy(
                    expression = nextExpr,
                    error = null,
                    resultText = "",
                    justEvaluated = false,
                )
            )
        }
    }

    fun onMemoryAddOrSubtract(add: Boolean) {
        val currentVal = resolveCurrentValue() ?: return
        _uiState.update { state ->
            val updated = if (add) state.memoryValue + currentVal else state.memoryValue - currentVal
            state.copy(memoryValue = updated, hasMemory = abs(updated) > 1e-13)
        }
        _feedback.tryEmit(UiFeedback.Message(R.string.memory_saved))
    }

    private fun resolveCurrentValue(): Double? {
        val state = _uiState.value
        if (state.justEvaluated && lastNumericResult != null) return lastNumericResult
        return ExpressionEvaluator.evaluatePreview(state.expression, state.angleUnit)
    }

    // ---- History ----

    fun recallHistoryItem(item: CalculationHistoryItem, useExpression: Boolean) {
        val canonicalResult = NumberFormatter.normalizeToCanonical(item.result)
        lastNumericResult = canonicalResult.toDoubleOrNull()
        _uiState.update { state ->
            val nextExpr = if (useExpression) item.expression else canonicalResult.replace("-", "−")
            recalculatePreview(
                state.copy(
                    mode = AppMode.CALCULATOR,
                    expression = nextExpr,
                    previousExpression = if (useExpression) "" else item.expression,
                    resultText = if (useExpression) "" else item.result,
                    error = null,
                    justEvaluated = !useExpression,
                    showHistorySheet = false,
                )
            )
        }
        _feedback.tryEmit(UiFeedback.Message(R.string.history_recalled))
    }

    fun deleteHistoryItem(id: Long) {
        _uiState.update { state ->
            val updated = state.history.filterNot { it.id == id }
            store.saveHistory(updated)
            state.copy(history = updated)
        }
    }

    fun clearHistory() {
        store.saveHistory(emptyList())
        _uiState.update { it.copy(history = emptyList()) }
        _feedback.tryEmit(UiFeedback.Message(R.string.history_cleared))
    }

    fun copyActiveResult() {
        val state = _uiState.value
        val raw = when {
            state.resultText.isNotEmpty() -> state.resultText
            state.livePreview.isNotEmpty() -> state.livePreview
            state.expression.isNotEmpty() -> state.expression
            else -> return
        }
        val localized = NumberFormatter.localizeDigits(raw, state.digitSystem)
        _feedback.tryEmit(UiFeedback.CopyText(localized))
        _feedback.tryEmit(UiFeedback.Message(R.string.copied_to_clipboard))
    }

    // ---- Unit Converter ----

    fun setConverterCategory(category: ConverterCategory) {
        val units = UnitConverter.unitsByCategory.getValue(category)
        val from = if (category == ConverterCategory.LENGTH) units[1] else units[0]
        val to = if (category == ConverterCategory.LENGTH) units[0] else units.getOrElse(1) { units[0] }
        _uiState.update { state ->
            val inputVal = state.converter.inputText.toDoubleOrNull() ?: 1.0
            val out = UnitConverter.convert(category, inputVal, from, to)
            state.copy(
                converter = ConverterUiState(
                    category = category,
                    fromUnit = from,
                    toUnit = to,
                    inputText = if (state.converter.inputText.isEmpty()) "1" else state.converter.inputText,
                    outputValue = out,
                )
            )
        }
    }

    fun setConverterFromUnit(unit: UnitDef) {
        _uiState.update { state ->
            val c = state.converter
            val valNum = c.inputText.toDoubleOrNull() ?: 0.0
            val out = UnitConverter.convert(c.category, valNum, unit, c.toUnit)
            state.copy(converter = c.copy(fromUnit = unit, outputValue = out))
        }
    }

    fun setConverterToUnit(unit: UnitDef) {
        _uiState.update { state ->
            val c = state.converter
            val valNum = c.inputText.toDoubleOrNull() ?: 0.0
            val out = UnitConverter.convert(c.category, valNum, c.fromUnit, unit)
            state.copy(converter = c.copy(toUnit = unit, outputValue = out))
        }
    }

    fun swapConverterUnits() {
        _uiState.update { state ->
            val c = state.converter
            val newFrom = c.toUnit
            val newTo = c.fromUnit
            val valNum = c.inputText.toDoubleOrNull() ?: 0.0
            val out = UnitConverter.convert(c.category, valNum, newFrom, newTo)
            state.copy(converter = c.copy(fromUnit = newFrom, toUnit = newTo, outputValue = out))
        }
    }

    fun onConverterKey(key: String) {
        _uiState.update { state ->
            val c = state.converter
            val updatedText = when (key) {
                "C" -> "0"
                "⌫" -> if (c.inputText.length <= 1 || c.inputText == "-") "0" else c.inputText.dropLast(1)
                "±" -> when {
                    c.inputText == "0" -> "0"
                    c.inputText.startsWith("-") -> c.inputText.drop(1)
                    else -> "-${c.inputText}"
                }
                "." -> if (c.inputText.contains('.')) c.inputText else "${c.inputText}."
                "00" -> if (c.inputText == "0" || c.inputText.length >= 13) c.inputText else "${c.inputText}00"
                else -> {
                    when {
                        c.inputText == "0" -> key
                        c.inputText == "-0" -> "-$key"
                        c.inputText.length >= 14 -> c.inputText
                        else -> c.inputText + key
                    }
                }
            }
            val parsed = updatedText.toDoubleOrNull() ?: 0.0
            val out = UnitConverter.convert(c.category, parsed, c.fromUnit, c.toUnit)
            state.copy(converter = c.copy(inputText = updatedText, outputValue = out))
        }
    }

    fun copyConverterResult() {
        val state = _uiState.value
        val formatted = NumberFormatter.formatCompactConverterValue(state.converter.outputValue)
        val localized = NumberFormatter.localizeDigits(formatted, state.digitSystem)
        _feedback.tryEmit(UiFeedback.CopyText("$localized ${state.converter.toUnit.symbol}"))
        _feedback.tryEmit(UiFeedback.Message(R.string.copied_to_clipboard))
    }

    // ---- Helpers ----

    private fun recalculatePreview(state: HesabaUiState): HesabaUiState {
        if (state.expression.isBlank() || state.justEvaluated) {
            return state.copy(livePreview = "")
        }
        val previewVal = ExpressionEvaluator.evaluatePreview(state.expression, state.angleUnit)
        if (previewVal == null) {
            return state.copy(livePreview = "")
        }
        val formatted = NumberFormatter.formatValue(previewVal, state.fixedDecimals)
        val plainInput = state.expression.replace("−", "-")
        val isTrivial = formatted.replace(",", "").replace("−", "-") == plainInput
        return state.copy(livePreview = if (isTrivial) "" else formatted)
    }

    private fun isOperator(ch: Char): Boolean = ch in charArrayOf('+', '−', '-', '×', '÷', '*', '/', '^')

    private fun lastNumberSegment(expr: String): String {
        var idx = expr.length - 1
        while (idx >= 0 && (expr[idx].isDigit() || expr[idx] == '.')) {
            idx--
        }
        return expr.substring(idx + 1)
    }

    companion object {
        private const val MAX_EXPRESSION_LENGTH = 80
    }
}
