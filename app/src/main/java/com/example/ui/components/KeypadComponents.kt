package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AngleUnit
import com.example.core.DigitSystem
import com.example.core.NumberFormatter
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.LocalHesabaPalette
import com.example.ui.theme.SpaceGroteskFontFamily

enum class KeyStyle {
    NUMBER,
    OPERATOR,
    UTILITY,
    CLEAR,
    EQUALS,
    SCIENTIFIC,
    SCIENTIFIC_ACTIVE,
}

@Composable
fun CalculatorKey(
    label: String,
    style: KeyStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 26.sp,
    fontWeight: FontWeight = FontWeight.Medium,
    useArabicFont: Boolean = false,
    hapticsEnabled: Boolean = true,
    testTag: String? = null,
    contentDescription: String? = null,
    icon: @Composable (() -> Unit)? = null,
) {
    val palette = LocalHesabaPalette.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "key_scale",
    )

    val containerColor = when (style) {
        KeyStyle.NUMBER -> palette.numberKeyBg
        KeyStyle.OPERATOR -> palette.operatorKeyBg
        KeyStyle.UTILITY -> palette.utilityKeyBg
        KeyStyle.CLEAR -> palette.clearKeyBg
        KeyStyle.EQUALS -> palette.equalsKeyBg
        KeyStyle.SCIENTIFIC -> palette.scientificKeyBg
        KeyStyle.SCIENTIFIC_ACTIVE -> palette.scientificActiveBg
    }

    val contentColor = when (style) {
        KeyStyle.NUMBER -> palette.numberKeyText
        KeyStyle.OPERATOR -> palette.operatorKeyText
        KeyStyle.UTILITY -> palette.utilityKeyText
        KeyStyle.CLEAR -> palette.clearKeyText
        KeyStyle.EQUALS -> palette.equalsKeyText
        KeyStyle.SCIENTIFIC -> palette.scientificKeyText
        KeyStyle.SCIENTIFIC_ACTIVE -> palette.scientificActiveText
    }

    val animatedBg by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(160),
        label = "key_bg",
    )

    val shape = when (style) {
        KeyStyle.SCIENTIFIC, KeyStyle.SCIENTIFIC_ACTIVE -> RoundedCornerShape(14.dp)
        KeyStyle.EQUALS -> RoundedCornerShape(24.dp)
        else -> RoundedCornerShape(20.dp)
    }

    val border = if (style == KeyStyle.NUMBER) {
        BorderStroke(1.dp, palette.numberKeyBorder)
    } else {
        null
    }

    val elevation = when (style) {
        KeyStyle.NUMBER -> if (palette.isDark) 0.dp else 1.dp
        KeyStyle.EQUALS -> if (palette.isDark) 2.dp else 3.dp
        else -> 0.dp
    }

    Surface(
        onClick = {
            if (hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        },
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = animatedBg,
        contentColor = contentColor,
        border = border,
        tonalElevation = elevation,
        shadowElevation = elevation,
        interactionSource = interactionSource,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                icon()
            } else {
                Text(
                    text = label,
                    fontFamily = if (useArabicFont) CairoFontFamily else SpaceGroteskFontFamily,
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    maxLines = 1,
                    color = contentColor,
                )
            }
        }
    }
}

