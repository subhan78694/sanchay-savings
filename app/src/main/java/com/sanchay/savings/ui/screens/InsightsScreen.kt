package com.sanchay.savings.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sanchay.savings.data.prefs.ThemeMode
import com.sanchay.savings.data.prefs.UserPreferences
import com.sanchay.savings.domain.CurrencyFormatter
import com.sanchay.savings.domain.MonthlyBurdenBar
import com.sanchay.savings.domain.PlanStatsCalculator
import com.sanchay.savings.domain.SavingsFormulas
import com.sanchay.savings.reminder.NotificationHelper
import com.sanchay.savings.ui.PlanUiModel
import com.sanchay.savings.ui.components.AnimatedProgressRing
import com.sanchay.savings.ui.components.AnimatedRupeeText
import com.sanchay.savings.ui.components.EmptyStateIllustration
import com.sanchay.savings.ui.components.MorphingChipRow
import com.sanchay.savings.ui.components.OdometerCounterText
import com.sanchay.savings.ui.components.SkeuoPushButton
import com.sanchay.savings.ui.components.skeuoDeskBackground
import com.sanchay.savings.ui.components.skeuoInsetWell
import com.sanchay.savings.ui.components.skeuoRaisedCard
import com.sanchay.savings.ui.theme.ConfettiGold
import com.sanchay.savings.ui.theme.SanchayTheme
import com.sanchay.savings.ui.theme.tabular
import com.sanchay.savings.widget.SavingsGlanceWidgetReceiver
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    activePlan: PlanUiModel?,
    preferences: UserPreferences,
    isSyncing: Boolean,
    syncError: String?,
    authNotice: String?,
    needsConfirmationEmail: String?,
    onSupabaseSignIn: (String, String) -> Unit,
    onSupabaseSignUp: (String, String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onResendConfirmation: (String) -> Unit,
    onSupabaseSyncNow: () -> Unit,
    onSupabaseSignOut: () -> Unit,
    onClearSyncError: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColors: (Boolean) -> Unit,
    onSetSoundEnabled: (Boolean) -> Unit,
    onSetReminder: (Boolean, Int, Int) -> Unit,
    onSendTestNotification: () -> Unit,
    onReplayMilestoneBurst: (Int, String) -> Unit,
    onRequestResetPlan: (PlanUiModel) -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onImportJson: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ext = SanchayTheme.colors
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetReminder(true, preferences.reminderHour, preferences.reminderMinute)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .skeuoDeskBackground(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Ledger Insights",
                            style = MaterialTheme.typography.headlineLarge
                        )
                        if (activePlan != null) {
                            Text(
                                text = activePlan.plan.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.secondaryText
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = 118.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (activePlan != null) {
                item(key = "ring_card") {
                    ProgressRingOverviewCard(planModel = activePlan)
                }
                item(key = "trajectory_chart") {
                    CumulativeTrajectoryCard(planModel = activePlan)
                }
                if (activePlan.stats.monthlyBreakdown.isNotEmpty()) {
                    item(key = "burden_bars") {
                        MonthlyBurdenCard(bars = activePlan.stats.monthlyBreakdown)
                    }
                }
                item(key = "milestones") {
                    MilestonesLadderCard(
                        planModel = activePlan,
                        onReplayBurst = { pct -> onReplayMilestoneBurst(pct, activePlan.plan.name) }
                    )
                }
            } else {
                item(key = "empty_insights") {
                    EmptyStateIllustration(
                        title = "Insights Awaiting",
                        subtitle = "Create or select a savings challenge to view curves, monthly burdens, and streaks."
                    )
                }
            }

            item(key = "appearance_settings") {
                SectionCard(title = "Appearance & Audio") {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Surface Theme",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            MorphingChipRow(
                                items = ThemeMode.entries.map { it.label },
                                selectedIndex = preferences.themeMode.ordinal,
                                onSelect = { idx -> onSetThemeMode(ThemeMode.entries[idx]) },
                                scrollable = false,
                                equalWidth = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            SettingsToggleRow(
                                icon = Icons.Rounded.Palette,
                                title = "Dynamic Colors",
                                subtitle = "Use wallpaper Material You tones instead of brand emerald",
                                checked = preferences.useDynamicColors,
                                onCheckedChange = onSetDynamicColors
                            )
                        }

                        SettingsToggleRow(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            title = "Milestone Chime",
                            subtitle = "Subtle gentle sound at 25%, 50%, 75%, and 100% (muted by default)",
                            checked = preferences.soundEnabled,
                            onCheckedChange = onSetSoundEnabled
                        )
                    }
                }
            }

            item(key = "reminders_settings") {
                val timeText = remember(preferences.reminderHour, preferences.reminderMinute) {
                    val h = preferences.reminderHour
                    val m = preferences.reminderMinute
                    val amPm = if (h < 12) "AM" else "PM"
                    val h12 = when {
                        h == 0 -> 12
                        h > 12 -> h - 12
                        else -> h
                    }
                    "%d:%02d %s".format(h12, m, amPm)
                }

                SectionCard(title = "Smart Reminders") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsToggleRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Daily Smart Reminder",
                            subtitle = "Automatically skips notifications when today's slot is paid",
                            checked = preferences.reminderEnabled,
                            onCheckedChange = { enable ->
                                if (enable && !NotificationHelper.hasNotificationPermission(context) &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSetReminder(enable, preferences.reminderHour, preferences.reminderMinute)
                                }
                            }
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .skeuoInsetWell(cornerRadius = 14.dp)
                                .clickable {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            onSetReminder(preferences.reminderEnabled, hour, minute)
                                        },
                                        preferences.reminderHour,
                                        preferences.reminderMinute,
                                        false
                                    ).show()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Reminder Time",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        SkeuoPushButton(
                            onClick = {
                                if (!NotificationHelper.hasNotificationPermission(context) &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSendTestNotification()
                                }
                            },
                            topColor = ext.keycapTop,
                            bottomColor = ext.keycapBottom,
                            lipColor = ext.keycapLip,
                            lipHeight = 3.dp,
                            fullWidth = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Send Test Reminder",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        val widgetManager = remember(context) { AppWidgetManager.getInstance(context) }
                        if (widgetManager.isRequestPinAppWidgetSupported) {
                            BackupActionRow(
                                icon = Icons.Rounded.Widgets,
                                title = "Pin Home Screen Widget",
                                subtitle = "Compact 4×1 strip or expandable 4×2 card with Pay & Undo",
                                onClick = {
                                    val provider = ComponentName(context, SavingsGlanceWidgetReceiver::class.java)
                                    widgetManager.requestPinAppWidget(provider, null, null)
                                }
                            )
                        }
                    }
                }
            }

            // Supabase Cloud Sync (Offline-First + RLS)
            item(key = "supabase_cloud_sync") {
                SupabaseCloudSyncCard(
                    session = preferences.supabaseSession,
                    pendingCount = preferences.pendingDeletedRemoteIds.size + preferences.pendingUploadRemoteIds.size,
                    isSyncing = isSyncing,
                    syncError = syncError,
                    authNotice = authNotice,
                    needsConfirmationEmail = needsConfirmationEmail,
                    onSignIn = onSupabaseSignIn,
                    onSignUp = onSupabaseSignUp,
                    onForgotPassword = onForgotPassword,
                    onResendConfirmation = onResendConfirmation,
                    onSyncNow = onSupabaseSyncNow,
                    onSignOut = onSupabaseSignOut,
                    onClearError = onClearSyncError
                )
            }

            item(key = "backup_settings") {
                SectionCard(title = "Backup & Export") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        BackupActionRow(
                            icon = Icons.Rounded.CloudUpload,
                            title = "Export JSON Backup",
                            subtitle = "Save all plans, payments, and notes locally",
                            onClick = onExportJson
                        )
                        if (activePlan != null) {
                            BackupActionRow(
                                icon = Icons.Rounded.TableChart,
                                title = "Export Active Plan CSV",
                                subtitle = "Spreadsheet-ready schedule for ${activePlan.plan.name}",
                                onClick = onExportCsv
                            )
                        }
                        BackupActionRow(
                            icon = Icons.Rounded.CloudDownload,
                            title = "Import JSON Backup",
                            subtitle = "Restore previously exported challenges",
                            onClick = onImportJson
                        )
                        if (activePlan != null) {
                            BackupActionRow(
                                icon = Icons.Rounded.RestartAlt,
                                title = "Reset Active Plan",
                                subtitle = "Clear all paid marks (5-second Undo available)",
                                tint = MaterialTheme.colorScheme.error,
                                onClick = { onRequestResetPlan(activePlan) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressRingOverviewCard(planModel: PlanUiModel) {
    val stats = planModel.stats
    val ext = SanchayTheme.colors
    val unit = planModel.plan.parsedFormulaType.unitShort
    val finishDate = remember(planModel.entries) {
        planModel.entries.maxOfOrNull { it.scheduledEpochDay }?.let {
            SavingsFormulas.formatFullDate(LocalDate.ofEpochDay(it))
        } ?: "—"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .skeuoRaisedCard(cornerRadius = 22.dp, elevation = 8.dp)
            .padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedProgressRing(
            progress = stats.progressFraction,
            strokeWidth = 12.dp,
            trackColor = ext.insetBg,
            progressColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(126.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                OdometerCounterText(
                    value = stats.percentComplete,
                    suffix = "%",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    animateFromZero = true
                )
                Text(
                    text = "${stats.paidCount}/${stats.totalCount}",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = ext.secondaryText
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                Text(
                    text = "Saved so far",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.secondaryText
                )
                AnimatedRupeeText(
                    amount = stats.savedAmount,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    animateFromZero = true
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Avg Paid",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.secondaryText
                    )
                    AnimatedRupeeText(
                        amount = stats.averagePaidAmount,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        animateFromZero = true
                    )
                }
                MiniInsightPair("Best Streak", "${stats.longestStreak}$unit")
            }
            Text(
                text = "Target completion: $finishDate",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = ext.secondaryText
            )
        }
    }
}

@Composable
private fun MiniInsightPair(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SanchayTheme.colors.secondaryText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CumulativeTrajectoryCard(planModel: PlanUiModel) {
    val planned = planModel.stats.cumulativePlannedPoints
    val actual = planModel.stats.cumulativeActualPoints
    val primary = MaterialTheme.colorScheme.primary
    val ext = SanchayTheme.colors
    val secondary = ext.secondaryText
    val gridColor = if (ext.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val maxVal = (planned.maxOrNull() ?: 1L).coerceAtLeast(1L)

    SectionCard(title = "Cumulative Trajectory") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(color = primary, label = "Actual saved")
                LegendDot(color = secondary.copy(alpha = 0.6f), label = "Planned curve")
            }

            // Recessed chart instrument well
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .skeuoInsetWell(cornerRadius = 16.dp)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .height(140.dp)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = CurrencyFormatter.formatCompactInr(maxVal),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = secondary
                    )
                    Text(
                        text = CurrencyFormatter.formatCompactInr(maxVal / 2),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = secondary
                    )
                    Text(
                        text = "₹0",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = secondary
                    )
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(140.dp)
                ) {
                    if (planned.size < 2) return@Canvas
                    val w = size.width
                    val h = size.height

                    listOf(0f, 0.5f, 1f).forEach { frac ->
                        val y = h * frac
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 2f
                        )
                    }

                    val plannedPath = Path()
                    planned.forEachIndexed { idx, value ->
                        val x = w * (idx.toFloat() / (planned.size - 1))
                        val y = h - (value.toFloat() / maxVal.toFloat()) * h
                        if (idx == 0) plannedPath.moveTo(x, y) else plannedPath.lineTo(x, y)
                    }
                    drawPath(
                        path = plannedPath,
                        color = secondary.copy(alpha = 0.65f),
                        style = Stroke(
                            width = 3.5f,
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    )

                    val actualPath = Path()
                    val fillPath = Path()
                    actual.forEachIndexed { idx, value ->
                        val x = w * (idx.toFloat() / (actual.size - 1))
                        val y = h - (value.toFloat() / maxVal.toFloat()) * h
                        if (idx == 0) {
                            actualPath.moveTo(x, y)
                            fillPath.moveTo(x, h)
                            fillPath.lineTo(x, y)
                        } else {
                            actualPath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(w, h)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(primary.copy(alpha = 0.32f), primary.copy(alpha = 0.04f))
                        )
                    )
                    drawPath(
                        path = actualPath,
                        color = primary,
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SanchayTheme.colors.secondaryText
        )
    }
}

@Composable
private fun MonthlyBurdenCard(bars: List<MonthlyBurdenBar>) {
    val maxPlanned = (bars.maxOfOrNull { it.plannedAmount } ?: 1L).coerceAtLeast(1L)
    val ext = SanchayTheme.colors
    val fillColor = MaterialTheme.colorScheme.primary

    SectionCard(title = "Monthly Deposit Load") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .skeuoInsetWell(cornerRadius = 16.dp)
                    .padding(horizontal = 10.dp, vertical = 12.dp)
                    .height(110.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                bars.forEach { bar ->
                    val plannedFrac = (bar.plannedAmount.toFloat() / maxPlanned.toFloat()).coerceIn(0.06f, 1f)
                    val paidFrac = (bar.paidAmount.toFloat() / maxPlanned.toFloat()).coerceIn(0f, 1f)

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .padding(horizontal = 2.dp)
                        ) {
                            val totalH = size.height * plannedFrac
                            val paidH = size.height * paidFrac
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    listOf(ext.keycapBottom, ext.keycapTop, ext.keycapBottom)
                                ),
                                topLeft = Offset(0f, size.height - totalH),
                                size = Size(size.width, totalH),
                                cornerRadius = CornerRadius(7f, 7f)
                            )
                            if (paidH > 0f) {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(ext.primaryBtnBottom, fillColor, ext.primaryBtnTop)
                                    ),
                                    topLeft = Offset(0f, size.height - paidH),
                                    size = Size(size.width, paidH),
                                    cornerRadius = CornerRadius(7f, 7f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = bar.label.take(1),
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = ext.secondaryText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            val peakBar = bars.maxByOrNull { it.plannedAmount }
            if (peakBar != null) {
                Text(
                    text = "Heaviest month: ${peakBar.label} (${CurrencyFormatter.formatInr(peakBar.plannedAmount)})",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = ext.secondaryText
                )
            }
        }
    }
}

@Composable
private fun MilestonesLadderCard(
    planModel: PlanUiModel,
    onReplayBurst: (Int) -> Unit
) {
    val ext = SanchayTheme.colors
    SectionCard(title = "Brass Milestones") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PlanStatsCalculator.milestoneThresholds.forEach { pct ->
                val unlocked = planModel.stats.percentComplete >= pct
                val amountAtMilestone = (planModel.stats.targetAmount * pct) / 100L
                val modifier = if (unlocked) {
                    Modifier.skeuoRaisedCard(
                        cornerRadius = 14.dp,
                        elevation = 5.dp,
                        topColor = ext.brassTop,
                        bottomColor = ext.brassMid,
                        accentBorder = ext.brassBottom
                    )
                } else {
                    Modifier.skeuoInsetWell(cornerRadius = 14.dp)
                }
                Column(
                    modifier = modifier
                        .weight(1f)
                        .clickable(enabled = unlocked) { onReplayBurst(pct) }
                        .padding(horizontal = 6.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (unlocked) Icons.Rounded.AutoAwesome else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (unlocked) Color(0xFF3A2404) else ext.secondaryText.copy(alpha = 0.45f),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                        color = if (unlocked) Color(0xFF281B04) else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = CurrencyFormatter.formatCompactInr(amountAtMilestone),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = if (unlocked) Color(0xFF4A3106) else ext.secondaryText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .skeuoRaisedCard(cornerRadius = 22.dp, elevation = 7.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .skeuoInsetWell(cornerRadius = 10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SanchayTheme.colors.secondaryText
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SupabaseCloudSyncCard(
    session: com.sanchay.savings.data.remote.StoredSupabaseSession,
    pendingCount: Int,
    isSyncing: Boolean,
    syncError: String?,
    authNotice: String?,
    needsConfirmationEmail: String?,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onResendConfirmation: (String) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onClearError: () -> Unit
) {
    val ext = SanchayTheme.colors
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isCreateMode by remember { mutableStateOf(false) }

    val lastSyncText = remember(session.lastSyncMillis) {
        if (session.lastSyncMillis <= 0L) "Not synced yet"
        else {
            val zdt = Instant.ofEpochMilli(session.lastSyncMillis).atZone(ZoneId.systemDefault())
            "Last sync: " + zdt.format(DateTimeFormatter.ofPattern("dd MMM · hh:mm a", Locale.forLanguageTag("en-IN")))
        }
    }

    SectionCard(title = "Supabase Cloud Sync") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (session.isSignedIn) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .skeuoInsetWell(cornerRadius = 14.dp, backgroundColor = ext.sealTop)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = session.userEmail.ifBlank { "Connected" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ext.paidTileContent
                        )
                        Text(
                            text = if (pendingCount > 0) {
                                "$pendingCount pending change${if (pendingCount == 1) "" else "s"} · auto-syncs when online"
                            } else {
                                "$lastSyncText · Instant sync active"
                            },
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = ext.paidTileContent.copy(alpha = 0.8f)
                        )
                    }
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (!syncError.isNullOrBlank()) {
                    Text(
                        text = syncError,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SkeuoPushButton(
                        onClick = onSyncNow,
                        enabled = !isSyncing,
                        fullWidth = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSyncing) "Syncing…" else "Sync Now",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    SkeuoPushButton(
                        onClick = onSignOut,
                        enabled = !isSyncing,
                        topColor = ext.keycapTop,
                        bottomColor = ext.keycapBottom,
                        lipColor = ext.keycapLip
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Sign out",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = "Back up and auto-sync all savings plans across devices with Supabase Postgres (ap-south-1) and per-user Row Level Security.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.secondaryText
                )

                MorphingChipRow(
                    items = listOf("Sign In", "Create Account"),
                    selectedIndex = if (isCreateMode) 1 else 0,
                    onSelect = {
                        isCreateMode = it == 1
                        onClearError()
                    },
                    scrollable = false,
                    equalWidth = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        onClearError()
                    },
                    label = { Text("Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        onClearError()
                    },
                    label = { Text("Password (6+ chars)") },
                    trailingIcon = {
                        androidx.compose.material3.IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isCreateMode) {
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            onClearError()
                        },
                        label = { Text("Confirm password") },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!authNotice.isNullOrBlank()) {
                    Text(
                        text = authNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (!syncError.isNullOrBlank()) {
                    Text(
                        text = syncError,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                SkeuoPushButton(
                    onClick = {
                        if (isCreateMode) onSignUp(email, password, confirmPassword)
                        else onSignIn(email, password)
                    },
                    enabled = !isSyncing,
                    fullWidth = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = when {
                            isSyncing -> "Connecting…"
                            isCreateMode -> "Create Account & Sync"
                            else -> "Sign In & Auto-Sync"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (!isCreateMode) {
                        TextButton(onClick = { onForgotPassword(email) }, enabled = !isSyncing) {
                            Text("Forgot password?", style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    if (!needsConfirmationEmail.isNullOrBlank()) {
                        TextButton(onClick = { onResendConfirmation(needsConfirmationEmail) }, enabled = !isSyncing) {
                            Text("Resend confirmation", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackupActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    val ext = SanchayTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .skeuoRaisedCard(
                cornerRadius = 14.dp,
                elevation = 3.dp,
                topColor = ext.keycapTop,
                bottomColor = ext.keycapBottom
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .skeuoInsetWell(cornerRadius = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = ext.secondaryText
            )
        }
    }
}
