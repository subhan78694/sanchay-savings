package com.sanchay.savings.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.sanchay.savings.MainActivity
import com.sanchay.savings.data.db.SavingsDatabase
import com.sanchay.savings.data.prefs.UserPreferencesRepository
import com.sanchay.savings.domain.CurrencyFormatter
import com.sanchay.savings.domain.PlanStatsCalculator
import com.sanchay.savings.domain.SavingsFormulas

private val PlanIdKey = ActionParameters.Key<Long>("plan_id")
private val PeriodNumberKey = ActionParameters.Key<Int>("period_number")

private data class WidgetUiState(
    val planId: Long?,
    val planName: String,
    val dueLabel: String,
    val dueAmountText: String,
    val dueCompactAmount: String,
    val duePeriodNumber: Int?,
    val lastPaidPeriodNumber: Int?,
    val lastPaidLabel: String?,
    val nextPreviewText: String?,
    val savedCompact: String,
    val targetCompact: String,
    val streakText: String,
    val progress: Float,
    val percentComplete: Int,
    val isCompleted: Boolean
)

/**
 * Compact, responsive skeuomorphic leather & brass Glance widget.
 * Supports:
 * - Slim 4×1 / 2×1 strip with due deposit, mini progress bar & one-tap Pay
 * - Expanded 4×2 utility card with streak, saved/goal, next due preview & Undo last payment
 */
class SavingsGlanceWidget : GlanceAppWidget() {

