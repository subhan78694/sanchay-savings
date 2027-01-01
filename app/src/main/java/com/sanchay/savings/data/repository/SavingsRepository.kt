package com.sanchay.savings.data.repository

import android.content.Context
import com.sanchay.savings.data.db.DepositEntryEntity
import com.sanchay.savings.data.db.PlanWithEntries
import com.sanchay.savings.data.db.SavingsDao
import com.sanchay.savings.data.db.SavingsPlanEntity
import com.sanchay.savings.data.prefs.GridViewMode
import com.sanchay.savings.data.prefs.ThemeMode
import com.sanchay.savings.data.prefs.UserPreferences
import com.sanchay.savings.data.prefs.UserPreferencesRepository
import com.sanchay.savings.data.remote.SupabaseSyncRepository
import com.sanchay.savings.domain.BackupCodec
import com.sanchay.savings.domain.BackupEntry
import com.sanchay.savings.domain.BackupEnvelope
import com.sanchay.savings.domain.BackupPlan
import com.sanchay.savings.domain.FormulaType
import com.sanchay.savings.domain.PlanStatsCalculator
import com.sanchay.savings.domain.SavingsFormulas
import com.sanchay.savings.widget.SavingsGlanceWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.time.LocalDate

class SavingsRepository(
    private val context: Context,
    private val dao: SavingsDao,
    val preferences: UserPreferencesRepository,
    val supabaseSync: SupabaseSyncRepository? = null,
    private val syncScope: CoroutineScope? = null
) {
    private fun dispatchInstantSync(block: suspend SupabaseSyncRepository.() -> Unit) {
        val sync = supabaseSync ?: return
        val scope = syncScope
        if (scope != null) {
            scope.launch { sync.block() }
        }
    }
    val plansFlow: Flow<List<PlanWithEntries>> = dao.observeAllPlansWithEntries()
    val preferencesFlow: Flow<UserPreferences> = preferences.preferencesFlow

    suspend fun seedDefaultsIfEmpty() {
        val prefs = preferences.getPreferencesOnce()
        // Never re-seed sample plans if already seeded, signed in, or onboarding finished
        if (prefs.seededInitialPlans || prefs.supabaseSession.isSignedIn || prefs.onboardingCompleted) return
        if (dao.countPlans() > 0) {
            preferences.markSeeded()
            return
        }

        val today = LocalDate.now()
        val firstPlanId = createPlanInternal(
            name = "${today.year} 2x Challenge",
            formulaType = FormulaType.MULTIPLIER,
            parameter = 2L,
            startDate = today
        )
        createPlanInternal(
            name = "52-Week Flex Goal",
            formulaType = FormulaType.WEEKLY_52,
            parameter = 100L,
            startDate = today
        )
        preferences.setActivePlanId(firstPlanId)
        preferences.markSeeded()
        refreshWidgets()
    }

    suspend fun createPlan(
        name: String,
        formulaType: FormulaType,
        parameter: Long,
        startDate: LocalDate,
        selectImmediately: Boolean = true
    ): Long {
        val id = createPlanInternal(name, formulaType, parameter, startDate)
        if (selectImmediately) {
            preferences.setActivePlanId(id)
        }
        dao.getPlanWithEntriesOnce(id)?.let { created ->
            dispatchInstantSync { pushPlanInstant(created) }
        }
        refreshWidgets()
        return id
    }

    private suspend fun createPlanInternal(
        name: String,
        formulaType: FormulaType,
        parameter: Long,
        startDate: LocalDate
    ): Long {
        val safeParam = parameter.coerceAtLeast(1L)
        val schedule = SavingsFormulas.generateSchedule(formulaType, safeParam, startDate)
        val target = schedule.sumOf { it.amount }
        val plan = SavingsPlanEntity(
            name = name.trim().ifEmpty { SavingsFormulas.suggestPlanName(formulaType, safeParam, startDate.year) },
            formulaType = formulaType.name,
            parameter = safeParam,
            startDateEpochDay = startDate.toEpochDay(),
            totalPeriods = formulaType.periodCount,
            targetAmount = target,
            createdAtMillis = System.currentTimeMillis()
        )
        return dao.createPlanWithEntries(plan) { planId ->
            schedule.map {
                DepositEntryEntity(
                    planId = planId,
                    periodNumber = it.periodNumber,
                    amount = it.amount,
                    scheduledEpochDay = it.scheduledDate.toEpochDay(),
                    isPaid = false,
                    paidAtMillis = null,
                    note = ""
                )
            }
        }
    }

    suspend fun duplicatePlan(source: PlanWithEntries): Long {
        val today = LocalDate.now()
        val newId = createPlanInternal(
            name = "${source.plan.name} (Copy)",
            formulaType = source.plan.parsedFormulaType,
            parameter = source.plan.parameter,
            startDate = LocalDate.ofEpochDay(source.plan.startDateEpochDay).takeIf { it.year >= 2000 } ?: today
        )
        dao.getPlanWithEntriesOnce(newId)?.let { duplicated ->
            dispatchInstantSync { pushPlanInstant(duplicated) }
        }
        refreshWidgets()
        return newId
    }

    suspend fun deletePlan(planId: Long) {
        val remoteId = dao.getPlanWithEntriesOnce(planId)?.plan?.remoteId
        dao.deletePlanById(planId)
        preferences.setCelebratedMilestone(planId, 0)
        val remaining = dao.getAllPlansWithEntriesOnce()
        val active = preferences.getPreferencesOnce().activePlanId
        if (active == planId) {
            remaining.firstOrNull()?.let { preferences.setActivePlanId(it.plan.id) }
        }
        if (!remoteId.isNullOrBlank()) {
            dispatchInstantSync { deletePlanInstant(remoteId) }
        }
        refreshWidgets()
    }

    suspend fun selectActivePlan(planId: Long) {
        preferences.setActivePlanId(planId)
        refreshWidgets()
    }

    /**
     * Updates paid state of a single period and returns the newly reached milestone
     * percentage (25, 50, 75, or 100) if one was crossed, or null otherwise.
     */
    suspend fun setEntryPaid(
        planId: Long,
        periodNumber: Int,
        isPaid: Boolean
    ): Int? {
        val timestamp = if (isPaid) System.currentTimeMillis() else null
        dao.setEntryPaid(planId, periodNumber, isPaid, timestamp)

        val updated = dao.getPlanWithEntriesOnce(planId) ?: return null
        updated.entries.firstOrNull { it.periodNumber == periodNumber }?.let { entry ->
            dispatchInstantSync { pushEntryInstant(updated.plan, entry) }
        }
        val stats = PlanStatsCalculator.compute(
            formulaType = updated.plan.parsedFormulaType,
            entries = updated.entries.map { it.toSnapshot() },
            targetAmount = updated.plan.targetAmount
        )

        val prefs = preferences.getPreferencesOnce()
        val lastCelebrated = prefs.celebratedMilestones[planId] ?: 0
        val resultMilestone = if (isPaid) {
            val newlyCrossed = PlanStatsCalculator.detectNewMilestone(stats.percentComplete, lastCelebrated)
            if (newlyCrossed != null) {
                preferences.setCelebratedMilestone(planId, newlyCrossed)
            }
            newlyCrossed
        } else {
            // Allow re-celebrating a milestone if user drops back below it
            val highestRemaining = PlanStatsCalculator.milestoneThresholds
                .filter { it <= stats.percentComplete }
                .maxOrNull() ?: 0
            if (highestRemaining < lastCelebrated) {
                preferences.setCelebratedMilestone(planId, highestRemaining)
            }
            null
        }

        refreshWidgets()
        return resultMilestone
    }

    suspend fun updateEntryNote(planId: Long, periodNumber: Int, note: String) {
        dao.updateEntryNote(planId, periodNumber, note)
        val updated = dao.getPlanWithEntriesOnce(planId) ?: return
        updated.entries.firstOrNull { it.periodNumber == periodNumber }?.let { entry ->
            dispatchInstantSync { pushEntryInstant(updated.plan, entry) }
        }
    }

    /**
     * Resets all entries of a plan to unpaid and returns the previous snapshot for Undo.
     */
    suspend fun resetPlan(planId: Long): List<DepositEntryEntity> {
        val snapshot = dao.getPlanWithEntriesOnce(planId)?.entries.orEmpty()
        dao.resetPlanEntries(planId)
        preferences.setCelebratedMilestone(planId, 0)
        dao.getPlanWithEntriesOnce(planId)?.let { reset ->
            dispatchInstantSync { pushPlanInstant(reset) }
        }
        refreshWidgets()
        return snapshot
    }

    suspend fun restoreEntries(planId: Long, snapshot: List<DepositEntryEntity>) {
        dao.restoreEntries(snapshot)
        val updated = dao.getPlanWithEntriesOnce(planId)
        if (updated != null) {
            dispatchInstantSync { pushPlanInstant(updated) }
            val stats = PlanStatsCalculator.compute(
                updated.plan.parsedFormulaType,
                updated.entries.map { it.toSnapshot() },
                updated.plan.targetAmount
            )
            val highest = PlanStatsCalculator.milestoneThresholds
                .filter { it <= stats.percentComplete }
                .maxOrNull() ?: 0
            preferences.setCelebratedMilestone(planId, highest)
        }
        refreshWidgets()
    }

    suspend fun buildJsonBackup(): String {
        val all = dao.getAllPlansWithEntriesOnce()
        val prefs = preferences.getPreferencesOnce()
        val activeName = all.firstOrNull { it.plan.id == prefs.activePlanId }?.plan?.name
        val envelope = BackupEnvelope(
            schemaVersion = 1,
            exportedAtMillis = System.currentTimeMillis(),
            activePlanName = activeName,
            plans = all.map { p ->
                BackupPlan(
                    name = p.plan.name,
                    formulaType = p.plan.formulaType,
                    parameter = p.plan.parameter,
                    startDateEpochDay = p.plan.startDateEpochDay,
                    totalPeriods = p.plan.totalPeriods,
                    targetAmount = p.plan.targetAmount,
                    createdAtMillis = p.plan.createdAtMillis,
                    entries = p.entries.sortedBy { it.periodNumber }.map { e ->
                        BackupEntry(
                            periodNumber = e.periodNumber,
                            amount = e.amount,
                            scheduledEpochDay = e.scheduledEpochDay,
                            isPaid = e.isPaid,
                            paidAtMillis = e.paidAtMillis,
                            note = e.note
                        )
                    }
                )
            }
        )
        return BackupCodec.encodeJson(envelope)
    }

    suspend fun buildCsvForPlan(planId: Long): String {
        val p = dao.getPlanWithEntriesOnce(planId) ?: return ""
        return BackupCodec.encodeCsv(
            planName = p.plan.name,
            formulaType = p.plan.parsedFormulaType,
            parameter = p.plan.parameter,
            entries = p.entries.map { e ->
                BackupEntry(
                    periodNumber = e.periodNumber,
                    amount = e.amount,
                    scheduledEpochDay = e.scheduledEpochDay,
                    isPaid = e.isPaid,
                    paidAtMillis = e.paidAtMillis,
                    note = e.note
                )
            }
        )
    }

    suspend fun importJsonBackup(rawJson: String): Int {
        val envelope = BackupCodec.decodeJson(rawJson)
        var importedCount = 0
        var lastId: Long? = null
        var activeImportedId: Long? = null

        for (bp in envelope.plans) {
            val formula = FormulaType.fromName(bp.formulaType)
            val entity = SavingsPlanEntity(
                name = bp.name.trim().ifEmpty { "Imported Plan" },
                formulaType = formula.name,
                parameter = bp.parameter.coerceAtLeast(1L),
                startDateEpochDay = bp.startDateEpochDay,
                totalPeriods = bp.entries.size.takeIf { it > 0 } ?: formula.periodCount,
                targetAmount = bp.entries.sumOf { it.amount }.takeIf { it > 0L } ?: bp.targetAmount,
                createdAtMillis = System.currentTimeMillis() + importedCount
            )
            val newId = dao.createPlanWithEntries(entity) { planId ->
                bp.entries.map { be ->
                    DepositEntryEntity(
                        planId = planId,
                        periodNumber = be.periodNumber,
                        amount = be.amount,
                        scheduledEpochDay = be.scheduledEpochDay,
                        isPaid = be.isPaid,
                        paidAtMillis = be.paidAtMillis,
                        note = be.note
                    )
                }
            }
            lastId = newId
            if (bp.name == envelope.activePlanName) {
                activeImportedId = newId
            }
            dao.getPlanWithEntriesOnce(newId)?.let { imported ->
                dispatchInstantSync { pushPlanInstant(imported) }
            }
            importedCount++
        }

        val targetActive = activeImportedId ?: lastId
        if (targetActive != null) {
            preferences.setActivePlanId(targetActive)
        }
        refreshWidgets()
        return importedCount
    }

    suspend fun getActivePlanOnce(): PlanWithEntries? {
        val all = dao.getAllPlansWithEntriesOnce()
        if (all.isEmpty()) return null
        val activeId = preferences.getPreferencesOnce().activePlanId
        return all.firstOrNull { it.plan.id == activeId } ?: all.first()
    }

    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setUseDynamicColors(enabled: Boolean) = preferences.setUseDynamicColors(enabled)
    suspend fun setSoundEnabled(enabled: Boolean) = preferences.setSoundEnabled(enabled)
    suspend fun setGridViewMode(mode: GridViewMode) = preferences.setGridViewMode(mode)
    suspend fun setGridColumns365(cols: Int) = preferences.setGridColumns365(cols)
    suspend fun setReminderSettings(enabled: Boolean, hour: Int, minute: Int) =
        preferences.setReminderSettings(enabled, hour, minute)

    suspend fun refreshWidgets() {
        runCatching { SavingsGlanceWidgetUpdater.updateAll(context) }
    }
}
