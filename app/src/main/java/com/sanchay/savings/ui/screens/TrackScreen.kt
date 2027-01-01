package com.sanchay.savings.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanchay.savings.data.db.DepositEntryEntity
import com.sanchay.savings.data.prefs.GridViewMode
import com.sanchay.savings.domain.CurrencyFormatter
import com.sanchay.savings.domain.FormulaType
import com.sanchay.savings.domain.SavingsFormulas
import com.sanchay.savings.ui.MainUiState
import com.sanchay.savings.ui.PlanUiModel
import com.sanchay.savings.ui.StatusFilter
import com.sanchay.savings.ui.components.AnimatedCheckmark
import com.sanchay.savings.ui.components.AnimatedRupeeText
import com.sanchay.savings.ui.components.CompletedStateIllustration
import com.sanchay.savings.ui.components.EmptyStateIllustration
import com.sanchay.savings.ui.components.MorphingChipRow
import com.sanchay.savings.ui.components.OdometerCounterText
import com.sanchay.savings.ui.components.ShimmerProgressBar
import com.sanchay.savings.ui.components.SkeuoBrassPlaque
import com.sanchay.savings.ui.components.SkeuoLeatherCard
import com.sanchay.savings.ui.components.SkeuoPushButton
import com.sanchay.savings.ui.components.skeuoDeskBackground
import com.sanchay.savings.ui.components.skeuoInsetWell
import com.sanchay.savings.ui.components.skeuoRaisedCard
import com.sanchay.savings.ui.theme.LocalReducedMotion
import com.sanchay.savings.ui.theme.MotionTokens
import com.sanchay.savings.ui.theme.SanchayTheme
import com.sanchay.savings.ui.theme.tabular
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.Month

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun TrackScreen(
    uiState: MainUiState,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onOpenPlanSwitcher: () -> Unit,
    onOpenCreatePlan: () -> Unit,
    onMarkDuePaid: (PlanUiModel) -> Unit,
    onSelectStatusFilter: (StatusFilter) -> Unit,
    onSelectMonthFilter: (Int?) -> Unit,
    onToggleViewMode: (GridViewMode) -> Unit,
    onToggleGridColumns365: () -> Unit,
    onEntryTap: (DepositEntryEntity) -> Unit,
    onEntryQuickToggle: (DepositEntryEntity) -> Unit,
    onSwipeToggle: (DepositEntryEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val activePlan = uiState.activePlan
    val reducedMotion = LocalReducedMotion.current
    val ext = SanchayTheme.colors

    var entered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(activePlan?.plan?.id) {
        if (!reducedMotion) {
            entered = false
            delay(30)
            entered = true
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .skeuoDeskBackground()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = Color.Transparent,
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = "Sanchay",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            shadow = Shadow(
                                color = if (ext.isDark) Color.Black.copy(alpha = 0.6f)
                                else Color.White.copy(alpha = 0.85f),
                                offset = Offset(0f, 1.5f),
                                blurRadius = 1f
                            )
                        ),
                        maxLines = 1
                    )
                },
                actions = {
                    if (activePlan != null) {
                        Box(modifier = Modifier.padding(end = 14.dp)) {
                            PlanSwitcherPill(
                                planName = activePlan.plan.name,
                                badge = SavingsFormulas.parameterBadge(
                                    activePlan.plan.parsedFormulaType,
                                    activePlan.plan.parameter
                                ),
                                onClick = onOpenPlanSwitcher
                            )
                        }
                    }
                },
                expandedHeight = 110.dp,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = ext.cardBottom.copy(alpha = 0.96f)
                ),
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        if (activePlan == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateIllustration(
                    title = "No Active Challenge",
                    subtitle = "Create a 365-day, 52-week, or Monthly SIP challenge to start building your savings streak.",
                    actionLabel = "Create Challenge",
                    onAction = onOpenCreatePlan
                )
            }
            return@Scaffold
        }

        val formulaType = activePlan.plan.parsedFormulaType
        val isDaily365 = formulaType == FormulaType.MULTIPLIER || formulaType == FormulaType.REVERSE
        val filteredEntries = remember(
            activePlan.entries,
            uiState.statusFilter,
            uiState.selectedMonthFilter
        ) {
            activePlan.entries.filter { entry ->
                val matchesStatus = when (uiState.statusFilter) {
                    StatusFilter.ALL -> true
                    StatusFilter.PENDING -> !entry.isPaid
                    StatusFilter.PAID -> entry.isPaid
                }
                val matchesMonth = if (isDaily365 && uiState.selectedMonthFilter != null) {
                    LocalDate.ofEpochDay(entry.scheduledEpochDay).monthValue == uiState.selectedMonthFilter
                } else {
                    true
                }
                matchesStatus && matchesMonth
            }
        }

        val viewMode = uiState.preferences.gridViewMode
        val columns = when {
            isDaily365 -> uiState.preferences.gridColumns365
            formulaType == FormulaType.WEEKLY_52 -> 3
            else -> 2
        }
        val chunkedRows = remember(filteredEntries, columns, viewMode) {
            if (viewMode == GridViewMode.GRID) filteredEntries.chunked(columns) else emptyList()
        }

        val availableMonths = remember(activePlan.entries, isDaily365) {
            if (isDaily365) {
                activePlan.entries
                    .map { LocalDate.ofEpochDay(it.scheduledEpochDay).monthValue }
                    .distinct()
                    .sorted()
            } else {
                emptyList()
            }
        }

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
            // Hero Stitched Leather Passbook Card
            item(key = "hero_${activePlan.plan.id}") {
                with(sharedTransitionScope) {
                    HeroDepositCard(
                        planModel = activePlan,
                        onMarkDuePaid = { onMarkDuePaid(activePlan) },
                        modifier = Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(
                                key = "plan-${activePlan.plan.id}"
                            ),
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                    )
                }
            }

            // Summary Strip: Recessed/Molded Ceramic Plates
            item(key = "summary_strip") {
                SummaryStripRow(planModel = activePlan)
            }

            if (activePlan.stats.isCompleted) {
                item(key = "completed_banner") {
                    CompletedStateIllustration(
                        title = "Challenge 100% Complete!",
                        subtitle = "You saved ${CurrencyFormatter.formatInr(activePlan.stats.savedAmount)} across ${activePlan.stats.totalCount} deposits."
                    )
                }
            }

            // Hardware Filter Bar + View Toggle
            item(key = "filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MorphingChipRow(
                            items = StatusFilter.entries.map { it.label },
                            selectedIndex = uiState.statusFilter.ordinal,
                            onSelect = { idx -> onSelectStatusFilter(StatusFilter.entries[idx]) },
                            scrollable = false
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isDaily365 && viewMode == GridViewMode.GRID) {
                                Box(
                                    modifier = Modifier
                                        .skeuoRaisedCard(
                                            cornerRadius = 999.dp,
                                            elevation = 4.dp,
                                            topColor = ext.keycapTop,
                                            bottomColor = ext.keycapBottom
                                        )
                                        .clickable(onClick = onToggleGridColumns365)
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "${uiState.preferences.gridColumns365} col",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .skeuoRaisedCard(
                                        cornerRadius = 999.dp,
                                        elevation = 4.dp,
                                        topColor = ext.keycapTop,
                                        bottomColor = ext.keycapBottom
                                    )
                                    .clickable {
                                        onToggleViewMode(
                                            if (viewMode == GridViewMode.GRID) GridViewMode.LIST
                                            else GridViewMode.GRID
                                        )
                                    }
                            ) {
                                Icon(
                                    imageVector = if (viewMode == GridViewMode.GRID) {
                                        Icons.Rounded.ViewAgenda
                                    } else {
                                        Icons.Rounded.GridView
                                    },
                                    contentDescription = if (viewMode == GridViewMode.GRID) {
                                        "Switch to list view"
                                    } else {
                                        "Switch to grid view"
                                    },
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Month selector tabs (Jan–Dec)
                    if (isDaily365 && availableMonths.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MonthFilterPill(
                                label = "All Year",
                                selected = uiState.selectedMonthFilter == null,
                                onClick = { onSelectMonthFilter(null) }
                            )
                            availableMonths.forEach { monthNum ->
                                MonthFilterPill(
                                    label = SavingsFormulas.monthShortName(Month.of(monthNum)),
                                    selected = uiState.selectedMonthFilter == monthNum,
                                    onClick = {
                                        onSelectMonthFilter(
                                            if (uiState.selectedMonthFilter == monthNum) null else monthNum
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = if (viewMode == GridViewMode.GRID) {
                            "Tap a stamped tile for formula & notes · Long-press to toggle"
                        } else {
                            "Swipe right to stamp paid · Swipe left to undo · Tap for notes"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.secondaryText
                    )
                }
            }

            if (filteredEntries.isEmpty()) {
                item(key = "empty_filter") {
                    EmptyStateIllustration(
                        title = "Nothing here",
                        subtitle = "No deposits match your current filter. Try switching back to All.",
                        actionLabel = "Show All",
                        onAction = {
                            onSelectStatusFilter(StatusFilter.ALL)
                            onSelectMonthFilter(null)
                        }
                    )
                }
            } else if (viewMode == GridViewMode.GRID) {
                itemsIndexed(
                    items = chunkedRows,
                    key = { _, row -> "row_${activePlan.plan.id}_${row.first().periodNumber}" },
                    contentType = { _, _ -> "grid_row_$columns" }
                ) { rowIndex, rowEntries ->
                    StaggeredEntranceItem(
                        index = rowIndex,
                        visible = entered
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowEntries.forEach { entry ->
                                val isDue = activePlan.stats.duePeriod?.periodNumber == entry.periodNumber
                                when {
                                    isDaily365 -> DailyGridTile(
                                        entry = entry,
                                        isDue = isDue,
                                        dense = columns == 7,
                                        onTap = { onEntryTap(entry) },
                                        onLongPress = { onEntryQuickToggle(entry) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    formulaType == FormulaType.WEEKLY_52 -> WeeklyGridCard(
                                        entry = entry,
                                        isDue = isDue,
                                        onTap = { onEntryTap(entry) },
                                        onLongPress = { onEntryQuickToggle(entry) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    else -> MonthlyMilestoneCard(
                                        entry = entry,
                                        isDue = isDue,
                                        totalPeriods = activePlan.plan.totalPeriods,
                                        onTap = { onEntryTap(entry) },
                                        onLongPress = { onEntryQuickToggle(entry) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            repeat(columns - rowEntries.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredEntries,
                    key = { _, entry -> "list_${activePlan.plan.id}_${entry.periodNumber}" },
                    contentType = { _, _ -> "list_row" }
                ) { index, entry ->
                    StaggeredEntranceItem(
                        index = index,
                        visible = entered
                    ) {
                        SwipeableDepositRow(
                            formulaType = formulaType,
                            entry = entry,
                            isDue = activePlan.stats.duePeriod?.periodNumber == entry.periodNumber,
                            onTap = { onEntryTap(entry) },
                            onSwipeSetPaid = { markPaid -> onSwipeToggle(entry, markPaid) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanSwitcherPill(
    planName: String,
    badge: String,
    onClick: () -> Unit
) {
    val ext = SanchayTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .skeuoRaisedCard(
                cornerRadius = 999.dp,
                elevation = 5.dp,
                topColor = ext.keycapTop,
                bottomColor = ext.keycapBottom
            )
            .clickable(onClick = onClick)
            .padding(start = 7.dp, end = 8.dp, top = 5.dp, bottom = 5.dp)
    ) {
        SkeuoBrassPlaque {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                color = Color(0xFF2B1C04),
                maxLines = 1
            )
        }
        Text(
            text = planName,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Switch plan",
            tint = ext.secondaryText,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun HeroDepositCard(
    planModel: PlanUiModel,
    onMarkDuePaid: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SanchayTheme.colors
    val formulaType = planModel.plan.parsedFormulaType
    val stats = planModel.stats
    val due = stats.duePeriod
    val showWarning = SavingsFormulas.hasHighBurdenWarning(formulaType, planModel.plan.parameter)

    val embossedWhite = Color(0xFFFAF6EC)
    val mutedGold = Color(0xFFE5CE96)
    val embossShadow = Shadow(
        color = Color.Black.copy(alpha = 0.55f),
        offset = Offset(0f, 2f),
        blurRadius = 3f
    )

    SkeuoLeatherCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top engraved header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = planModel.plan.name,
                        style = MaterialTheme.typography.titleMedium.copy(shadow = embossShadow),
                        color = embossedWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    SkeuoBrassPlaque {
                        Text(
                            text = formulaType.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF2B1C04),
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                OdometerCounterText(
                    value = stats.percentComplete,
                    suffix = "%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        shadow = embossShadow
                    ),
                    color = Color(0xFFF3D98B)
                )
            }

            // Amber warning brass-amber tag on 5x+
            if (showWarning) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .shadow(2.dp, RoundedCornerShape(999.dp))
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFFFEEAB4), Color(0xFFF2C867)))
                        )
                        .border(1.dp, Color(0xFF8C6218).copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFF6B3E07),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Peak > ₹1,500/day (${CurrencyFormatter.formatInr(stats.peakAmount)})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                        color = Color(0xFF6B3E07)
                    )
                }
            }

            // Due Deposit amount + tactile raised physical button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (due != null) "TODAY'S DEPOSIT" else "CHALLENGE STATUS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.sp,
                            shadow = embossShadow
                        ),
                        color = mutedGold
                    )
                    if (due != null) {
                        Text(
                            text = "${SavingsFormulas.periodDisplayLabel(formulaType, due.periodNumber)} · ${
                                CurrencyFormatter.formatInr(due.amount)
                            }",
                            style = MaterialTheme.typography.displaySmall.copy(shadow = embossShadow).tabular(),
                            color = embossedWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = "All Caught Up",
                            style = MaterialTheme.typography.displaySmall.copy(shadow = embossShadow),
                            color = embossedWhite
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Remaining:",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD6EBD9)
                        )
                        AnimatedRupeeText(
                            amount = stats.remainingAmount,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold,
                                shadow = embossShadow
                            ),
                            color = embossedWhite
                        )
                    }
                }

                if (due != null) {
                    Spacer(modifier = Modifier.width(12.dp))
                    SkeuoPushButton(
                        onClick = onMarkDuePaid,
                        topColor = Color(0xFFF6DF99),
                        bottomColor = Color(0xFFC89635),
                        lipColor = Color(0xFF6B4B10),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF281B04),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Mark Paid",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF281B04)
                        )
                    }
                }
            }

            // Glass liquid progress tube
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                ShimmerProgressBar(
                    progress = stats.progressFraction,
                    height = 12.dp,
                    trackColor = Color(0xFF071E13),
                    fillColor = Color(0xFF34D399),
                    shimmerActive = !stats.isCompleted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        OdometerCounterText(
                            value = stats.paidCount,
                            style = MaterialTheme.typography.labelSmall.copy(shadow = embossShadow),
                            color = Color(0xFFD1EAD8)
                        )
                        Text(
                            text = "of ${stats.totalCount} paid",
                            style = MaterialTheme.typography.labelSmall.copy(shadow = embossShadow).tabular(),
                            color = Color(0xFFD1EAD8)
                        )
                    }
                    Text(
                        text = "Goal ${CurrencyFormatter.formatInr(stats.targetAmount)}",
                        style = MaterialTheme.typography.labelSmall.copy(shadow = embossShadow).tabular(),
                        color = mutedGold
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStripRow(planModel: PlanUiModel) {
    val stats = planModel.stats
    val unit = planModel.plan.parsedFormulaType.unitShort
    val unitName = planModel.plan.parsedFormulaType.unitSingular
    val ext = SanchayTheme.colors

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SummaryStatTile(
            icon = Icons.Rounded.Savings,
            label = "Saved",
            modifier = Modifier.weight(1f)
        ) {
            AnimatedRupeeText(
                amount = stats.savedAmount,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                animateFromZero = true
            )
            Text(
                text = "of ${CurrencyFormatter.formatCompactInr(stats.targetAmount)}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = ext.secondaryText,
                maxLines = 1
            )
        }

        SummaryStatTile(
            icon = Icons.Rounded.LocalFireDepartment,
            label = "Streak",
            modifier = Modifier.weight(1f)
        ) {
            OdometerCounterText(
                value = stats.currentStreak,
                suffix = unit,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Best ${stats.longestStreak}$unit",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = ext.secondaryText,
                maxLines = 1
            )
        }

        SummaryStatTile(
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            label = "Peak Burden",
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = CurrencyFormatter.formatCompactInr(stats.peakAmount),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                color = if (stats.peakAmount > SavingsFormulas.HIGH_BURDEN_DAILY_THRESHOLD &&
                    (planModel.plan.parsedFormulaType == FormulaType.MULTIPLIER ||
                        planModel.plan.parsedFormulaType == FormulaType.REVERSE)
                ) ext.warningText else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = "$unitName ${stats.peakPeriodNumber}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = ext.secondaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SummaryStatTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val ext = SanchayTheme.colors
    Column(
        modifier = modifier
            .skeuoRaisedCard(cornerRadius = 18.dp, elevation = 6.dp)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .skeuoInsetWell(cornerRadius = 999.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ext.secondaryText,
                maxLines = 1
            )
        }
        content()
    }
}

@Composable
private fun MonthFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val ext = SanchayTheme.colors
    val modifier = if (selected) {
        Modifier
            .shadow(3.dp, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.verticalGradient(listOf(ext.primaryBtnTop, ext.primaryBtnBottom))
            )
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
    } else {
        Modifier.skeuoRaisedCard(
            cornerRadius = 999.dp,
            elevation = 3.dp,
            topColor = ext.keycapTop,
            bottomColor = ext.keycapBottom
        )
    }

    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        ),
        color = if (selected) MaterialTheme.colorScheme.onPrimary else ext.secondaryText,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    )
}

/**
 * Physical stamped keycap tile: raised ceramic/slate cap when pending,
 * pressed-in emerald enamel seal with checkmark when paid, brass rim when due!
 */
@Composable
private fun DailyGridTile(
    entry: DepositEntryEntity,
    isDue: Boolean,
    dense: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val ext = SanchayTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(pressed) {
        if (pressed) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val scale by animateFloatAsState(
        targetValue = if (pressed) MotionTokens.TILE_PRESS_SCALE else 1f,
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.InteractiveSpringFloat,
        label = "tileScale"
    )
    val pressDepressY by animateDpAsState(
        targetValue = if (pressed) 2.dp else 0.dp,
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.InteractiveSpringDp,
        label = "tileDepress"
    )

    val amountLabel = remember(entry.amount, dense) {
        if (dense && entry.amount >= 1000L) CurrencyFormatter.formatCompactInr(entry.amount)
        else if (!dense && entry.amount >= 10_000L) CurrencyFormatter.formatCompactInr(entry.amount)
        else CurrencyFormatter.formatInr(entry.amount)
    }

    val tileShape = RoundedCornerShape(12.dp)
    val lipHeight = if (entry.isPaid) 1.dp else 3.dp

    Box(
        modifier = modifier
            .height(if (dense) 54.dp else 64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(bottom = lipHeight)
    ) {
        // Molded bottom lip (visible on unpaid raised keycaps)
        if (!entry.isPaid) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(y = lipHeight)
                    .shadow(
                        elevation = if (pressed) 1.dp else 3.dp,
                        shape = tileShape,
                        ambientColor = ext.dropShadowAmbient,
                        spotColor = ext.dropShadowSpot
                    )
                    .clip(tileShape)
                    .background(if (isDue) ext.brassBottom else ext.keycapLip)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(0, pressDepressY.roundToPx()) }
                .then(
                    if (entry.isPaid) {
                        Modifier.skeuoInsetWell(
                            cornerRadius = 12.dp,
                            backgroundColor = ext.sealTop
                        )
                    } else {
                        Modifier
                            .clip(tileShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(ext.keycapTop, ext.keycapBottom)
                                )
                            )
                            .drawWithContent {
                                drawContent()
                                drawRoundRect(
                                    color = if (isDue) ext.brassMid else ext.bevelShade,
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                    style = Stroke(width = if (isDue) 1.8.dp.toPx() else 1.2f)
                                )
                                drawLine(
                                    color = ext.bevelHighlight,
                                    start = Offset(10f, 1.2f),
                                    end = Offset(size.width - 10f, 1.2f),
                                    strokeWidth = 1.8f
                                )
                            }
                    }
                )
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onTap,
                    onLongClick = {
                        haptic.performHapticFeedback(
                            if (!entry.isPaid) HapticFeedbackType.Confirm else HapticFeedbackType.LongPress
                        )
                        onLongPress()
                    }
                )
                .padding(horizontal = if (dense) 4.dp else 6.dp, vertical = 5.dp)
        ) {
            if (entry.isPaid) {
                AnimatedCheckmark(
                    checked = true,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(if (dense) 13.dp else 16.dp)
                        .align(Alignment.TopEnd),
                    strokeWidth = if (dense) 1.8.dp else 2.2.dp
                )
            } else if (isDue) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(ext.brassTop, ext.brassBottom))
                        )
                )
            }

            Column(
                modifier = Modifier.align(Alignment.CenterStart),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "${entry.periodNumber}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (dense) 9.sp else 11.sp
                    ).tabular(),
                    color = if (entry.isPaid) ext.paidTileContent.copy(alpha = 0.8f)
                    else ext.secondaryText,
                    maxLines = 1
                )
                Text(
                    text = amountLabel,
                    style = (if (dense) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium).copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (dense) 10.sp else 12.sp
                    ).tabular(),
                    color = if (entry.isPaid) ext.paidTileContent
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun WeeklyGridCard(
    entry: DepositEntryEntity,
    isDue: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val ext = SanchayTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(pressed) {
        if (pressed) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val scale by animateFloatAsState(
        targetValue = if (pressed) MotionTokens.TILE_PRESS_SCALE else 1f,
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.InteractiveSpringFloat,
        label = "weekTileScale"
    )
    val dateHint = remember(entry.scheduledEpochDay) {
        SavingsFormulas.formatShortDate(LocalDate.ofEpochDay(entry.scheduledEpochDay))
    }

    val cardModifier = if (entry.isPaid) {
        Modifier.skeuoInsetWell(cornerRadius = 14.dp, backgroundColor = ext.sealTop)
    } else {
        Modifier.skeuoRaisedCard(
            cornerRadius = 14.dp,
            elevation = if (pressed) 2.dp else 5.dp,
            topColor = ext.keycapTop,
            bottomColor = ext.keycapBottom,
            accentBorder = if (isDue) ext.brassMid else null,
            accentBorderWidth = 1.6.dp
        )
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(cardModifier)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onTap,
                onLongClick = {
                    haptic.performHapticFeedback(
                        if (!entry.isPaid) HapticFeedbackType.Confirm else HapticFeedbackType.LongPress
                    )
                    onLongPress()
                }
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Wk ${entry.periodNumber}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = if (entry.isPaid) ext.paidTileContent.copy(alpha = 0.8f) else ext.secondaryText
            )
            AnimatedCheckmark(
                checked = entry.isPaid,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = CurrencyFormatter.formatInr(entry.amount),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold).tabular(),
            color = if (entry.isPaid) ext.paidTileContent else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = dateHint,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = if (isDue && !entry.isPaid) ext.warningText else ext.secondaryText,
            maxLines = 1
        )
    }
}