    companion object {
        private val COMPACT_STRIP = DpSize(180.dp, 64.dp)
        private val UTILITY_CARD = DpSize(240.dp, 110.dp)
    }

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_STRIP, UTILITY_CARD)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = loadState(context)
        provideContent {
            val size = LocalSize.current
            if (size.height < 96.dp) {
                CompactStripWidget(state)
            } else {
                UtilityCardWidget(state)
            }
        }
    }

    private suspend fun loadState(context: Context): WidgetUiState {
        val dao = SavingsDatabase.getInstance(context).savingsDao()
        val prefs = UserPreferencesRepository(context).getPreferencesOnce()
        val all = dao.getAllPlansWithEntriesOnce()
        if (all.isEmpty()) {
            return WidgetUiState(
                planId = null,
                planName = "Sanchay",
                dueLabel = "No plan",
                dueAmountText = "₹0",
                dueCompactAmount = "₹0",
                duePeriodNumber = null,
                lastPaidPeriodNumber = null,
                lastPaidLabel = null,
                nextPreviewText = null,
                savedCompact = "₹0",
                targetCompact = "₹0",
                streakText = "0d",
                progress = 0f,
                percentComplete = 0,
                isCompleted = false
            )
        }
        val active = all.firstOrNull { it.plan.id == prefs.activePlanId } ?: all.first()
        val formulaType = active.plan.parsedFormulaType
        val stats = PlanStatsCalculator.compute(
            formulaType = formulaType,
            entries = active.entries.map { it.toSnapshot() },
            targetAmount = active.plan.targetAmount
        )
        val due = stats.duePeriod
        val nextAfterDue = if (due != null) {
            active.entries
                .sortedBy { it.periodNumber }
                .firstOrNull { !it.isPaid && it.periodNumber != due.periodNumber }
        } else null

        val lastPaid = active.entries
            .filter { it.isPaid }
            .maxWithOrNull(compareBy({ it.paidAtMillis ?: 0L }, { it.periodNumber }))

        return WidgetUiState(
            planId = active.plan.id,
            planName = active.plan.name,
            dueLabel = if (due != null) {
                "${formulaType.unitSingular.take(3)} ${due.periodNumber}"
            } else {
                "Done"
            },
            dueAmountText = if (due != null) CurrencyFormatter.formatInr(due.amount) else "100%",
            dueCompactAmount = if (due != null) CurrencyFormatter.formatCompactInr(due.amount) else "100%",
            duePeriodNumber = due?.periodNumber,
            lastPaidPeriodNumber = lastPaid?.periodNumber,
            lastPaidLabel = lastPaid?.let { "${formulaType.unitSingular.take(1)}${it.periodNumber}" },
            nextPreviewText = nextAfterDue?.let {
                "Next: ${formulaType.unitSingular.take(3)} ${it.periodNumber} · ${CurrencyFormatter.formatCompactInr(it.amount)}"
            },
            savedCompact = CurrencyFormatter.formatCompactInr(stats.savedAmount),
            targetCompact = CurrencyFormatter.formatCompactInr(stats.targetAmount),
            streakText = "${stats.currentStreak}${formulaType.unitShort}",
            progress = stats.progressFraction,
            percentComplete = stats.percentComplete,
            isCompleted = stats.isCompleted
        )
    }

    /**
     * Ultra-compact 4×1 / slim strip layout: zero wasted padding, instant one-tap Pay.
     */
    @Composable
    private fun CompactStripWidget(state: WidgetUiState) {
        val leatherBg = ColorProvider(Color(0xFF11472E))
        val grooveBg = ColorProvider(Color(0xFF071E13))
        val goldText = ColorProvider(Color(0xFFE5CE96))
        val creamText = ColorProvider(Color(0xFFFAF6EC))
        val emeraldFill = ColorProvider(Color(0xFF34D399))
        val brassBg = ColorProvider(Color(0xFFE8C66D))
        val brassInk = ColorProvider(Color(0xFF281B04))

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(leatherBg)
                .cornerRadius(20.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (state.isCompleted) "Done!" else "${state.dueLabel} · ${state.dueAmountText}",
                            style = TextStyle(
                                color = creamText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Text(
                            text = "${state.percentComplete}%",
                            style = TextStyle(
                                color = goldText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "${state.savedCompact}/${state.targetCompact} · ${state.streakText} streak",
                        style = TextStyle(
                            color = goldText,
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                }

                if (state.planId != null && state.duePeriodNumber != null && !state.isCompleted) {
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(brassBg)
                            .cornerRadius(999.dp)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .clickable(
                                actionRunCallback<MarkDuePaidAction>(
                                    actionParametersOf(
                                        PlanIdKey to state.planId,
                                        PeriodNumberKey to state.duePeriodNumber
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Pay ${state.dueCompactAmount}",
                            style = TextStyle(
                                color = brassInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            LinearProgressIndicator(
                progress = state.progress.coerceIn(0f, 1f),
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .cornerRadius(3.dp),
                color = emeraldFill,
                backgroundColor = grooveBg
            )
        }
    }

    /**
     * Expanded compact utility card (4×2): adds streak badge, next-due preview, and one-tap Undo.
     */
    @Composable
    private fun UtilityCardWidget(state: WidgetUiState) {
        val leatherBg = ColorProvider(Color(0xFF11472E))
        val darkPlateBg = ColorProvider(Color(0xFF0A2E1E))
        val grooveBg = ColorProvider(Color(0xFF071E13))
        val goldText = ColorProvider(Color(0xFFE5CE96))
        val creamText = ColorProvider(Color(0xFFFAF6EC))
        val mintText = ColorProvider(Color(0xFFBAF5D8))
        val emeraldFill = ColorProvider(Color(0xFF34D399))
        val brassBg = ColorProvider(Color(0xFFE8C66D))
        val brassInk = ColorProvider(Color(0xFF281B04))

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(leatherBg)
                .cornerRadius(22.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Top bar: Plan name + Streak pill + %
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.planName,
                    style = TextStyle(
                        color = goldText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )
                Box(
                    modifier = GlanceModifier
                        .background(darkPlateBg)
                        .cornerRadius(999.dp)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${state.streakText} · ${state.percentComplete}%",
                        style = TextStyle(
                            color = mintText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Middle: Due deposit + raised brass Pay button
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = if (state.isCompleted) "Goal Complete!" else "${state.dueLabel} · ${state.dueAmountText}",
                        style = TextStyle(
                            color = creamText,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "${state.savedCompact} saved of ${state.targetCompact}",
                        style = TextStyle(
                            color = mintText,
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                }

                if (state.planId != null && state.duePeriodNumber != null && !state.isCompleted) {
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(brassBg)
                            .cornerRadius(999.dp)
                            .padding(horizontal = 13.dp, vertical = 8.dp)
                            .clickable(
                                actionRunCallback<MarkDuePaidAction>(
                                    actionParametersOf(
                                        PlanIdKey to state.planId,
                                        PeriodNumberKey to state.duePeriodNumber
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Mark Paid",
                            style = TextStyle(
                                color = brassInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            LinearProgressIndicator(
                progress = state.progress.coerceIn(0f, 1f),
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .cornerRadius(4.dp),
                color = emeraldFill,
                backgroundColor = grooveBg
            )

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Utility footer: Next preview + one-tap Undo last payment
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = state.nextPreviewText ?: "Tap to view challenge",
                    style = TextStyle(
                        color = goldText,
                        fontSize = 10.sp
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1
                )

                if (state.planId != null && state.lastPaidPeriodNumber != null && state.lastPaidLabel != null) {
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .background(darkPlateBg)
                            .cornerRadius(999.dp)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                            .clickable(
                                actionRunCallback<UndoLastPaidAction>(
                                    actionParametersOf(
                                        PlanIdKey to state.planId,
                                        PeriodNumberKey to state.lastPaidPeriodNumber
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Undo ${state.lastPaidLabel}",
                            style = TextStyle(
                                color = creamText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

class MarkDuePaidAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val planId = parameters[PlanIdKey] ?: return
        val periodNumber = parameters[PeriodNumberKey] ?: return
        val dao = SavingsDatabase.getInstance(context).savingsDao()
        dao.setEntryPaid(planId, periodNumber, true, System.currentTimeMillis())
        SavingsGlanceWidget().updateAll(context)
        // Instant push to Supabase when internet is available
        val app = context.applicationContext as? com.sanchay.savings.SanchayApplication
        val updated = dao.getPlanWithEntriesOnce(planId)
        val entry = updated?.entries?.firstOrNull { it.periodNumber == periodNumber }
        if (app != null && updated != null && entry != null) {
            app.supabaseSyncRepository.pushEntryInstant(updated.plan, entry)
        }
    }
}

class UndoLastPaidAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val planId = parameters[PlanIdKey] ?: return
        val periodNumber = parameters[PeriodNumberKey] ?: return
        val dao = SavingsDatabase.getInstance(context).savingsDao()
        dao.setEntryPaid(planId, periodNumber, false, null)
        SavingsGlanceWidget().updateAll(context)
        // Instant push to Supabase when internet is available
        val app = context.applicationContext as? com.sanchay.savings.SanchayApplication
        val updated = dao.getPlanWithEntriesOnce(planId)
        val entry = updated?.entries?.firstOrNull { it.periodNumber == periodNumber }
        if (app != null && updated != null && entry != null) {
            app.supabaseSyncRepository.pushEntryInstant(updated.plan, entry)
        }
    }
}

class SavingsGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SavingsGlanceWidget()
}

object SavingsGlanceWidgetUpdater {
    suspend fun updateAll(context: Context) {
        SavingsGlanceWidget().updateAll(context)
    }
}
