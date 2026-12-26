package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class HesabaPalette(
    val isDark: Boolean,
    val displayBackground: Color,
    val displayBorder: Color,
    val numberKeyBg: Color,
    val numberKeyText: Color,
    val numberKeyBorder: Color,
    val operatorKeyBg: Color,
    val operatorKeyText: Color,
    val utilityKeyBg: Color,
    val utilityKeyText: Color,
    val clearKeyBg: Color,
    val clearKeyText: Color,
    val equalsKeyBg: Color,
    val equalsKeyText: Color,
    val scientificKeyBg: Color,
    val scientificKeyText: Color,
    val scientificActiveBg: Color,
    val scientificActiveText: Color,
    val expressionText: Color,
    val resultText: Color,
    val previewText: Color,
    val errorText: Color,
    val sheetBackground: Color,
)

private val LightPalette = HesabaPalette(
    isDark = false,
    displayBackground = CeramicSurface,
    displayBorder = CeramicBorder,
    numberKeyBg = CeramicCard,
    numberKeyText = InkPrimary,
    numberKeyBorder = CeramicBorder.copy(alpha = 0.7f),
    operatorKeyBg = TealPrimaryLight,
    operatorKeyText = Color.White,
    utilityKeyBg = UtilityKeyLight,
    utilityKeyText = UtilityKeyTextLight,
    clearKeyBg = ClearKeyBgLight,
    clearKeyText = ClearKeyTextLight,
    equalsKeyBg = TerracottaAccent,
    equalsKeyText = Color.White,
    scientificKeyBg = ScientificKeyLight,
    scientificKeyText = ScientificKeyTextLight,
    scientificActiveBg = TealPrimaryLight,
    scientificActiveText = Color.White,
    expressionText = InkSecondary,
    resultText = InkPrimary,
    previewText = TealPrimaryLight.copy(alpha = 0.85f),
    errorText = ErrorLight,
    sheetBackground = CeramicBackground,
)

private val DarkPalette = HesabaPalette(
    isDark = true,
    displayBackground = ObsidianSurface,
    displayBorder = ObsidianBorder,
    numberKeyBg = ObsidianCard,
    numberKeyText = ChalkPrimary,
    numberKeyBorder = ObsidianBorder.copy(alpha = 0.55f),
    operatorKeyBg = TealContainerDark,
    operatorKeyText = TealPrimaryDark,
    utilityKeyBg = UtilityKeyDark,
    utilityKeyText = UtilityKeyTextDark,
    clearKeyBg = ClearKeyBgDark,
    clearKeyText = ClearKeyTextDark,
    equalsKeyBg = TerracottaDark,
    equalsKeyText = Color.White,
    scientificKeyBg = ScientificKeyDark,
    scientificKeyText = ScientificKeyTextDark,
    scientificActiveBg = TealPrimaryDark,
    scientificActiveText = ObsidianBackground,
    expressionText = ChalkSecondary,
    resultText = ChalkPrimary,
    previewText = TealPrimaryDark.copy(alpha = 0.88f),
    errorText = ErrorDark,
    sheetBackground = ObsidianBackground,
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = OnTealContainerLight,
    secondary = TerracottaAccent,
    onSecondary = Color.White,
    secondaryContainer = TerracottaContainerLight,
    onSecondaryContainer = ClearKeyTextLight,
    background = CeramicBackground,
    onBackground = InkPrimary,
    surface = CeramicSurface,
    onSurface = InkPrimary,
    surfaceVariant = CeramicSurfaceHigh,
    onSurfaceVariant = InkSecondary,
    outline = CeramicBorder,
    outlineVariant = CeramicBorder.copy(alpha = 0.6f),
    error = ErrorLight,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = ObsidianBackground,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = OnTealContainerDark,
    secondary = TerracottaDark,
    onSecondary = Color.White,
    secondaryContainer = ClearKeyBgDark,
    onSecondaryContainer = ClearKeyTextDark,
    background = ObsidianBackground,
    onBackground = ChalkPrimary,
    surface = ObsidianSurface,
    onSurface = ChalkPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ChalkSecondary,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder.copy(alpha = 0.6f),
    error = ErrorDark,
    onError = ObsidianBackground,
)

private val HesabaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val LocalHesabaPalette = staticCompositionLocalOf { LightPalette }

@Composable
fun HesabaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val palette = if (darkTheme) DarkPalette else LightPalette

    CompositionLocalProvider(LocalHesabaPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HesabaTypography,
            shapes = HesabaShapes,
            content = content,
        )
    }
}
