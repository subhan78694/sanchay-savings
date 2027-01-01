package com.sanchay.savings.domain

import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class FormulaType(
    val displayName: String,
    val shortLabel: String,
    val unitSingular: String,
    val unitShort: String,
    val periodCount: Int,
    val description: String,
    val defaultParameter: Long
) {
    MULTIPLIER(
        displayName = "Multiplier (365-Day)",
        shortLabel = "365d Standard",
        unitSingular = "Day",
        unitShort = "d",
        periodCount = 365,
        description = "Deposit day × multiplier daily. Starts tiny and ramps up smoothly.",
        defaultParameter = 1L
    ),
    REVERSE(
        displayName = "Reverse (365-Day)",
        shortLabel = "365d Reverse",
        unitSingular = "Day",
        unitShort = "d",
        periodCount = 365,
        description = "Deposit (366 − day) × multiplier daily. Front-load big days first.",
        defaultParameter = 2L
    ),
    WEEKLY_52(
        displayName = "52-Week Formula",
        shortLabel = "52-Week",
        unitSingular = "Week",
        unitShort = "w",
        periodCount = 52,
        description = "Deposit week × base amount every week for a year.",
        defaultParameter = 100L
    ),
    MONTHLY_SIP(
        displayName = "Monthly SIP",
        shortLabel = "12-Month SIP",
        unitSingular = "Month",
        unitShort = "m",
        periodCount = 12,
        description = "Fixed monthly deposit of ceil(target / 12) for 12 months.",
        defaultParameter = 1_00_000L
    );

    companion object {
        fun fromName(raw: String): FormulaType =
            entries.firstOrNull { it.name == raw } ?: MULTIPLIER
    }
}

object SavingsFormulas {
    const val SUM_1_TO_365: Long = 66_795L // 365 * 366 / 2
    const val SUM_1_TO_52: Long = 1_378L   // 52 * 53 / 2
    const val HIGH_BURDEN_DAILY_THRESHOLD: Long = 1_500L

    val multiplierPresets: List<Long> = listOf(1L, 2L, 5L, 10L)
    val weeklyBasePresets: List<Long> = listOf(100L, 200L)
    val monthlyTargetPresets: List<Long> = listOf(1_00_000L, 2_00_000L, 5_00_000L)

    fun calculateTarget(type: FormulaType, parameter: Long): Long {
        val safeParam = parameter.coerceAtLeast(1L)
        return when (type) {
            FormulaType.MULTIPLIER -> SUM_1_TO_365 * safeParam
            FormulaType.REVERSE -> SUM_1_TO_365 * safeParam
            FormulaType.WEEKLY_52 -> safeParam * 52L * 53L / 2L
            FormulaType.MONTHLY_SIP -> calculateMonthlyDeposit(safeParam) * 12L
        }
    }

    fun calculateMonthlyDeposit(targetAmount: Long): Long {
        val safeTarget = targetAmount.coerceAtLeast(12L)
        return (safeTarget + 11L) / 12L // Exact integer ceil(target / 12)
    }

    fun calculatePeriodAmount(type: FormulaType, parameter: Long, periodNumber: Int): Long {
        val safeParam = parameter.coerceAtLeast(1L)
        val p = periodNumber.coerceIn(1, type.periodCount)
        return when (type) {
            FormulaType.MULTIPLIER -> p.toLong() * safeParam
            FormulaType.REVERSE -> (366 - p).toLong() * safeParam
            FormulaType.WEEKLY_52 -> p.toLong() * safeParam
            FormulaType.MONTHLY_SIP -> calculateMonthlyDeposit(safeParam)
        }
    }

    fun calculateScheduledDate(type: FormulaType, startDate: LocalDate, periodNumber: Int): LocalDate {
        val offset = (periodNumber - 1).coerceAtLeast(0).toLong()
        return when (type) {
            FormulaType.MULTIPLIER, FormulaType.REVERSE -> startDate.plusDays(offset)
            FormulaType.WEEKLY_52 -> startDate.plusWeeks(offset)
            FormulaType.MONTHLY_SIP -> startDate.plusMonths(offset)
        }
    }

    fun formatFormulaBreakdown(type: FormulaType, parameter: Long, periodNumber: Int): String {
        val amount = calculatePeriodAmount(type, parameter, periodNumber)
        val formattedAmount = CurrencyFormatter.formatInr(amount)
        return when (type) {
            FormulaType.MULTIPLIER ->
                "Day $periodNumber × ${parameter} = $formattedAmount"
            FormulaType.REVERSE ->
                "(366 − $periodNumber) × ${parameter} = ${366 - periodNumber} × ${parameter} = $formattedAmount"
            FormulaType.WEEKLY_52 ->
                "Week $periodNumber × ${CurrencyFormatter.formatInr(parameter)} = $formattedAmount"
            FormulaType.MONTHLY_SIP ->
                "ceil(${CurrencyFormatter.formatInr(parameter)} ÷ 12) = $formattedAmount"
        }
    }

