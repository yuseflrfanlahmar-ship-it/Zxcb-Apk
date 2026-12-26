package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.AppMode
import com.example.ui.components.BasicKeypad
import com.example.ui.components.CalculatorDisplay
import com.example.ui.components.ConverterView
import com.example.ui.components.HistoryBottomSheet
import com.example.ui.components.HistoryContent
import com.example.ui.components.ScientificKeypad
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.theme.LocalHesabaPalette

@Composable
fun HesabaApp(
    viewModel: CalculatorViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.feedback.collect { event ->
            when (event) {
                is UiFeedback.CopyText -> {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("hesaba_result", event.text))
                }
                is UiFeedback.Message -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(context.getString(event.stringRes))
                }
            }
        }
    }

    // Back handler returns from Converter mode to Calculator mode cleanly
    BackHandler(enabled = state.mode == AppMode.CONVERTER) {
        viewModel.setMode(AppMode.CALCULATOR)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                val isExpanded = maxWidth >= 700.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    HesabaTopBar(
                        mode = state.mode,
                        historyCount = state.history.size,
                        showHistoryIcon = !isExpanded,
                        onModeChange = viewModel::setMode,
                        onHistoryClick = { viewModel.setHistorySheetVisible(true) },
                        onSettingsClick = { viewModel.setSettingsSheetVisible(true) },
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        // Main Workspace
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            AnimatedContent(
                                targetState = state.mode,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "mode_switch",
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .widthIn(max = 560.dp)
                                    .fillMaxWidth(),
                            ) { currentMode ->
                                when (currentMode) {
                                    AppMode.CALCULATOR -> CalculatorMainPane(
                                        state = state,
                                        viewModel = viewModel,
                                    )
                                    AppMode.CONVERTER -> ConverterView(
                                        state = state.converter,
                                        digitSystem = state.digitSystem,
                                        hapticsEnabled = state.hapticsEnabled,
                                        onCategorySelect = viewModel::setConverterCategory,
                                        onFromUnitSelect = viewModel::setConverterFromUnit,
                                        onToUnitSelect = viewModel::setConverterToUnit,
                                        onSwapUnits = viewModel::swapConverterUnits,
                                        onKeyPress = viewModel::onConverterKey,
                                        onCopyResult = viewModel::copyConverterResult,
                                    )
                                }
                            }
                        }

                        // Supporting History Pane on Expanded tablets / foldables
                        if (isExpanded) {
                            val palette = LocalHesabaPalette.current
                            Surface(
                                modifier = Modifier
                                    .width(300.dp)
                                    .fillMaxHeight()
                                    .padding(start = 0.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = palette.displayBackground.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, palette.displayBorder),
                            ) {
                                HistoryContent(
                                    history = state.history,
                                    digitSystem = state.digitSystem,
                                    showCloseButton = false,
                                    onClose = {},
                                    onRecallResult = { viewModel.recallHistoryItem(it, useExpression = false) },
                                    onRecallExpression = { viewModel.recallHistoryItem(it, useExpression = true) },
                                    onDeleteItem = viewModel::deleteHistoryItem,
                                    onClearAll = viewModel::clearHistory,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(top = 8.dp),
                                )
                            }
                        }
                    }
                }

                // Phone History Bottom Sheet
                if (state.showHistorySheet && !isExpanded) {
                    HistoryBottomSheet(
                        history = state.history,
                        digitSystem = state.digitSystem,
                        onRecallResult = { viewModel.recallHistoryItem(it, useExpression = false) },
                        onRecallExpression = { viewModel.recallHistoryItem(it, useExpression = true) },
                        onDeleteItem = viewModel::deleteHistoryItem,
                        onClearAll = viewModel::clearHistory,
                        onDismiss = { viewModel.setHistorySheetVisible(false) },
                    )
                }

                // Settings Bottom Sheet
                if (state.showSettingsSheet) {
                    SettingsBottomSheet(
                        state = state,
                        onThemeChange = viewModel::setThemeMode,
                        onDigitSystemChange = viewModel::setDigitSystem,
                        onAngleUnitChange = viewModel::setAngleUnit,
                        onFixedDecimalsChange = viewModel::setFixedDecimals,
                        onHapticsChange = viewModel::setHapticsEnabled,
                        onDismiss = { viewModel.setSettingsSheetVisible(false) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HesabaTopBar(
    mode: AppMode,
    historyCount: Int,
    showHistoryIcon: Boolean,
    onModeChange: (AppMode) -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val palette = LocalHesabaPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Brand title + Mode pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.displayBackground,
                border = BorderStroke(1.dp, palette.displayBorder),
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ModePill(
                        label = stringResource(R.string.mode_calculator),
                        icon = Icons.Rounded.Calculate,
                        selected = mode == AppMode.CALCULATOR,
                        onClick = { onModeChange(AppMode.CALCULATOR) },
                        testTag = "tab_calculator",
                    )
                    ModePill(
                        label = stringResource(R.string.mode_converter),
                        icon = Icons.Rounded.SwapHoriz,
                        selected = mode == AppMode.CONVERTER,
                        onClick = { onModeChange(AppMode.CONVERTER) },
                        testTag = "tab_converter",
                    )
                }
            }
        }

        // Actions: History & Settings
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showHistoryIcon) {
                IconButton(
                    onClick = onHistoryClick,
                    modifier = Modifier.testTag("btn_history"),
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = stringResource(R.string.cd_history),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(23.dp),
                        )
                        if (historyCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .align(Alignment.TopEnd)
                                    .background(MaterialTheme.colorScheme.secondary, CircleShape),
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.testTag("btn_settings"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
        modifier = Modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CalculatorMainPane(
    state: HesabaUiState,
    viewModel: CalculatorViewModel,
) {
    val palette = LocalHesabaPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Instrument Display
        CalculatorDisplay(
            state = state,
            onCopyClick = viewModel::copyActiveResult,
            onAngleBadgeClick = viewModel::toggleAngleUnit,
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (state.isScientificExpanded) 0.27f else 0.36f),
        )

        // Compact Scientific / Basic toggle strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                onClick = viewModel::toggleScientific,
                shape = RoundedCornerShape(12.dp),
                color = if (state.isScientificExpanded) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    palette.displayBackground
                },
                border = BorderStroke(
                    1.dp,
                    if (state.isScientificExpanded) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    } else {
                        palette.displayBorder
                    },
                ),
                modifier = Modifier.testTag("btn_scientific_toggle"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Functions,
                        contentDescription = stringResource(R.string.cd_toggle_scientific),
                        tint = if (state.isScientificExpanded) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (state.isScientificExpanded) {
                            stringResource(R.string.mode_basic)
                        } else {
                            stringResource(R.string.mode_scientific)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.isScientificExpanded) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Icon(
                        imageVector = if (state.isScientificExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = if (state.isScientificExpanded) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Last history pill for quick peek when sheet is closed
            val latest = state.history.firstOrNull()
            if (latest != null && !state.isScientificExpanded) {
                Surface(
                    onClick = { viewModel.recallHistoryItem(latest, useExpression = false) },
                    shape = RoundedCornerShape(12.dp),
                    color = palette.displayBackground.copy(alpha = 0.7f),
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "${com.example.core.NumberFormatter.formatExpressionForDisplay(latest.expression, state.digitSystem)} = ${com.example.core.NumberFormatter.localizeDigits(latest.result, state.digitSystem)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .widthIn(max = 200.dp),
                        )
                    }
                }
            }
        }

        // Collapsible Scientific Pad
        AnimatedVisibility(
            visible = state.isScientificExpanded,
            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
        ) {
            ScientificKeypad(
                isSecondFunction = state.isSecondFunction,
                angleUnit = state.angleUnit,
                hasMemory = state.hasMemory,
                hapticsEnabled = state.hapticsEnabled,
                onToggleSecond = viewModel::toggleSecondFunction,
                onToggleAngle = viewModel::toggleAngleUnit,
                onFunction = viewModel::onFunction,
                onConstant = viewModel::onConstant,
                onMemoryClear = viewModel::onMemoryClear,
                onMemoryRecall = viewModel::onMemoryRecall,
                onMemoryAdd = { viewModel.onMemoryAddOrSubtract(add = true) },
                onMemorySubtract = { viewModel.onMemoryAddOrSubtract(add = false) },
            )
        }

        // Primary 4×5 Keypad
        BasicKeypad(
            digitSystem = state.digitSystem,
            hapticsEnabled = state.hapticsEnabled,
            onDigit = viewModel::onDigit,
            onDecimal = viewModel::onDecimalPoint,
            onOperator = viewModel::onOperator,
            onParenthesis = viewModel::onSmartParenthesis,
            onPercent = viewModel::onPercent,
            onClear = viewModel::onClearAll,
            onBackspace = viewModel::onBackspace,
            onEquals = viewModel::onEquals,
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (state.isScientificExpanded) 0.56f else 0.64f),
        )
    }
}