@Composable
private fun MonthlyMilestoneCard(
    entry: DepositEntryEntity,
    isDue: Boolean,
    totalPeriods: Int,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val ext = SanchayTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(pressed) {
        if (pressed) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val scale by animateFloatAsState(
        targetValue = if (pressed) MotionTokens.TILE_PRESS_SCALE else 1f,
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.InteractiveSpringFloat,
        label = "monthTileScale"
    )
    val scheduled = remember(entry.scheduledEpochDay) {
        LocalDate.ofEpochDay(entry.scheduledEpochDay)
    }
    val milestonePct = ((entry.periodNumber.toFloat() / totalPeriods.coerceAtLeast(1)) * 100f).toInt()

    val cardModifier = if (entry.isPaid) {
        Modifier.skeuoInsetWell(cornerRadius = 18.dp, backgroundColor = ext.sealTop)
    } else {
        Modifier.skeuoRaisedCard(
            cornerRadius = 18.dp,
            elevation = if (pressed) 2.dp else 6.dp,
            topColor = ext.keycapTop,
            bottomColor = ext.keycapBottom,
            accentBorder = if (isDue) ext.brassMid else null,
            accentBorderWidth = 1.8.dp
        )
    }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(cardModifier)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onTap,
                onLongClick = {
                    haptic.performHapticFeedback(
                        if (!entry.isPaid) HapticFeedbackType.Confirm else HapticFeedbackType.LongPress
                    )
                    onLongPress()
                }
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Month ${entry.periodNumber} · ${SavingsFormulas.monthShortName(scheduled.month)}",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = if (entry.isPaid) ext.paidTileContent.copy(alpha = 0.85f) else ext.secondaryText
            )
            AnimatedCheckmark(
                checked = entry.isPaid,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.2.dp
            )
        }
        Text(
            text = CurrencyFormatter.formatInr(entry.amount),
            style = MaterialTheme.typography.titleLarge.tabular(),
            color = if (entry.isPaid) ext.paidTileContent else MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Milestone: $milestonePct% · Due ${SavingsFormulas.formatShortDate(scheduled)}",
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = if (isDue && !entry.isPaid) ext.warningText else ext.secondaryText
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableDepositRow(
    formulaType: FormulaType,
    entry: DepositEntryEntity,
    isDue: Boolean,
    onTap: () -> Unit,
    onSwipeSetPaid: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val ext = SanchayTheme.colors
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (!entry.isPaid) {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onSwipeSetPaid(true)
                    }
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    if (entry.isPaid) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSwipeSetPaid(false)
                    }
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    LaunchedEffect(dismissState.targetValue) {
        if (dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val dateLabel = remember(entry.scheduledEpochDay) {
        SavingsFormulas.formatFullDate(LocalDate.ofEpochDay(entry.scheduledEpochDay))
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = !entry.isPaid,
        enableDismissFromEndToStart = entry.isPaid,
        backgroundContent = {
            val isStartToEnd = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val bg = if (isStartToEnd) MaterialTheme.colorScheme.primary else ext.warningContainer
            val fg = if (isStartToEnd) MaterialTheme.colorScheme.onPrimary else ext.warningText
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .skeuoInsetWell(cornerRadius = 16.dp, backgroundColor = bg)
                    .padding(horizontal = 20.dp),
                horizontalArrangement = if (isStartToEnd) Arrangement.Start else Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isStartToEnd) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = null,
                    tint = fg
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isStartToEnd) "Mark Paid" else "Undo Payment",
                    style = MaterialTheme.typography.labelLarge,
                    color = fg
                )
            }
        },
        content = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (entry.isPaid) {
                            Modifier.skeuoInsetWell(cornerRadius = 16.dp, backgroundColor = ext.sealTop)
                        } else {
                            Modifier.skeuoRaisedCard(
                                cornerRadius = 16.dp,
                                elevation = 5.dp,
                                topColor = ext.keycapTop,
                                bottomColor = ext.keycapBottom,
                                accentBorder = if (isDue) ext.brassMid else null
                            )
                        }
                    )
                    .clickable(onClick = onTap)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Brass coin / emerald enamel stamp badge
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .then(
                                if (entry.isPaid) {
                                    Modifier
                                        .shadow(2.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.verticalGradient(listOf(ext.primaryBtnTop, ext.primaryBtnBottom))
                                        )
                                } else {
                                    Modifier.skeuoInsetWell(cornerRadius = 999.dp)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (entry.isPaid) {
                            AnimatedCheckmark(
                                checked = true,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.2.dp
                            )
                        } else {
                            Text(
                                text = "${entry.periodNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = SavingsFormulas.periodDisplayLabel(formulaType, entry.periodNumber),
                            style = MaterialTheme.typography.titleSmall.tabular(),
                            color = if (entry.isPaid) ext.paidTileContent else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$dateLabel${if (entry.note.isNotBlank()) " · Note" else ""}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = ext.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = CurrencyFormatter.formatInr(entry.amount),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                    color = if (entry.isPaid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    )
}

@Composable
private fun StaggeredEntranceItem(
    index: Int,
    visible: Boolean,
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    // Skip animation wrappers past the initial viewport so deep scrolling stays at 120Hz
    if (reducedMotion || index >= 8) {
        content()
        return
    }
    val density = LocalDensity.current
    val initialOffsetPx = remember(density) {
        with(density) { MotionTokens.ENTRANCE_OFFSET_Y.roundToPx() }
    }
    val delayMs = minOf(index, MotionTokens.MAX_STAGGER_ITEMS) * MotionTokens.STAGGER_STEP_MS

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 260, delayMillis = delayMs)) +
            slideInVertically(
                animationSpec = tween(durationMillis = 300, delayMillis = delayMs),
                initialOffsetY = { initialOffsetPx }
            )
    ) {
        content()
    }
}
