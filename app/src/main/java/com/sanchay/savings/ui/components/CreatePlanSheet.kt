package com.sanchay.savings.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sanchay.savings.domain.CurrencyFormatter
import com.sanchay.savings.domain.FormulaType
import com.sanchay.savings.domain.SavingsFormulas
import com.sanchay.savings.ui.theme.SanchayTheme
import com.sanchay.savings.ui.theme.tabular
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreatePlanSheet(
    onCreate: (name: String, formulaType: FormulaType, parameter: Long, startDate: LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current

    var selectedFormula by remember { mutableStateOf(FormulaType.MULTIPLIER) }
    var parameter by remember { mutableLongStateOf(FormulaType.MULTIPLIER.defaultParameter) }
    var customInput by remember { mutableStateOf("") }
    var useCustom by remember { mutableStateOf(false) }
    var startDate by remember { mutableStateOf(LocalDate.now()) }
    var customName by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val effectiveParam = if (useCustom) {
        customInput.filter { it.isDigit() }.toLongOrNull()?.coerceAtLeast(1L) ?: parameter
    } else {
        parameter
    }
    val validParam = if (selectedFormula == FormulaType.MONTHLY_SIP) {
        effectiveParam.coerceAtLeast(12L)
    } else {
        effectiveParam.coerceAtLeast(1L)
    }

    val previewTarget = SavingsFormulas.calculateTarget(selectedFormula, validParam)
    val firstDeposit = SavingsFormulas.calculatePeriodAmount(selectedFormula, validParam, 1)
    val lastDeposit = SavingsFormulas.calculatePeriodAmount(selectedFormula, validParam, selectedFormula.periodCount)
    val peak = SavingsFormulas.calculatePeakPeriod(selectedFormula, validParam)
    val showWarning = SavingsFormulas.hasHighBurdenWarning(selectedFormula, validParam)
    val suggestedName = SavingsFormulas.suggestPlanName(selectedFormula, validParam, startDate.year)

    if (showDatePicker) {
        val initialMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            startDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "New Savings Challenge",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // 4 Formula Selector Cards (2x2 grid)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Formula Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = SanchayTheme.colors.secondaryText
                )
                val rows = FormulaType.entries.chunked(2)
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { formula ->
                            val selected = selectedFormula == formula
                            val bg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                animationSpec = tween(200),
                                label = "formulaCardBg"
                            )
                            val borderColor by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.primary
                                else SanchayTheme.colors.hairlineBorder,
                                animationSpec = tween(200),
                                label = "formulaCardBorder"
                            )
                            val icon = when (formula) {
                                FormulaType.MULTIPLIER -> Icons.AutoMirrored.Rounded.TrendingUp
                                FormulaType.REVERSE -> Icons.AutoMirrored.Rounded.TrendingDown
                                FormulaType.WEEKLY_52 -> Icons.Rounded.ViewWeek
                                FormulaType.MONTHLY_SIP -> Icons.Rounded.AccountBalanceWallet
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(bg)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = borderColor,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedFormula = formula
                                        parameter = formula.defaultParameter
                                        useCustom = false
                                        customInput = ""
                                    }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.primary
                                        else SanchayTheme.colors.secondaryText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = formula.shortLabel,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${formula.periodCount} periods",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SanchayTheme.colors.secondaryText
                                )
                            }
                        }
                    }
                }
                Text(
                    text = selectedFormula.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = SanchayTheme.colors.secondaryText
                )
            }

            // Preset parameter chips + Custom input
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val paramHeading = when (selectedFormula) {
                    FormulaType.MULTIPLIER, FormulaType.REVERSE -> "Daily Multiplier"
                    FormulaType.WEEKLY_52 -> "Weekly Base Increment"
                    FormulaType.MONTHLY_SIP -> "Target Goal Amount"
                }
                Text(
                    text = paramHeading,
                    style = MaterialTheme.typography.labelLarge,
                    color = SanchayTheme.colors.secondaryText
                )

                val presets = when (selectedFormula) {
                    FormulaType.MULTIPLIER, FormulaType.REVERSE -> SavingsFormulas.multiplierPresets
                    FormulaType.WEEKLY_52 -> SavingsFormulas.weeklyBasePresets
                    FormulaType.MONTHLY_SIP -> SavingsFormulas.monthlyTargetPresets
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    presets.forEach { preset ->
                        val isSelected = !useCustom && parameter == preset
                        val label = when (selectedFormula) {
                            FormulaType.MULTIPLIER, FormulaType.REVERSE -> "${preset}x"
                            FormulaType.WEEKLY_52 -> CurrencyFormatter.formatInr(preset)
                            FormulaType.MONTHLY_SIP -> CurrencyFormatter.formatInr(preset)
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                parameter = preset
                                useCustom = false
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelLarge.tabular()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(999.dp)
                        )
                    }
                    FilterChip(
                        selected = useCustom,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            useCustom = true
                            if (customInput.isEmpty()) customInput = parameter.toString()
                        },
                        label = { Text("Custom") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(999.dp)
                    )
                }

                AnimatedVisibility(
                    visible = useCustom,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { raw -> customInput = raw.filter { it.isDigit() }.take(9) },
                        label = {
                            Text(
                                when (selectedFormula) {
                                    FormulaType.MULTIPLIER, FormulaType.REVERSE -> "Custom multiplier (e.g. 3)"
                                    FormulaType.WEEKLY_52 -> "Custom weekly base (₹)"
                                    FormulaType.MONTHLY_SIP -> "Custom target goal (₹)"
                                }
                            )
                        },
                        prefix = {
                            if (selectedFormula == FormulaType.WEEKLY_52 || selectedFormula == FormulaType.MONTHLY_SIP) {
                                Text("₹")
                            }
                        },
                        suffix = {
                            if (selectedFormula == FormulaType.MULTIPLIER || selectedFormula == FormulaType.REVERSE) {
                                Text("x")
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Amber warning chip on 5x+
                AnimatedVisibility(
                    visible = showWarning,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SanchayTheme.colors.warningContainer)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = SanchayTheme.colors.warningText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = SavingsFormulas.highBurdenWarningMessage(selectedFormula, validParam),
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = SanchayTheme.colors.warningText
                        )
                    }
                }
            }

            // Plan Name + Start Date
            OutlinedTextField(
                value = customName,
                onValueChange = { customName = it },
                label = { Text("Challenge Name") },
                placeholder = { Text(suggestedName) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedCard(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Start Date",
                            style = MaterialTheme.typography.labelSmall,
                            color = SanchayTheme.colors.secondaryText
                        )
                        Text(
                            text = SavingsFormulas.formatFullDate(startDate),
                            style = MaterialTheme.typography.titleSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Choose start date",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Live Calculation Preview Plaque
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .skeuoInsetWell(
                        cornerRadius = 20.dp,
                        backgroundColor = SanchayTheme.colors.sealTop
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "PROJECTED TARGET",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                            AnimatedRupeeText(
                                amount = previewTarget,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = SavingsFormulas.parameterBadge(selectedFormula, validParam),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PreviewMiniStat(
                            label = "First ${selectedFormula.unitSingular}",
                            amount = firstDeposit
                        )
                        PreviewMiniStat(
                            label = "Last ${selectedFormula.unitSingular}",
                            amount = lastDeposit
                        )
                        PreviewMiniStat(
                            label = "Peak",
                            amount = peak.amount
                        )
                    }
                }
            }

            SkeuoPushButton(
                onClick = {
                    onCreate(
                        customName.trim().ifEmpty { suggestedName },
                        selectedFormula,
                        validParam,
                        startDate
                    )
                },
                fullWidth = true,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Create Challenge",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun PreviewMiniStat(label: String, amount: Long) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SanchayTheme.colors.secondaryText
        )
        AnimatedRupeeText(
            amount = amount,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
