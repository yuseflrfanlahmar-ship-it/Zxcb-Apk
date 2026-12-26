package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AngleUnit
import com.example.core.DigitSystem
import com.example.core.NumberFormatter
import com.example.ui.HesabaUiState
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.LocalHesabaPalette
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun CalculatorDisplay(
    state: HesabaUiState,
    onCopyClick: () -> Unit,
    onAngleBadgeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalHesabaPalette.current
    val useArabicFont = state.digitSystem == DigitSystem.ARABIC_INDIC
    val numberFont = if (useArabicFont) CairoFontFamily else SpaceGroteskFontFamily

    val formattedExpression = NumberFormatter.formatExpressionForDisplay(
        expression = state.expression,
        digitSystem = state.digitSystem,
    )
    val formattedPrevExpression = NumberFormatter.formatExpressionForDisplay(
        expression = state.previousExpression,
        digitSystem = state.digitSystem,
    )
    val localizedResult = NumberFormatter.localizeDigits(state.resultText, state.digitSystem)
    val localizedPreview = NumberFormatter.localizeDigits(state.livePreview, state.digitSystem)

    val primaryText = when {
        state.justEvaluated && localizedResult.isNotEmpty() -> localizedResult
        formattedExpression.isNotEmpty() -> formattedExpression
        else -> NumberFormatter.localizeDigits("0", state.digitSystem)
    }

    val secondaryTopText = if (state.justEvaluated && formattedPrevExpression.isNotEmpty()) {
        formattedPrevExpression
    } else {
        ""
    }

    val primaryFontSize = calculateAdaptiveFontSize(primaryText.length, isResult = state.justEvaluated)
    val scrollState = rememberScrollState()

    LaunchedEffect(primaryText) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = state.resultText.isNotEmpty() || state.livePreview.isNotEmpty()) {
                onCopyClick()
            },
        shape = RoundedCornerShape(28.dp),
        color = palette.displayBackground,
        border = BorderStroke(1.dp, palette.displayBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top subtle instrument status bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onAngleBadgeClick,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.testTag("badge_angle"),
                    ) {
                        Text(
                            text = stringResource(state.angleUnit.shortRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    AnimatedVisibility(visible = state.hasMemory) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Memory,
                                    contentDescription = stringResource(R.string.cd_memory_indicator),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "M",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onCopyClick,
                    enabled = state.resultText.isNotEmpty() || state.livePreview.isNotEmpty() || state.expression.isNotEmpty(),
                    modifier = Modifier.testTag("btn_copy_result"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_result),
                        tint = if (state.resultText.isNotEmpty() || state.livePreview.isNotEmpty() || state.expression.isNotEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                        },
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))

            // Previous evaluated expression (shown after pressing =)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = secondaryTopText.isNotEmpty(),
                        enter = fadeIn() + slideInVertically { it / 2 },
                        exit = fadeOut(),
                    ) {
                        Text(
                            text = secondaryTopText,
                            style = TextStyle(
                                fontFamily = numberFont,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Normal,
                                fontFeatureSettings = "tnum",
                                color = palette.expressionText,
                            ),
                            maxLines = 1,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .testTag("display_expression"),
                        )
                    }
                }
            }

            // Primary display line
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    AnimatedContent(
                        targetState = state.justEvaluated,
                        transitionSpec = {
                            (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith fadeOut()
                        },
                        label = "primary_display_anim",
                    ) { evaluated ->
                        Text(
                            text = primaryText,
                            style = TextStyle(
                                fontFamily = numberFont,
                                fontSize = primaryFontSize,
                                fontWeight = if (evaluated) FontWeight.SemiBold else FontWeight.Medium,
                                lineHeight = primaryFontSize * 1.12f,
                                letterSpacing = if (useArabicFont) 0.sp else (-1.2).sp,
                                fontFeatureSettings = "tnum",
                                color = if (state.error != null) {
                                    palette.errorText
                                } else if (state.expression.isEmpty() && !evaluated) {
                                    palette.expressionText.copy(alpha = 0.4f)
                                } else {
                                    palette.resultText
                                },
                            ),
                            maxLines = 1,
                            textAlign = TextAlign.End,
                            modifier = Modifier
                                .horizontalScroll(scrollState)
                                .testTag("display_result"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Live preview or Error line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                val error = state.error
                when {
                    error != null -> {
                        Text(
                            text = stringResource(error.messageRes),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.errorText,
                            maxLines = 1,
                            modifier = Modifier.testTag("display_error"),
                        )
                    }
                    localizedPreview.isNotEmpty() -> {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "= $localizedPreview",
                                style = TextStyle(
                                    fontFamily = numberFont,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum",
                                    color = palette.previewText,
                                ),
                                maxLines = 1,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("display_preview"),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun calculateAdaptiveFontSize(length: Int, isResult: Boolean): TextUnit {
    return when {
        length <= 7 -> if (isResult) 56.sp else 50.sp
        length <= 10 -> 44.sp
        length <= 13 -> 36.sp
        length <= 16 -> 30.sp
        else -> 26.sp
    }
}