    fun parameterBadge(type: FormulaType, parameter: Long): String = when (type) {
        FormulaType.MULTIPLIER -> "${parameter}x"
        FormulaType.REVERSE -> "${parameter}x Rev"
        FormulaType.WEEKLY_52 -> "${CurrencyFormatter.formatInr(parameter)} base"
        FormulaType.MONTHLY_SIP -> "${CurrencyFormatter.formatCompactInr(parameter)} goal"
    }

    fun hasHighBurdenWarning(type: FormulaType, parameter: Long): Boolean = when (type) {
        FormulaType.MULTIPLIER, FormulaType.REVERSE -> parameter >= 5L
        else -> false
    }

    fun highBurdenWarningMessage(type: FormulaType, parameter: Long): String {
        val peak = calculatePeakPeriod(type, parameter)
        return when (type) {
            FormulaType.MULTIPLIER ->
                "Final-month deposits exceed ₹1,500/day (peak ${CurrencyFormatter.formatInr(peak.amount)} on Day ${peak.periodNumber})"
            FormulaType.REVERSE ->
                "Early-month deposits exceed ₹1,500/day (peak ${CurrencyFormatter.formatInr(peak.amount)} on Day ${peak.periodNumber})"
            else -> ""
        }
    }

    data class PeakPeriod(val periodNumber: Int, val amount: Long)

    fun calculatePeakPeriod(type: FormulaType, parameter: Long): PeakPeriod {
        return when (type) {
            FormulaType.MULTIPLIER -> PeakPeriod(365, calculatePeriodAmount(type, parameter, 365))
            FormulaType.REVERSE -> PeakPeriod(1, calculatePeriodAmount(type, parameter, 1))
            FormulaType.WEEKLY_52 -> PeakPeriod(52, calculatePeriodAmount(type, parameter, 52))
            FormulaType.MONTHLY_SIP -> PeakPeriod(1, calculatePeriodAmount(type, parameter, 1))
        }
    }

    data class GeneratedPeriod(
        val periodNumber: Int,
        val amount: Long,
        val scheduledDate: LocalDate
    )

    fun generateSchedule(
        type: FormulaType,
        parameter: Long,
        startDate: LocalDate
    ): List<GeneratedPeriod> {
        return (1..type.periodCount).map { period ->
            GeneratedPeriod(
                periodNumber = period,
                amount = calculatePeriodAmount(type, parameter, period),
                scheduledDate = calculateScheduledDate(type, startDate, period)
            )
        }
    }

    fun suggestPlanName(type: FormulaType, parameter: Long, year: Int): String = when (type) {
        FormulaType.MULTIPLIER -> "$year ${parameter}x Challenge"
        FormulaType.REVERSE -> "$year ${parameter}x Reverse"
        FormulaType.WEEKLY_52 -> "52-Week ${CurrencyFormatter.formatInr(parameter)} Boost"
        FormulaType.MONTHLY_SIP -> "${CurrencyFormatter.formatCompactInr(parameter)} SIP Goal"
    }

    fun periodDisplayLabel(type: FormulaType, periodNumber: Int): String =
        "${type.unitSingular} $periodNumber"

    private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.forLanguageTag("en-IN"))
    private val fullDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("en-IN"))

    fun formatShortDate(date: LocalDate): String = date.format(shortDateFormatter)
    fun formatFullDate(date: LocalDate): String = date.format(fullDateFormatter)
    fun monthShortName(month: Month): String =
        month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
}

data class PeriodProgressSnapshot(
    val periodNumber: Int,
    val amount: Long,
    val scheduledEpochDay: Long,
    val isPaid: Boolean,
    val paidAtMillis: Long?,
    val note: String
)

data class MonthlyBurdenBar(
    val monthNumber: Int,
    val label: String,
    val plannedAmount: Long,
    val paidAmount: Long,
    val paidCount: Int,
    val totalCount: Int
)

data class PlanStats(
    val savedAmount: Long,
    val targetAmount: Long,
    val remainingAmount: Long,
    val paidCount: Int,
    val totalCount: Int,
    val progressFraction: Float,
    val percentComplete: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val peakPeriodNumber: Int,
    val peakAmount: Long,
    val duePeriod: PeriodProgressSnapshot?,
    val nextPendingPeriod: PeriodProgressSnapshot?,
    val averagePaidAmount: Long,
    val monthlyBreakdown: List<MonthlyBurdenBar>,
    val cumulativePlannedPoints: List<Long>,
    val cumulativeActualPoints: List<Long>,
    val isCompleted: Boolean
)

object PlanStatsCalculator {
    val milestoneThresholds = listOf(25, 50, 75, 100)

