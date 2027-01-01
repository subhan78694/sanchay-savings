package com.sanchay.savings.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sanchay.savings.ui.components.ConfettiCelebrationOverlay
import com.sanchay.savings.ui.components.CreatePlanSheet
import com.sanchay.savings.ui.components.DepositDetailSheet
import com.sanchay.savings.ui.components.DestructiveResetDialog
import com.sanchay.savings.ui.components.PlanSwitcherSheet
import com.sanchay.savings.ui.components.skeuoDeskBackground
import com.sanchay.savings.ui.components.skeuoInsetWell
import com.sanchay.savings.ui.components.skeuoRaisedCard
import com.sanchay.savings.ui.screens.EmailConfirmedScreen
import com.sanchay.savings.ui.screens.InsightsScreen
import com.sanchay.savings.ui.screens.PlansScreen
import com.sanchay.savings.ui.screens.TrackScreen
import com.sanchay.savings.ui.screens.WelcomeScreen
import com.sanchay.savings.ui.theme.LocalReducedMotion
import com.sanchay.savings.ui.theme.SanchayTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SanchayApp(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val celebration by viewModel.celebration.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncError by viewModel.syncError.collectAsStateWithLifecycle()
    val authNotice by viewModel.authNotice.collectAsStateWithLifecycle()
    val needsConfirmationEmail by viewModel.needsConfirmationEmail.collectAsStateWithLifecycle()
    val emailConfirmState by viewModel.emailConfirmState.collectAsStateWithLifecycle()
    val reducedMotion = LocalReducedMotion.current

    // Dedicated Email Confirmed screen after clicking verification link in email
    emailConfirmState?.let { confirmState ->
        EmailConfirmedScreen(
            state = confirmState,
            onContinue = viewModel::dismissEmailConfirmationScreen,
            modifier = modifier
        )
        return
    }

    // Show Welcome Screen on first open until user signs in or skips offline
    if (uiState.isLoading) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .skeuoDeskBackground()
        )
        return
    }

    if (!uiState.preferences.onboardingCompleted && !uiState.preferences.supabaseSession.isSignedIn) {
        WelcomeScreen(
            isBusy = isSyncing,
            errorMessage = syncError,
            noticeMessage = authNotice,
            needsConfirmationEmail = needsConfirmationEmail,
            onEmailSignIn = viewModel::supabaseSignIn,
            onEmailSignUp = viewModel::supabaseSignUp,
            onForgotPassword = viewModel::supabaseSendPasswordReset,
            onResendConfirmation = viewModel::supabaseResendConfirmation,
            onClearFeedback = viewModel::clearSyncFeedback,
            onSkipOffline = viewModel::skipOnboardingOffline,
            modifier = modifier
        )
        return
    }

    var currentDestination by remember { mutableStateOf(AppDestination.TRACK) }
    var showCreatePlanSheet by remember { mutableStateOf(false) }
    var showPlanSwitcher by remember { mutableStateOf(false) }
    var planPendingReset by remember { mutableStateOf<PlanUiModel?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    // SAF Backup launchers
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let(viewModel::exportJsonToUri) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(viewModel::exportCsvToUri) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::importJsonFromUri) }

    // Collect one-shot messages (including 5-second Undo reset snackbar)
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            when (message) {
                is UiMessage.Info -> {
                    snackbarHostState.showSnackbar(
                        message = message.text,
                        duration = SnackbarDuration.Short
                    )
                }
                is UiMessage.UndoReset -> {
                    // Explicit 5-second Undo window
                    val dismissJob = launch {
                        delay(5_000L)
                        snackbarHostState.currentSnackbarData?.dismiss()
                    }
                    val result = snackbarHostState.showSnackbar(
                        message = "Cleared progress for \"${message.planName}\"",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Indefinite
                    )
                    dismissJob.cancel()
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoReset(message.planId, message.snapshot)
                    }
                }
                is UiMessage.UndoPayment -> {
                    val result = snackbarHostState.showSnackbar(
                        message = "${message.label} marked paid",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.setEntryPaid(message.planId, message.periodNumber, false)
                    }
                }
            }
        }
    }

    // Celebratory snackbar when milestone triggers
    LaunchedEffect(celebration?.triggerId) {
        val event = celebration ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = if (event.milestonePercent >= 100) {
                "${event.planName} completed! Every single deposit paid."
            } else {
                "${event.milestonePercent}% milestone reached on ${event.planName}!"
            },
            duration = SnackbarDuration.Short
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SharedTransitionLayout {
            AnimatedContent(
                targetState = currentDestination,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                    } else {
                        (fadeIn(tween(260)) + scaleIn(initialScale = 0.985f, animationSpec = tween(260))) togetherWith
                            fadeOut(tween(180))
                    }
                },
                label = "destinationTransition",
                modifier = Modifier.fillMaxSize()
            ) { destination ->
                when (destination) {
                    AppDestination.TRACK -> TrackScreen(
                        uiState = uiState,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this@AnimatedContent,
                        onOpenPlanSwitcher = { showPlanSwitcher = true },
                        onOpenCreatePlan = { showCreatePlanSheet = true },
                        onMarkDuePaid = { model ->
                            val due = model.stats.duePeriod ?: return@TrackScreen
                            viewModel.setEntryPaid(
                                planId = model.plan.id,
                                periodNumber = due.periodNumber,
                                isPaid = true,
                                showUndoSnackbar = true,
                                periodLabel = "${model.plan.parsedFormulaType.unitSingular} ${due.periodNumber}"
                            )
                        },
                        onSelectStatusFilter = viewModel::selectStatusFilter,
                        onSelectMonthFilter = viewModel::selectMonthFilter,
                        onToggleViewMode = viewModel::setGridViewMode,
                        onToggleGridColumns365 = viewModel::toggleGridColumns365,
                        onEntryTap = { entry ->
                            viewModel.openEntryDetail(entry.planId, entry.periodNumber)
                        },
                        onEntryQuickToggle = { entry ->
                            val plan = uiState.activePlan?.plan ?: return@TrackScreen
                            viewModel.toggleEntryPaid(plan, entry)
                        },
                        onSwipeToggle = { entry, markPaid ->
                            val plan = uiState.activePlan?.plan ?: return@TrackScreen
                            viewModel.setEntryPaid(
                                planId = plan.id,
                                periodNumber = entry.periodNumber,
                                isPaid = markPaid,
                                showUndoSnackbar = markPaid,
                                periodLabel = "${plan.parsedFormulaType.unitSingular} ${entry.periodNumber}"
                            )
                        }
                    )

                    AppDestination.PLANS -> PlansScreen(
                        plans = uiState.plans,
                        activePlanId = uiState.activePlan?.plan?.id,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this@AnimatedContent,
                        onSelectAndOpenPlan = { planId ->
                            viewModel.selectActivePlan(planId)
                            currentDestination = AppDestination.TRACK
                        },
                        onCreatePlan = { showCreatePlanSheet = true },
                        onDuplicatePlan = viewModel::duplicatePlan,
                        onRequestResetPlan = { planPendingReset = it },
                        onDeletePlan = viewModel::deletePlan
                    )

                    AppDestination.INSIGHTS -> InsightsScreen(
                        activePlan = uiState.activePlan,
                        preferences = uiState.preferences,
                        isSyncing = isSyncing,
                        syncError = syncError,
                        authNotice = authNotice,
                        needsConfirmationEmail = needsConfirmationEmail,
                        onSupabaseSignIn = viewModel::supabaseSignIn,
                        onSupabaseSignUp = viewModel::supabaseSignUp,
                        onForgotPassword = viewModel::supabaseSendPasswordReset,
                        onResendConfirmation = viewModel::supabaseResendConfirmation,
                        onSupabaseSyncNow = viewModel::supabaseSyncNow,
                        onSupabaseSignOut = viewModel::supabaseSignOut,
                        onClearSyncError = viewModel::clearSyncFeedback,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetDynamicColors = viewModel::setUseDynamicColors,
                        onSetSoundEnabled = viewModel::setSoundEnabled,
                        onSetReminder = viewModel::setReminderSettings,
                        onSendTestNotification = viewModel::sendTestNotification,
                        onReplayMilestoneBurst = viewModel::triggerCelebration,
                        onRequestResetPlan = { planPendingReset = it },
                        onExportJson = {
                            exportJsonLauncher.launch("sanchay_backup_${LocalDate.now()}.json")
                        },
                        onExportCsv = {
                            val slug = uiState.activePlan?.plan?.name
                                ?.lowercase()
                                ?.replace(Regex("[^a-z0-9]+"), "_")
                                ?.trim('_') ?: "challenge"
                            exportCsvLauncher.launch("sanchay_${slug}_${LocalDate.now()}.csv")
                        },
                        onImportJson = {
                            importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                        }
                    )
                }
            }
        }

        // Skeuomorphic Tactile Hardware Navigation Dock
        val ext = SanchayTheme.colors
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .navigationBarsPadding()
                .skeuoRaisedCard(
                    cornerRadius = 24.dp,
                    elevation = 10.dp,
                    topColor = ext.cardTop,
                    bottomColor = ext.cardBottom
                )
                .padding(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppDestination.entries.forEach { dest ->
                    val selected = currentDestination == dest
                    val icon = when (dest) {
                        AppDestination.TRACK -> Icons.Rounded.CheckCircle
                        AppDestination.PLANS -> Icons.AutoMirrored.Rounded.ViewList
                        AppDestination.INSIGHTS -> Icons.Rounded.Insights
                    }
                    val itemModifier = if (selected) {
                        Modifier
                            .weight(1f)
                            .skeuoInsetWell(
                                cornerRadius = 18.dp,
                                backgroundColor = if (ext.isDark) Color(0xFF0E3C2B) else Color(0xFFCDE9D9)
                            )
                    } else {
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = itemModifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { currentDestination = dest }
                            )
                            .padding(vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = dest.label,
                            tint = if (selected) MaterialTheme.colorScheme.primary else ext.secondaryText,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) MaterialTheme.colorScheme.primary else ext.secondaryText
                        )
                    }
                }
            }
        }

        // Floating Snackbar Host above bottom nav
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                actionColor = MaterialTheme.colorScheme.primaryContainer
            )
        }

        // Confetti Celebration Burst Overlay (25%, 50%, 75%, 100%)
        celebration?.let { event ->
            ConfettiCelebrationOverlay(
                triggerId = event.triggerId,
                milestonePercent = event.milestonePercent,
                onFinished = viewModel::clearCelebration
            )
        }
    }

    // Modal Detail & Undo Sheet
    val selectedKey = uiState.selectedEntryKey
    if (selectedKey != null) {
        val targetPlan = uiState.plans.firstOrNull { it.plan.id == selectedKey.first }
        val targetEntry = targetPlan?.entries?.firstOrNull { it.periodNumber == selectedKey.second }
        if (targetPlan != null && targetEntry != null) {
            DepositDetailSheet(
                plan = targetPlan.plan,
                entry = targetEntry,
                onTogglePaid = { markPaid ->
                    viewModel.setEntryPaid(
                        planId = targetPlan.plan.id,
                        periodNumber = targetEntry.periodNumber,
                        isPaid = markPaid
                    )
                },
                onSaveNote = { note ->
                    viewModel.updateEntryNote(targetPlan.plan.id, targetEntry.periodNumber, note)
                },
                onDismiss = viewModel::closeEntryDetail
            )
        }
    }

    // Create Plan Modal Sheet
    if (showCreatePlanSheet) {
        CreatePlanSheet(
            onCreate = { name, formula, param, startDate ->
                viewModel.createPlan(name, formula, param, startDate)
                showCreatePlanSheet = false
                currentDestination = AppDestination.TRACK
            },
            onDismiss = { showCreatePlanSheet = false }
        )
    }

    // Plan Switcher Modal Sheet
    if (showPlanSwitcher) {
        PlanSwitcherSheet(
            plans = uiState.plans,
            activePlanId = uiState.activePlan?.plan?.id,
            onSelectPlan = viewModel::selectActivePlan,
            onCreateNew = { showCreatePlanSheet = true },
            onDismiss = { showPlanSwitcher = false }
        )
    }

    // Destructive Reset Confirmation Dialog (shake + warning tint)
    planPendingReset?.let { planToReset ->
        DestructiveResetDialog(
            title = "Reset \"${planToReset.plan.name}\"?",
            message = "This clears all ${planToReset.stats.paidCount} paid deposits and notes for this challenge. You can undo within 5 seconds after resetting.",
            confirmLabel = "Reset Plan",
            onConfirm = {
                viewModel.resetPlan(planToReset)
                planPendingReset = null
            },
            onDismiss = { planPendingReset = null }
        )
    }
}
