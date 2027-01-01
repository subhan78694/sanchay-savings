package com.sanchay.savings.ui

import android.app.Application
import android.net.Uri
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sanchay.savings.SanchayApplication
import com.sanchay.savings.data.db.DepositEntryEntity
import com.sanchay.savings.data.db.PlanWithEntries
import com.sanchay.savings.data.db.SavingsPlanEntity
import com.sanchay.savings.data.prefs.GridViewMode
import com.sanchay.savings.data.prefs.ThemeMode
import com.sanchay.savings.data.prefs.UserPreferences
import androidx.compose.runtime.Immutable
import com.sanchay.savings.data.remote.AuthSignUpResult
import com.sanchay.savings.data.remote.SupabaseSyncRepository
import com.sanchay.savings.ui.screens.EmailConfirmScreenState
import kotlinx.coroutines.flow.flowOn
import com.sanchay.savings.domain.FormulaType
import com.sanchay.savings.domain.PlanStats
import com.sanchay.savings.domain.PlanStatsCalculator
import com.sanchay.savings.reminder.NotificationHelper
import com.sanchay.savings.reminder.ReminderScheduler
import com.sanchay.savings.sync.CloudSyncScheduler
import com.sanchay.savings.util.ChimePlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class AppDestination(val route: String, val label: String) {
    TRACK("track", "Track"),
    PLANS("plans", "Plans"),
    INSIGHTS("insights", "Insights")
}

enum class StatusFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    PAID("Paid")
}

@Immutable
data class PlanUiModel(
    val plan: SavingsPlanEntity,
    val entries: List<DepositEntryEntity>,
    val stats: PlanStats
)

@Immutable
data class CelebrationEvent(
    val triggerId: Long,
    val milestonePercent: Int,
    val planName: String
)

sealed interface UiMessage {
    data class Info(val text: String) : UiMessage
    data class UndoReset(val planId: Long, val planName: String, val snapshot: List<DepositEntryEntity>) : UiMessage
    data class UndoPayment(val planId: Long, val periodNumber: Int, val label: String) : UiMessage
}