@Composable
fun ScientificKeypad(
    isSecondFunction: Boolean,
    angleUnit: AngleUnit,
    hasMemory: Boolean,
    hapticsEnabled: Boolean,
    onToggleSecond: () -> Unit,
    onToggleAngle: () -> Unit,
    onFunction: (String) -> Unit,
    onConstant: (String) -> Unit,
    onMemoryClear: () -> Unit,
    onMemoryRecall: () -> Unit,
    onMemoryAdd: () -> Unit,
    onMemorySubtract: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = 6.dp
    val rowHeight = 48.dp

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            // Memory row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MemoryChip(
                    label = "MC",
                    enabled = hasMemory,
                    hapticsEnabled = hapticsEnabled,
                    onClick = onMemoryClear,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_mc",
                )
                MemoryChip(
                    label = "MR",
                    enabled = hasMemory,
                    hapticsEnabled = hapticsEnabled,
                    onClick = onMemoryRecall,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_mr",
                )
                MemoryChip(
                    label = "M+",
                    enabled = true,
                    hapticsEnabled = hapticsEnabled,
                    onClick = onMemoryAdd,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_m_plus",
                )
                MemoryChip(
                    label = "M−",
                    enabled = true,
                    hapticsEnabled = hapticsEnabled,
                    onClick = onMemorySubtract,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_m_minus",
                )
            }

            // Row 1: 2nd, DEG/RAD, sin, cos, tan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalculatorKey(
                    label = "2nd",
                    style = if (isSecondFunction) KeyStyle.SCIENTIFIC_ACTIVE else KeyStyle.SCIENTIFIC,
                    onClick = onToggleSecond,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_2nd",
                )
                CalculatorKey(
                    label = if (angleUnit == AngleUnit.DEG) "DEG" else "RAD",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = onToggleAngle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_angle",
                )
                CalculatorKey(
                    label = if (isSecondFunction) "sin⁻¹" else "sin",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onFunction(if (isSecondFunction) "sin⁻¹" else "sin") },
                    fontSize = 15.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_sin",
                )
                CalculatorKey(
                    label = if (isSecondFunction) "cos⁻¹" else "cos",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onFunction(if (isSecondFunction) "cos⁻¹" else "cos") },
                    fontSize = 15.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_cos",
                )
                CalculatorKey(
                    label = if (isSecondFunction) "tan⁻¹" else "tan",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onFunction(if (isSecondFunction) "tan⁻¹" else "tan") },
                    fontSize = 15.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_tan",
                )
            }

            // Row 2: x², √, ^, ln, log
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalculatorKey(
                    label = if (isSecondFunction) "x³" else "x²",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onFunction(if (isSecondFunction) "x³" else "x²") },
                    fontSize = 15.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_pow2",
                )
                CalculatorKey(
                    label = if (isSecondFunction) "∛" else "√",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onFunction(if (isSecondFunction) "∛" else "√") },
                    fontSize = 18.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_sqrt",
                )
                CalculatorKey(
                    label = "xʸ",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onFunction("^") },
                    fontSize = 15.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_pow",
                )
                CalculatorKey(
                    label = if (isSecondFunction) "eˣ" else "ln",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onFunction(if (isSecondFunction) "e^" else "ln") },
                    fontSize = 15.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_ln",
                )
                CalculatorKey(
                    label = if (isSecondFunction) "10ˣ" else "log",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onFunction(if (isSecondFunction) "10^" else "log") },
                    fontSize = 15.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_log",
                )
            }

            // Row 3: π, e, !, 1/x, |x|
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalculatorKey(
                    label = "π",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onConstant("π") },
                    fontSize = 18.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_pi",
                )
                CalculatorKey(
                    label = "e",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onConstant("e") },
                    fontSize = 17.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_e",
                )
                CalculatorKey(
                    label = "n!",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onFunction("!") },
                    fontSize = 15.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_fact",
                )
                CalculatorKey(
                    label = "1/x",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onFunction("1/x") },
                    fontSize = 14.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_inv",
                )
                CalculatorKey(
                    label = "|x|",
                    style = KeyStyle.SCIENTIFIC,
                    onClick = { onFunction("abs") },
                    fontSize = 15.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTag = "btn_abs",
                )
            }
        }
    }
}

@Composable
private fun MemoryChip(
    label: String,
    enabled: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    val haptics = LocalHapticFeedback.current
    val bgColor = if (enabled) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    } else {
        Color.Transparent
    }
    val txtColor = if (enabled) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    }

    Surface(
        onClick = {
            if (hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .fillMaxHeight()
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (enabled) 0.7f else 0.35f),
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = txtColor,
            )
        }
    }
}

