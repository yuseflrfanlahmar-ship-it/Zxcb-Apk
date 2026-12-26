package com.example.core

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight local storage for calculator preferences and recent history using SharedPreferences.
 */
class CalculatorStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("hesaba_prefs", Context.MODE_PRIVATE)

    fun loadThemeMode(): ThemeMode =
        prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun loadDigitSystem(): DigitSystem =
        prefs.getString(KEY_DIGITS, DigitSystem.WESTERN.name)
            ?.let { runCatching { DigitSystem.valueOf(it) }.getOrNull() }
            ?: DigitSystem.WESTERN

    fun saveDigitSystem(system: DigitSystem) {
        prefs.edit().putString(KEY_DIGITS, system.name).apply()
    }

    fun loadAngleUnit(): AngleUnit =
        prefs.getString(KEY_ANGLE, AngleUnit.DEG.name)
            ?.let { runCatching { AngleUnit.valueOf(it) }.getOrNull() }
            ?: AngleUnit.DEG

    fun saveAngleUnit(unit: AngleUnit) {
        prefs.edit().putString(KEY_ANGLE, unit.name).apply()
    }

    fun loadHapticsEnabled(): Boolean = prefs.getBoolean(KEY_HAPTICS, true)

    fun saveHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
    }

    fun loadFixedDecimals(): Int? {
        val value = prefs.getInt(KEY_DECIMALS, -1)
        return if (value < 0) null else value
    }

    fun saveFixedDecimals(decimals: Int?) {
        prefs.edit().putInt(KEY_DECIMALS, decimals ?: -1).apply()
    }

    fun loadHistory(): List<CalculationHistoryItem> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        CalculationHistoryItem(
                            id = obj.getLong("id"),
                            expression = obj.getString("expression"),
                            result = obj.getString("result"),
                            timestampMillis = obj.getLong("timestamp"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(items: List<CalculationHistoryItem>) {
        val array = JSONArray()
        items.take(MAX_HISTORY_ITEMS).forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("expression", item.expression)
                    put("result", item.result)
                    put("timestamp", item.timestampMillis)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_DIGITS = "digit_system"
        private const val KEY_ANGLE = "angle_unit"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_DECIMALS = "fixed_decimals"
        private const val KEY_HISTORY = "calculation_history"
        const val MAX_HISTORY_ITEMS = 60
    }
}
