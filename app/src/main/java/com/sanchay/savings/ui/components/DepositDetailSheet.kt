package com.sanchay.savings.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sanchay.savings.data.db.DepositEntryEntity
import com.sanchay.savings.data.db.SavingsPlanEntity
import com.sanchay.savings.domain.CurrencyFormatter
import com.sanchay.savings.domain.SavingsFormulas
import com.sanchay.savings.ui.theme.SanchayTheme
import com.sanchay.savings.ui.theme.tabular
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepositDetailSheet(
    plan: SavingsPlanEntity,
    entry: DepositEntryEntity,
    onTogglePaid: (Boolean) -> Unit,
    onSaveNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    var noteDraft by remember(entry.planId, entry.periodNumber, entry.note) {
        mutableStateOf(entry.note)
    }

    val formulaType = plan.parsedFormulaType
    val scheduledDate = remember(entry.scheduledEpochDay) {
        LocalDate.ofEpochDay(entry.scheduledEpochDay)
    }
    val breakdown = remember(formulaType, plan.parameter, entry.periodNumber) {
        SavingsFormulas.formatFormulaBreakdown(formulaType, plan.parameter, entry.periodNumber)
    }
    val isHighDaily = (formulaType == com.sanchay.savings.domain.FormulaType.MULTIPLIER ||
        formulaType == com.sanchay.savings.domain.FormulaType.REVERSE) &&
        entry.amount > SavingsFormulas.HIGH_BURDEN_DAILY_THRESHOLD

    val statusBg by animateColorAsState(
        targetValue = if (entry.isPaid) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(220),
        label = "sheetStatusBg"
    )
    val statusFg by animateColorAsState(
        targetValue = if (entry.isPaid) MaterialTheme.colorScheme.onPrimaryContainer
        else SanchayTheme.colors.secondaryText,
        animationSpec = tween(220),
        label = "sheetStatusFg"
    )

    val paidTimestampText = remember(entry.paidAtMillis) {
        entry.paidAtMillis?.let { millis ->
            val zdt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
            zdt.format(DateTimeFormatter.ofPattern("dd MMM yyyy · hh:mm a", Locale.forLanguageTag("en-IN")))
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (noteDraft != entry.note) {
                onSaveNote(noteDraft.trim())
            }
            onDismiss()
        },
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
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = plan.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = SanchayTheme.colors.secondaryText
                    )
                    Text(
                        text = SavingsFormulas.periodDisplayLabel(formulaType, entry.periodNumber),
                        style = MaterialTheme.typography.headlineMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(statusBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (entry.isPaid) {
                        AnimatedCheckmark(
                            checked = true,
                            color = statusFg,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = statusFg,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = if (entry.isPaid) "Paid" else "Pending",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = statusFg
                    )
                }
            }

            // Hero Amount plaque
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .skeuoInsetWell(
                        cornerRadius = 20.dp,
                        backgroundColor = if (entry.isPaid) SanchayTheme.colors.sealTop else SanchayTheme.colors.insetBg
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "DEPOSIT AMOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = SanchayTheme.colors.secondaryText
                    )
                    Text(
                        text = CurrencyFormatter.formatInr(entry.amount),
                        style = MaterialTheme.typography.displayMedium.tabular(),
                        color = if (entry.isPaid) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Functions,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = breakdown,
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (isHighDaily) {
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
                        text = "High-burden deposit: exceeds ₹1,500/day.",
                        style = MaterialTheme.typography.labelMedium,
                        color = SanchayTheme.colors.warningText
                    )
                }
            }

            // Scheduled date & Paid time
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, SanchayTheme.colors.hairlineBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = SanchayTheme.colors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Scheduled: ${SavingsFormulas.formatFullDate(scheduledDate)}",
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (paidTimestampText != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Paid: $paidTimestampText",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = SanchayTheme.colors.secondaryText
                        )
                    }
                }
            }

            // Notes field
            OutlinedTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("e.g., UPI transfer to emergency fund") },
                singleLine = false,
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Primary / Undo tactile push buttons
            if (entry.isPaid) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SkeuoPushButton(
                        onClick = {
                            if (noteDraft != entry.note) {
                                onSaveNote(noteDraft.trim())
                            }
                            onTogglePaid(false)
                            onDismiss()
                        },
                        topColor = SanchayTheme.colors.keycapTop,
                        bottomColor = SanchayTheme.colors.keycapBottom,
                        lipColor = SanchayTheme.colors.keycapLip,
                        hapticOnClick = HapticFeedbackType.TextHandleMove,
                        fullWidth = true,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Undo",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    SkeuoPushButton(
                        onClick = {
                            onSaveNote(noteDraft.trim())
                            onDismiss()
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Save Note",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            } else {
                SkeuoPushButton(
                    onClick = {
                        if (noteDraft != entry.note) {
                            onSaveNote(noteDraft.trim())
                        }
                        onTogglePaid(true)
                        onDismiss()
                    },
                    fullWidth = true,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Mark Paid · ${CurrencyFormatter.formatInr(entry.amount)}",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