@Composable
fun BasicKeypad(
    digitSystem: DigitSystem,
    hapticsEnabled: Boolean,
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (String) -> Unit,
    onParenthesis: () -> Unit,
    onPercent: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = 10.dp
    val useArabicFont = digitSystem == DigitSystem.ARABIC_INDIC
    val decimalLabel = if (useArabicFont) "٫" else "."
    val loc = { d: String -> NumberFormatter.localizeDigits(d, digitSystem) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            // Row 1: AC, (), %, ÷
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalculatorKey(
                    label = "AC",
                    style = KeyStyle.CLEAR,
                    onClick = onClear,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTag = "btn_clear",
                    contentDescription = stringResource(R.string.cd_clear_all),
                )
                CalculatorKey(
                    label = "( )",
                    style = KeyStyle.UTILITY,
                    onClick = onParenthesis,
                    fontSize = 22.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTag = "btn_paren",
                )
                CalculatorKey(
                    label = "%",
                    style = KeyStyle.UTILITY,
                    onClick = onPercent,
                    fontSize = 24.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTag = "btn_percent",
                )
                CalculatorKey(
                    label = "÷",
                    style = KeyStyle.OPERATOR,
                    onClick = { onOperator("÷") },
                    fontSize = 32.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTag = "btn_div",
                )
            }

            // Row 2: 7, 8, 9, ×
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                listOf("7", "8", "9").forEach { d ->
                    CalculatorKey(
                        label = loc(d),
                        style = KeyStyle.NUMBER,
                        onClick = { onDigit(d) },
                        fontSize = 28.sp,
                        useArabicFont = useArabicFont,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        testTag = "btn_$d",
                    )
                }
                CalculatorKey(
                    label = "×",
                    style = KeyStyle.OPERATOR,
                    onClick = { onOperator("×") },
                    fontSize = 30.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTag = "btn_mul",
                )
            }

            // Row 3: 4, 5, 6, −
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                listOf("4", "5", "6").forEach { d ->
                    CalculatorKey(
                        label = loc(d),
                        style = KeyStyle.NUMBER,
                        onClick = { onDigit(d) },
                        fontSize = 28.sp,
                        useArabicFont = useArabicFont,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        testTag = "btn_$d",
                    )
                }
                CalculatorKey(
                    label = "−",
                    style = KeyStyle.OPERATOR,
                    onClick = { onOperator("−") },
                    fontSize = 32.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTag = "btn_sub",
                )
            }

            // Row 4: 1, 2, 3, +
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                listOf("1", "2", "3").forEach { d ->
                    CalculatorKey(
                        label = loc(d),
                        style = KeyStyle.NUMBER,
                        onClick = { onDigit(d) },
                        fontSize = 28.sp,
                        useArabicFont = useArabicFont,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        testTag = "btn_$d",
                    )
                }
                CalculatorKey(
                    label = "+",
                    style = KeyStyle.OPERATOR,
                    onClick = { onOperator("+") },
                    fontSize = 30.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTag = "btn_add",
                )
            }

            // Row 5: 0, ., ⌫, =
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalculatorKey(
                    label = loc("0"),
                    style = KeyStyle.NUMBER,
                    onClick = { onDigit("0") },
                    fontSize = 28.sp,
                    useArabicFont = useArabicFont,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTag = "btn_0",
                )
                CalculatorKey(
                    label = decimalLabel,
                    style = KeyStyle.NUMBER,
                    onClick = onDecimal,
                    fontSize = 30.sp,
                    useArabicFont = useArabicFont,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTag = "btn_dot",
                )
                CalculatorKey(
                    label = "",
                    style = KeyStyle.UTILITY,
                    onClick = onBackspace,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTag = "btn_backspace",
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = stringResource(R.string.cd_backspace),
                            modifier = Modifier.size(24.dp),
                        )
                    },
                )
                CalculatorKey(
                    label = "=",
                    style = KeyStyle.EQUALS,
                    onClick = onEquals,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.SemiBold,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    testTag = "btn_equals",
                )
            }
        }
    }
}