@Immutable
data class MainUiState(
    val isLoading: Boolean = true,
    val plans: List<PlanUiModel> = emptyList(),
    val activePlan: PlanUiModel? = null,
    val preferences: UserPreferences = UserPreferences(),
    val statusFilter: StatusFilter = StatusFilter.ALL,
    val selectedMonthFilter: Int? = null, // 1..12 or null = All months
    val selectedEntryKey: Pair<Long, Int>? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SanchayApplication
    private val repository = app.repository
    private val supabaseSync = app.supabaseSyncRepository

    private val statusFilterFlow = MutableStateFlow(StatusFilter.ALL)
    private val monthFilterFlow = MutableStateFlow<Int?>(null)
    private val selectedEntryKeyFlow = MutableStateFlow<Pair<Long, Int>?>(null)

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError

    private val _authNotice = MutableStateFlow<String?>(null)
    val authNotice: StateFlow<String?> = _authNotice

    private val _needsConfirmationEmail = MutableStateFlow<String?>(null)
    val needsConfirmationEmail: StateFlow<String?> = _needsConfirmationEmail

    private val _emailConfirmState = MutableStateFlow<EmailConfirmScreenState?>(null)
    val emailConfirmState: StateFlow<EmailConfirmScreenState?> = _emailConfirmState

    private var lastAutoSyncMillis = 0L

    private val _celebration = MutableStateFlow<CelebrationEvent?>(null)
    val celebration: StateFlow<CelebrationEvent?> = _celebration

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    // Off-main-thread stats computation: filter/theme/sync updates never re-sort 365 days!
    private val computedPlansFlow = repository.plansFlow
        .combine(MutableStateFlow(Unit)) { plansWithEntries, _ ->
            val today = LocalDate.now()
            plansWithEntries.map { pwe ->
                val sortedEntries = pwe.entries.sortedBy { it.periodNumber }
                PlanUiModel(
                    plan = pwe.plan,
                    entries = sortedEntries,
                    stats = PlanStatsCalculator.compute(
                        formulaType = pwe.plan.parsedFormulaType,
                        entries = sortedEntries.map { it.toSnapshot() },
                        targetAmount = pwe.plan.targetAmount,
                        today = today
                    )
                )
            }
        }
        .flowOn(Dispatchers.Default)

    val uiState: StateFlow<MainUiState> = combine(
        computedPlansFlow,
        repository.preferencesFlow,
        statusFilterFlow,
        monthFilterFlow,
        selectedEntryKeyFlow
    ) { uiPlans, prefs, statusFilter, monthFilter, selectedKey ->
        val active = uiPlans.firstOrNull { it.plan.id == prefs.activePlanId } ?: uiPlans.firstOrNull()
        MainUiState(
            isLoading = false,
            plans = uiPlans,
            activePlan = active,
            preferences = prefs,
            statusFilter = statusFilter,
            selectedMonthFilter = if (active?.plan?.parsedFormulaType == FormulaType.MULTIPLIER ||
                active?.plan?.parsedFormulaType == FormulaType.REVERSE
            ) monthFilter else null,
            selectedEntryKey = selectedKey
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            repository.seedDefaultsIfEmpty()
            val prefs = repository.preferences.getPreferencesOnce()
            if (prefs.supabaseSession.isSignedIn) {
                CloudSyncScheduler.schedulePeriodic(getApplication())
            }
        }
    }

    fun onAppResumed() {
        val session = uiState.value.preferences.supabaseSession
        if (!session.isSignedIn || _isSyncing.value) return
        val now = System.currentTimeMillis()
        if (now - lastAutoSyncMillis < 20_000L) return
        lastAutoSyncMillis = now
        viewModelScope.launch {
            supabaseSync.syncAll().onSuccess {
                repository.refreshWidgets()
            }
        }
    }

    fun handleEmailConfirmationDeepLink(uriString: String) {
        viewModelScope.launch {
            _emailConfirmState.value = EmailConfirmScreenState.Verifying
            supabaseSync.handleConfirmationDeepLink(uriString)
                .onSuccess { outcome ->
                    when (outcome) {
                        is SupabaseSyncRepository.ConfirmDeepLinkOutcome.SignedIn -> {
                            _needsConfirmationEmail.value = null
                            CloudSyncScheduler.schedulePeriodic(getApplication())
                            replaceLocalFromSupabaseInternal("Email verified")
                            _emailConfirmState.value = EmailConfirmScreenState.Verified(
                                email = outcome.session.userEmail,
                                autoSignedIn = true,
                                subtitle = "Your email is verified and cloud auto-sync is now active. Redirecting straight into your passbook…"
                            )
                        }
                        is SupabaseSyncRepository.ConfirmDeepLinkOutcome.VerifiedNeedsSignIn -> {
                            _needsConfirmationEmail.value = null
                            _emailConfirmState.value = EmailConfirmScreenState.Verified(
                                email = "",
                                autoSignedIn = false,
                                subtitle = outcome.message
                            )
                        }
                    }
                }
                .onFailure { err ->
                    _emailConfirmState.value = EmailConfirmScreenState.Failed(
                        err.localizedMessage ?: "Confirmation link expired or invalid. Request a new one from Sign In."
                    )
                }
        }
    }

    fun dismissEmailConfirmationScreen() {
        _emailConfirmState.value = null
    }

    fun skipOnboardingOffline() {
        viewModelScope.launch {
            repository.preferences.setOnboardingCompleted(true)
        }
    }

    fun selectStatusFilter(filter: StatusFilter) {
        statusFilterFlow.value = filter
    }

    fun selectMonthFilter(month: Int?) {
        monthFilterFlow.value = month
    }

    fun openEntryDetail(planId: Long, periodNumber: Int) {
        selectedEntryKeyFlow.value = planId to periodNumber
    }

    fun closeEntryDetail() {
        selectedEntryKeyFlow.value = null
    }

    fun selectActivePlan(planId: Long) {
        monthFilterFlow.value = null
        viewModelScope.launch {
            repository.selectActivePlan(planId)
        }
    }

    fun createPlan(
        name: String,
        formulaType: FormulaType,
        parameter: Long,
        startDate: LocalDate
    ) {
        viewModelScope.launch {
            repository.createPlan(name, formulaType, parameter, startDate, selectImmediately = true)
            statusFilterFlow.value = StatusFilter.ALL
            monthFilterFlow.value = null
            _messages.tryEmit(UiMessage.Info("Created \"$name\""))
        }
    }

    fun duplicatePlan(planModel: PlanUiModel) {
        viewModelScope.launch {
            repository.duplicatePlan(PlanWithEntries(planModel.plan, planModel.entries))
            _messages.tryEmit(UiMessage.Info("Duplicated \"${planModel.plan.name}\""))
        }
    }

    fun deletePlan(planModel: PlanUiModel) {
        viewModelScope.launch {
            repository.deletePlan(planModel.plan.id)
            _messages.tryEmit(UiMessage.Info("Deleted \"${planModel.plan.name}\""))
        }
    }

    fun setEntryPaid(
        planId: Long,
        periodNumber: Int,
        isPaid: Boolean,
        showUndoSnackbar: Boolean = false,
        periodLabel: String = ""
    ) {
        viewModelScope.launch {
            val crossedMilestone = repository.setEntryPaid(planId, periodNumber, isPaid)
            if (crossedMilestone != null) {
                val planName = uiState.value.plans.firstOrNull { it.plan.id == planId }?.plan?.name ?: "Challenge"
                triggerCelebration(crossedMilestone, planName)
            } else if (showUndoSnackbar && isPaid && periodLabel.isNotEmpty()) {
                _messages.tryEmit(UiMessage.UndoPayment(planId, periodNumber, periodLabel))
            }
        }
    }

    fun toggleEntryPaid(plan: SavingsPlanEntity, entry: DepositEntryEntity) {
        setEntryPaid(
            planId = plan.id,
            periodNumber = entry.periodNumber,
            isPaid = !entry.isPaid,
            showUndoSnackbar = !entry.isPaid,
            periodLabel = "${plan.parsedFormulaType.unitSingular} ${entry.periodNumber}"
        )
    }

    fun updateEntryNote(planId: Long, periodNumber: Int, note: String) {
        viewModelScope.launch {
            repository.updateEntryNote(planId, periodNumber, note)
        }
    }

    fun resetPlan(planModel: PlanUiModel) {
        viewModelScope.launch {
            val snapshot = repository.resetPlan(planModel.plan.id)
            _messages.tryEmit(
                UiMessage.UndoReset(
                    planId = planModel.plan.id,
                    planName = planModel.plan.name,
                    snapshot = snapshot
                )
            )
        }
    }

    fun undoReset(planId: Long, snapshot: List<DepositEntryEntity>) {
        viewModelScope.launch {
            repository.restoreEntries(planId, snapshot)
            _messages.tryEmit(UiMessage.Info("Progress restored"))
        }
    }

    fun triggerCelebration(milestonePercent: Int, planName: String) {
        _celebration.value = CelebrationEvent(
            triggerId = System.nanoTime(),
            milestonePercent = milestonePercent,
            planName = planName
        )
        if (uiState.value.preferences.soundEnabled) {
            viewModelScope.launch { ChimePlayer.playMilestoneChime() }
        }
    }

    fun clearCelebration() {
        _celebration.update { null }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setUseDynamicColors(enabled: Boolean) {
        viewModelScope.launch { repository.setUseDynamicColors(enabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSoundEnabled(enabled)
            if (enabled) {
                ChimePlayer.playMilestoneChime()
            }
        }
    }

    fun setGridViewMode(mode: GridViewMode) {
        viewModelScope.launch { repository.setGridViewMode(mode) }
    }

    fun toggleGridColumns365() {
        val next = if (uiState.value.preferences.gridColumns365 == 5) 7 else 5
        viewModelScope.launch { repository.setGridColumns365(next) }
    }

    fun setReminderSettings(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setReminderSettings(enabled, hour, minute)
            if (enabled) {
                ReminderScheduler.schedule(getApplication(), hour, minute)
                _messages.tryEmit(
                    UiMessage.Info(
                        "Daily smart reminder set for %02d:%02d".format(hour, minute)
                    )
                )
            } else {
                ReminderScheduler.cancel(getApplication())
                _messages.tryEmit(UiMessage.Info("Reminders turned off"))
            }
        }
    }

    fun sendTestNotification() {
        val active = uiState.value.activePlan
        val title = active?.let { "${it.plan.name}: Test Reminder" } ?: "Sanchay Reminder"
        val body = "Smart reminders are working! Paid slots are automatically skipped."
        NotificationHelper.showDepositReminder(getApplication(), title, body)
        _messages.tryEmit(UiMessage.Info("Test notification sent"))
    }

    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val jsonText = repository.buildJsonBackup()
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(jsonText.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open output file")
                }
            }.onSuccess {
                _messages.tryEmit(UiMessage.Info("JSON backup exported"))
            }.onFailure { err ->
                _messages.tryEmit(UiMessage.Info("Export failed: ${err.localizedMessage}"))
            }
        }
    }

    fun exportCsvToUri(uri: Uri) {
        val active = uiState.value.activePlan ?: return
        viewModelScope.launch {
            runCatching {
                val csvText = repository.buildCsvForPlan(active.plan.id)
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csvText.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open output file")
                }
            }.onSuccess {
                _messages.tryEmit(UiMessage.Info("CSV exported for ${active.plan.name}"))
            }.onFailure { err ->
                _messages.tryEmit(UiMessage.Info("CSV export failed: ${err.localizedMessage}"))
            }
        }
    }

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("Could not read selected file")
                }
                repository.importJsonBackup(raw)
            }.onSuccess { count ->
                _messages.tryEmit(UiMessage.Info("Imported $count challenge${if (count == 1) "" else "s"}"))
            }.onFailure { err ->
                _messages.tryEmit(UiMessage.Info("Import failed: ${err.localizedMessage}"))
            }
        }
    }

    fun clearSyncFeedback() {
        _syncError.value = null
        _authNotice.value = null
    }

    fun clearSyncError() {
        _syncError.value = null
        _authNotice.value = null
    }

    fun supabaseSignIn(email: String, password: String) {
        val cleanEmail = email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _syncError.value = "Please enter a valid email address."
            return
        }
        if (password.length < 6) {
            _syncError.value = "Password must be at least 6 characters."
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            _authNotice.value = null
            supabaseSync.signIn(cleanEmail, password)
                .onSuccess {
                    _needsConfirmationEmail.value = null
                    CloudSyncScheduler.schedulePeriodic(getApplication())
                    replaceLocalFromSupabaseInternal("Signed in")
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Sign in failed"
                    _syncError.value = msg
                    if (msg.contains("not confirmed", ignoreCase = true)) {
                        _needsConfirmationEmail.value = cleanEmail
                    }
                }
            _isSyncing.value = false
        }
    }

    fun supabaseSignUp(email: String, password: String, confirmPassword: String = password) {
        val cleanEmail = email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _syncError.value = "Please enter a valid email address."
            return
        }
        if (password.length < 6) {
            _syncError.value = "Password must be at least 6 characters."
            return
        }
        if (password != confirmPassword) {
            _syncError.value = "Passwords do not match."
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            _authNotice.value = null
            supabaseSync.signUp(cleanEmail, password)
                .onSuccess { outcome ->
                    when (outcome) {
                        is AuthSignUpResult.SignedIn -> {
                            _needsConfirmationEmail.value = null
                            CloudSyncScheduler.schedulePeriodic(getApplication())
                            replaceLocalFromSupabaseInternal("Account created")
                        }
                        is AuthSignUpResult.NeedsConfirmation -> {
                            _needsConfirmationEmail.value = outcome.email
                            _authNotice.value = "Confirmation link sent to ${outcome.email}. Tap it in your email (check spam too), then sign in below."
                        }
                    }
                }
                .onFailure { err ->
                    _syncError.value = err.localizedMessage ?: "Sign up failed"
                }
            _isSyncing.value = false
        }
    }

    fun supabaseSendPasswordReset(email: String) {
        val cleanEmail = email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _syncError.value = "Enter your email address above first to reset your password."
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            _authNotice.value = null
            supabaseSync.sendPasswordReset(cleanEmail)
                .onSuccess {
                    _authNotice.value = "Password reset link sent to $cleanEmail."
                }
                .onFailure { err ->
                    _syncError.value = err.localizedMessage ?: "Could not send password reset email."
                }
            _isSyncing.value = false
        }
    }

    fun supabaseResendConfirmation(email: String) {
        val cleanEmail = email.trim().lowercase()
        if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            _syncError.value = "Enter a valid email address first."
            return
        }
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            _authNotice.value = null
            supabaseSync.resendConfirmation(cleanEmail)
                .onSuccess {
                    _authNotice.value = "Confirmation email re-sent to $cleanEmail."
                }
                .onFailure { err ->
                    _syncError.value = err.localizedMessage ?: "Could not resend confirmation email."
                }
            _isSyncing.value = false
        }
    }

    fun supabaseSyncNow() {
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            syncWithSupabaseInternal()
            _isSyncing.value = false
        }
    }

    private suspend fun replaceLocalFromSupabaseInternal(actionLabel: String) {
        supabaseSync.replaceLocalWithSupabaseOnLogin()
            .onSuccess { summary ->
                repository.refreshWidgets()
                val text = when {
                    summary.pulledPlans > 0 ->
                        "$actionLabel · Loaded ${summary.pulledPlans} plan${if (summary.pulledPlans == 1) "" else "s"} from Supabase"
                    summary.pushedPlans > 0 ->
                        "$actionLabel · Synced ${summary.pushedPlans} plan${if (summary.pushedPlans == 1) "" else "s"} to Supabase"
                    else ->
                        "$actionLabel · Sample data cleared. Ready for your first challenge!"
                }
                _messages.tryEmit(UiMessage.Info(text))
            }
            .onFailure { err ->
                _syncError.value = err.localizedMessage ?: "Failed to load data from Supabase"
            }
    }

    private suspend fun syncWithSupabaseInternal() {
        supabaseSync.syncAll()
            .onSuccess { summary ->
                repository.refreshWidgets()
                val pulledNote = if (summary.pulledPlans > 0) " · pulled ${summary.pulledPlans}" else ""
                _messages.tryEmit(
                    UiMessage.Info("Cloud synced ${summary.pushedPlans} plan${if (summary.pushedPlans == 1) "" else "s"}$pulledNote")
                )
            }
            .onFailure { err ->
                _syncError.value = err.localizedMessage ?: "Sync failed"
            }
    }

    fun supabaseSignOut() {
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            CloudSyncScheduler.cancel(getApplication())
            supabaseSync.signOut()
            _isSyncing.value = false
            _messages.tryEmit(UiMessage.Info("Signed out of Supabase"))
        }
    }
}
