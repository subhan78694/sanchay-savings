package com.sanchay.savings.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SavingsFormulaTest {

    @Test
    fun `indian rupee formatting groups lakhs and crores accurately`() {
        assertEquals("₹0", CurrencyFormatter.formatInr(0))
        assertEquals("₹14", CurrencyFormatter.formatInr(14))
        assertEquals("₹999", CurrencyFormatter.formatInr(999))
        assertEquals("₹1,825", CurrencyFormatter.formatInr(1_825))
        assertEquals("₹66,795", CurrencyFormatter.formatInr(66_795))
        assertEquals("₹1,33,590", CurrencyFormatter.formatInr(133_590))
        assertEquals("₹1,37,800", CurrencyFormatter.formatInr(137_800))
        assertEquals("₹5,00,000", CurrencyFormatter.formatInr(500_000))
        assertEquals("₹1,00,00,000", CurrencyFormatter.formatInr(10_000_000))
    }

    @Test
    fun `compact rupee formatting produces clean short labels`() {
        assertEquals("₹14", CurrencyFormatter.formatCompactInr(14))
        assertEquals("₹1.8k", CurrencyFormatter.formatCompactInr(1_825))
        assertEquals("₹2k", CurrencyFormatter.formatCompactInr(2_000))
        assertEquals("₹12k", CurrencyFormatter.formatCompactInr(12_300))
        assertEquals("₹1.4L", CurrencyFormatter.formatCompactInr(137_800))
        assertEquals("₹5L", CurrencyFormatter.formatCompactInr(500_000))
    }

    @Test
    fun `multiplier 365 standard formula exact sums`() {
        val start = LocalDate.of(2027, 1, 1)
        listOf(1L, 2L, 5L, 10L).forEach { mult ->
            val schedule = SavingsFormulas.generateSchedule(FormulaType.MULTIPLIER, mult, start)
            assertEquals(365, schedule.size)
            assertEquals(mult, schedule.first().amount)
            assertEquals(365L * mult, schedule.last().amount)
            assertEquals(66_795L * mult, schedule.sumOf { it.amount })
            assertEquals(66_795L * mult, SavingsFormulas.calculateTarget(FormulaType.MULTIPLIER, mult))
        }
        assertFalse(SavingsFormulas.hasHighBurdenWarning(FormulaType.MULTIPLIER, 2L))
        assertTrue(SavingsFormulas.hasHighBurdenWarning(FormulaType.MULTIPLIER, 5L))
        assertTrue(SavingsFormulas.hasHighBurdenWarning(FormulaType.MULTIPLIER, 10L))
    }

    @Test
    fun `reverse 365 descending formula exact sums`() {
        val start = LocalDate.of(2027, 1, 1)
        val schedule = SavingsFormulas.generateSchedule(FormulaType.REVERSE, 2L, start)
        assertEquals(365, schedule.size)
        assertEquals(730L, schedule.first().amount) // (366 - 1) * 2
        assertEquals(2L, schedule.last().amount)    // (366 - 365) * 2
        assertEquals(133_590L, schedule.sumOf { it.amount })
        assertEquals(133_590L, SavingsFormulas.calculateTarget(FormulaType.REVERSE, 2L))
    }

    @Test
    fun `52-week formula exact sums`() {
        val start = LocalDate.of(2027, 1, 1)
        val schedule100 = SavingsFormulas.generateSchedule(FormulaType.WEEKLY_52, 100L, start)
        assertEquals(52, schedule100.size)
        assertEquals(100L, schedule100.first().amount)
        assertEquals(5_200L, schedule100.last().amount)
        assertEquals(137_800L, schedule100.sumOf { it.amount })
        assertEquals(137_800L, SavingsFormulas.calculateTarget(FormulaType.WEEKLY_52, 100L))
        assertEquals(275_600L, SavingsFormulas.calculateTarget(FormulaType.WEEKLY_52, 200L))
    }

    @Test
    fun `monthly sip formula uses exact integer ceiling division`() {
        assertEquals(8_334L, SavingsFormulas.calculateMonthlyDeposit(100_000L))
        assertEquals(16_667L, SavingsFormulas.calculateMonthlyDeposit(200_000L))
        assertEquals(41_667L, SavingsFormulas.calculateMonthlyDeposit(500_000L))
        val schedule = SavingsFormulas.generateSchedule(FormulaType.MONTHLY_SIP, 100_000L, LocalDate.of(2027, 1, 1))
        assertEquals(12, schedule.size)
        assertTrue(schedule.all { it.amount == 8_334L })
        assertEquals(100_008L, schedule.sumOf { it.amount })
    }

    @Test
    fun `streak and milestone detection work accurately`() {
        val today = LocalDate.of(2027, 1, 10)
        val entries = (1..12).map { p ->
            PeriodProgressSnapshot(
                periodNumber = p,
                amount = 100L,
                scheduledEpochDay = today.minusDays(10 - p.toLong()).toEpochDay(),
                isPaid = p in listOf(1, 2, 3, 5, 6),
                paidAtMillis = null,
                note = ""
            )
        }
        val stats = PlanStatsCalculator.compute(FormulaType.MONTHLY_SIP, entries, 1_200L, today)
        assertEquals(500L, stats.savedAmount)
        assertEquals(700L, stats.remainingAmount)
        assertEquals(5, stats.paidCount)
        assertEquals(2, stats.currentStreak)
        assertEquals(3, stats.longestStreak)
        assertEquals(25, PlanStatsCalculator.detectNewMilestone(stats.percentComplete, 0))
        assertNull(PlanStatsCalculator.detectNewMilestone(stats.percentComplete, 25))
        assertEquals(50, PlanStatsCalculator.detectNewMilestone(52, 25))
        assertEquals(100, PlanStatsCalculator.detectNewMilestone(100, 75))
    }

    @Test
    fun `backup json round-trip and csv formatting`() {
        val entries = listOf(
            BackupEntry(1, 2L, LocalDate.of(2027, 1, 1).toEpochDay(), true, 123456L, "First deposit"),
            BackupEntry(2, 4L, LocalDate.of(2027, 1, 2).toEpochDay(), false, null, "Note, with comma")
        )
        val envelope = BackupEnvelope(
            schemaVersion = 1,
            exportedAtMillis = 999999L,
            activePlanName = "2027 2x",
            plans = listOf(
                BackupPlan(
                    name = "2027 2x",
                    formulaType = FormulaType.MULTIPLIER.name,
                    parameter = 2L,
                    startDateEpochDay = LocalDate.of(2027, 1, 1).toEpochDay(),
                    totalPeriods = 2,
                    targetAmount = 6L,
                    createdAtMillis = 100L,
                    entries = entries
                )
            )
        )
        val encoded = BackupCodec.encodeJson(envelope)
        val decoded = BackupCodec.decodeJson(encoded)
        assertEquals(envelope, decoded)

        val csv = BackupCodec.encodeCsv("2027 2x", FormulaType.MULTIPLIER, 2L, entries)
        assertTrue(csv.contains("plan_name,formula,period"))
        assertTrue(csv.contains("PAID"))
        assertTrue(csv.contains("\"Note, with comma\""))
    }
}
