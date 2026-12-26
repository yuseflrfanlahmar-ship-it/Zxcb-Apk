package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ConverterCategory
import com.example.core.DigitSystem
import com.example.core.NumberFormatter
import com.example.core.UnitConverter
import com.example.core.UnitDef
import com.example.ui.ConverterUiState
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.LocalHesabaPalette
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun ConverterView(
    state: ConverterUiState,
    digitSystem: DigitSystem,
    hapticsEnabled: Boolean,
    onCategorySelect: (ConverterCategory) -> Unit,
    onFromUnitSelect: (UnitDef) -> Unit,
    onToUnitSelect: (UnitDef) -> Unit,
    onSwapUnits: () -> Unit,
    onKeyPress: (String) -> Unit,
    onCopyResult: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalHesabaPalette.current
    val units = UnitConverter.unitsByCategory.getValue(state.category)
    val useArabicFont = digitSystem == DigitSystem.ARABIC_INDIC
    val numberFont = if (useArabicFont) CairoFontFamily else SpaceGroteskFontFamily
    var swapAngle by remember { mutableFloatStateOf(0f) }
    val animatedRotation by animateFloatAsState(
        targetValue = swapAngle,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "swap_rotation",
    )

    val formattedInput = NumberFormatter.formatExpressionForDisplay(
        expression = state.inputText.replace("-", "−"),
        digitSystem = digitSystem,
    )
    val formattedOutput = NumberFormatter.localizeDigits(
        NumberFormatter.formatCompactConverterValue(state.outputValue),
        digitSystem,
    )
    val ratioHint = NumberFormatter.localizeDigits(
        UnitConverter.ratioHint(state.category, state.fromUnit, state.toUnit),
        digitSystem,
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Category chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ConverterCategory.entries.forEach { cat ->
                val selected = cat == state.category
                FilterChip(
                    selected = selected,
                    onClick = { onCategorySelect(cat) },
                    label = {
                        Text(
                            text = stringResource(cat.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = palette.displayBackground,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = palette.displayBorder,
                        selectedBorderColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("converter_cat_${cat.name.lowercase()}"),
                )
            }
        }

        // Stacked unit cards with overlapping swap button
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ConverterUnitCard(
                    label = stringResource(R.string.converter_from),
                    selectedUnit = state.fromUnit,
                    allUnits = units,
                    valueText = formattedInput,
                    numberFont = numberFont,
                    isPrimary = true,
                    onUnitSelect = onFromUnitSelect,
                    trailingAction = null,
                )
                ConverterUnitCard(
                    label = stringResource(R.string.converter_to),
                    selectedUnit = state.toUnit,
                    allUnits = units,
                    valueText = formattedOutput,
                    numberFont = numberFont,
                    isPrimary = false,
                    onUnitSelect = onToUnitSelect,
                    trailingAction = {
                        IconButton(
                            onClick = onCopyResult,
                            modifier = Modifier.testTag("btn_converter_copy"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_result),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    },
                )
            }

            // Overlapping swap button
            Surface(
                onClick = {
                    swapAngle += 180f
                    onSwapUnits()
                },
                shape = CircleShape,
                color = palette.equalsKeyBg,
                contentColor = palette.equalsKeyText,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("btn_converter_swap"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = stringResource(R.string.cd_swap_units),
                        modifier = Modifier
                            .size(24.dp)
                            .rotate(animatedRotation),
                    )
                }
            }
        }

        // Ratio badge
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = ratioHint,
                    style = TextStyle(
                        fontFamily = numberFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Converter numeric keypad
        ConverterKeypad(
            digitSystem = digitSystem,
            hapticsEnabled = hapticsEnabled,
            onKeyPress = onKeyPress,
            onCopy = onCopyResult,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 12.dp),
        )
    }
}

@Composable
private fun ConverterUnitCard(
    label: String,
    selectedUnit: UnitDef,
    allUnits: List<UnitDef>,
    valueText: String,
    numberFont: androidx.compose.ui.text.font.FontFamily,
    isPrimary: Boolean,
    onUnitSelect: (UnitDef) -> Unit,
    trailingAction: (@Composable () -> Unit)?,
) {
    val palette = LocalHesabaPalette.current
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = if (isPrimary) palette.numberKeyBg else palette.displayBackground,
        border = BorderStroke(
            width = if (isPrimary) 1.5.dp else 1.dp,
            color = if (isPrimary) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else palette.displayBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    Surface(
                        onClick = { menuExpanded = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "${selectedUnit.labelAr} (${selectedUnit.symbol})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        allUnits.forEach { unit ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${unit.labelAr}  (${unit.symbol})",
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onUnitSelect(unit)
                                },
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (trailingAction != null) {
                        trailingAction()
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = valueText,
                    style = TextStyle(
                        fontFamily = numberFont,
                        fontSize = if (valueText.length > 13) 26.sp else 34.sp,
                        fontWeight = if (isPrimary) FontWeight.Medium else FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                        color = if (isPrimary) palette.resultText else palette.previewText,
                    ),
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                )
            }
        }
    }
}

@Composable
private fun ConverterKeypad(
    digitSystem: DigitSystem,
    hapticsEnabled: Boolean,
    onKeyPress: (String) -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gap = 10.dp
    val useArabicFont = digitSystem == DigitSystem.ARABIC_INDIC
    val loc = { s: String -> NumberFormatter.localizeDigits(s, digitSystem) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                listOf("7", "8", "9").forEach { d ->
                    CalculatorKey(
                        label = loc(d),
                        style = KeyStyle.NUMBER,
                        onClick = { onKeyPress(d) },
                        fontSize = 27.sp,
                        useArabicFont = useArabicFont,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                CalculatorKey(
                    label = "",
                    style = KeyStyle.UTILITY,
                    onClick = { onKeyPress("⌫") },
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = stringResource(R.string.cd_backspace),
                            modifier = Modifier.size(24.dp),
                        )
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                listOf("4", "5", "6").forEach { d ->
                    CalculatorKey(
                        label = loc(d),
                        style = KeyStyle.NUMBER,
                        onClick = { onKeyPress(d) },
                        fontSize = 27.sp,
                        useArabicFont = useArabicFont,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                CalculatorKey(
                    label = "C",
                    style = KeyStyle.CLEAR,
                    onClick = { onKeyPress("C") },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                listOf("1", "2", "3").forEach { d ->
                    CalculatorKey(
                        label = loc(d),
                        style = KeyStyle.NUMBER,
                        onClick = { onKeyPress(d) },
                        fontSize = 27.sp,
                        useArabicFont = useArabicFont,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                CalculatorKey(
                    label = "±",
                    style = KeyStyle.OPERATOR,
                    onClick = { onKeyPress("±") },
                    fontSize = 28.sp,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                CalculatorKey(
                    label = loc("00"),
                    style = KeyStyle.NUMBER,
                    onClick = { onKeyPress("00") },
                    fontSize = 24.sp,
                    useArabicFont = useArabicFont,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                CalculatorKey(
                    label = loc("0"),
                    style = KeyStyle.NUMBER,
                    onClick = { onKeyPress("0") },
                    fontSize = 27.sp,
                    useArabicFont = useArabicFont,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                CalculatorKey(
                    label = if (useArabicFont) "٫" else ".",
                    style = KeyStyle.NUMBER,
                    onClick = { onKeyPress(".") },
                    fontSize = 28.sp,
                    useArabicFont = useArabicFont,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                CalculatorKey(
                    label = "",
                    style = KeyStyle.EQUALS,
                    onClick = onCopy,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_result),
                            modifier = Modifier.size(22.dp),
                        )
                    },
                )
            }
        }
    }
}