    fun compute(
        formulaType: FormulaType,
        entries: List<PeriodProgressSnapshot>,
        targetAmount: Long,
        today: LocalDate = LocalDate.now()
    ): PlanStats {
        if (entries.isEmpty()) {
            return PlanStats(
                savedAmount = 0L,
                targetAmount = targetAmount,
                remainingAmount = targetAmount,
                paidCount = 0,
                totalCount = 0,
                progressFraction = 0f,
                percentComplete = 0,
                currentStreak = 0,
                longestStreak = 0,
                peakPeriodNumber = 1,
                peakAmount = 0L,
                duePeriod = null,
                nextPendingPeriod = null,
                averagePaidAmount = 0L,
                monthlyBreakdown = emptyList(),
                cumulativePlannedPoints = emptyList(),
                cumulativeActualPoints = emptyList(),
                isCompleted = false
            )
        }

        val sorted = entries.sortedBy { it.periodNumber }
        val totalTarget = sorted.sumOf { it.amount }.takeIf { it > 0L } ?: targetAmount
        val saved = sorted.filter { it.isPaid }.sumOf { it.amount }
        val remaining = (totalTarget - saved).coerceAtLeast(0L)
        val paidCount = sorted.count { it.isPaid }
        val totalCount = sorted.size
        val fraction = if (totalTarget > 0L) (saved.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f) else 0f
        val percent = (fraction * 100f).toInt().coerceIn(0, 100)
        val isCompleted = paidCount == totalCount && totalCount > 0

        // Peak burden (highest single deposit)
        val peakEntry = sorted.maxByOrNull { it.amount } ?: sorted.first()

        // Streak calculation:
        // Longest streak = max consecutive paid periods
        var longestStreak = 0
        var run = 0
        for (entry in sorted) {
            if (entry.isPaid) {
                run++
                if (run > longestStreak) longestStreak = run
            } else {
                run = 0
            }
        }

        // Current streak = consecutive paid periods ending at the latest paid period
        // (intuitive for both sequential and ahead-of-schedule savers)
        val lastPaidIndex = sorted.indexOfLast { it.isPaid }
        var currentStreak = 0
        if (lastPaidIndex >= 0) {
            for (i in lastPaidIndex downTo 0) {
                if (sorted[i].isPaid) currentStreak++ else break
            }
        }

        // Due period: scheduled for today or earliest overdue unpaid, else next upcoming unpaid
        val todayEpoch = today.toEpochDay()
        val exactToday = sorted.firstOrNull { it.scheduledEpochDay == todayEpoch }
        val nextPending = sorted.firstOrNull { !it.isPaid }
        val duePeriod = when {
            isCompleted -> null
            exactToday != null && !exactToday.isPaid -> exactToday
            else -> sorted.firstOrNull { !it.isPaid && it.scheduledEpochDay <= todayEpoch } ?: nextPending
        }

        val averagePaid = if (paidCount > 0) saved / paidCount else 0L

        // Monthly breakdown grouped by scheduled month
        val monthGroups = sorted.groupBy { LocalDate.ofEpochDay(it.scheduledEpochDay).monthValue }
            .toSortedMap()
        val monthlyBreakdown = monthGroups.map { (monthNum, group) ->
            MonthlyBurdenBar(
                monthNumber = monthNum,
                label = SavingsFormulas.monthShortName(Month.of(monthNum)),
                plannedAmount = group.sumOf { it.amount },
                paidAmount = group.filter { it.isPaid }.sumOf { it.amount },
                paidCount = group.count { it.isPaid },
                totalCount = group.size
            )
        }

        // Cumulative curve sampled cleanly (up to 36 points for smooth Canvas rendering)
        val plannedRunning = ArrayList<Long>(sorted.size)
        val actualRunning = ArrayList<Long>(sorted.size)
        var pSum = 0L
        var aSum = 0L
        for (e in sorted) {
            pSum += e.amount
            if (e.isPaid) aSum += e.amount
            plannedRunning.add(pSum)
            actualRunning.add(aSum)
        }

        val sampleIndices = if (sorted.size <= 36) {
            sorted.indices.toList()
        } else {
            val step = (sorted.size - 1) / 35f
            (0..35).map { (it * step).toInt().coerceIn(0, sorted.lastIndex) }.distinct()
        }

        val cumulativePlannedPoints = sampleIndices.map { plannedRunning[it] }
        val cumulativeActualPoints = sampleIndices.map { actualRunning[it] }

        return PlanStats(
            savedAmount = saved,
            targetAmount = totalTarget,
            remainingAmount = remaining,
            paidCount = paidCount,
            totalCount = totalCount,
            progressFraction = fraction,
            percentComplete = percent,
            currentStreak = currentStreak,
            longestStreak = longestStreak,
            peakPeriodNumber = peakEntry.periodNumber,
            peakAmount = peakEntry.amount,
            duePeriod = duePeriod,
            nextPendingPeriod = nextPending,
            averagePaidAmount = averagePaid,
            monthlyBreakdown = monthlyBreakdown,
            cumulativePlannedPoints = cumulativePlannedPoints,
            cumulativeActualPoints = cumulativeActualPoints,
            isCompleted = isCompleted
        )
    }

    /**
     * Returns the newly crossed milestone (25, 50, 75, or 100) if progress jumped past one
     * not yet celebrated, or null otherwise.
     */
    fun detectNewMilestone(percentComplete: Int, lastCelebratedPercent: Int): Int? {
        val reached = milestoneThresholds.filter { it <= percentComplete }.maxOrNull() ?: return null
        return if (reached > lastCelebratedPercent) reached else null
    }
}
