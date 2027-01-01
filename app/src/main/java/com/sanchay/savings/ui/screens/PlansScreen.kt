package com.sanchay.savings.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sanchay.savings.domain.CurrencyFormatter
import com.sanchay.savings.domain.SavingsFormulas
import com.sanchay.savings.ui.PlanUiModel
import com.sanchay.savings.ui.components.AnimatedRupeeText
import com.sanchay.savings.ui.components.EmptyStateIllustration
import com.sanchay.savings.ui.components.OdometerCounterText
import com.sanchay.savings.ui.components.ShimmerProgressBar
import com.sanchay.savings.ui.components.SkeuoBrassPlaque
import com.sanchay.savings.ui.components.SkeuoLeatherCard
import com.sanchay.savings.ui.components.SkeuoPushButton
import com.sanchay.savings.ui.components.skeuoDeskBackground
import com.sanchay.savings.ui.components.skeuoRaisedCard
import com.sanchay.savings.ui.theme.LocalReducedMotion
import com.sanchay.savings.ui.theme.MotionTokens
import com.sanchay.savings.ui.theme.SanchayTheme
import com.sanchay.savings.ui.theme.tabular
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun PlansScreen(
    plans: List<PlanUiModel>,
    activePlanId: Long?,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onSelectAndOpenPlan: (Long) -> Unit,
    onCreatePlan: () -> Unit,
    onDuplicatePlan: (PlanUiModel) -> Unit,
    onRequestResetPlan: (PlanUiModel) -> Unit,
    onDeletePlan: (PlanUiModel) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val ext = SanchayTheme.colors
    var entered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            delay(30)
            entered = true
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
                            text = "Passbooks",
                            style = MaterialTheme.typography.headlineLarge
                        )
                        Text(
                            text = "${plans.size} active challenge${if (plans.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = ext.secondaryText
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        floatingActionButton = {
            Box(modifier = Modifier.padding(bottom = 92.dp)) {
                SkeuoPushButton(
                    onClick = onCreatePlan,
                    lipHeight = 4.dp,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "New Challenge",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    ) { innerPadding ->
        if (plans.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateIllustration(
                    title = "Start Your First Goal",
                    subtitle = "Choose from 365-Day Standard, 365-Day Reverse, 52-Week, or Monthly SIP formulas.",
                    actionLabel = "Create Challenge",
                    onAction = onCreatePlan
                )
            }
            return@Scaffold
        }

        val totalSavedAll = plans.sumOf { it.stats.savedAmount }
        val totalTargetAll = plans.sumOf { it.stats.targetAmount }
        val density = LocalDensity.current
        val offsetPx = remember(density) {
            with(density) { MotionTokens.ENTRANCE_OFFSET_Y.roundToPx() }
        }
        val embossShadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 1.5f), 2f)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = 176.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Stitched Leather Portfolio Ledger Summary
            item(key = "portfolio_summary") {
                SkeuoLeatherCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "TOTAL SAVED ACROSS PLANS",
                                style = MaterialTheme.typography.labelSmall.copy(shadow = embossShadow),
                                color = Color(0xFFE5CE96)
                            )
                            AnimatedRupeeText(
                                amount = totalSavedAll,
                                style = MaterialTheme.typography.headlineMedium.copy(shadow = embossShadow),
                                color = Color(0xFFFAF6EC),
                                animateFromZero = true
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "COMBINED TARGET",
                                style = MaterialTheme.typography.labelSmall.copy(shadow = embossShadow),
                                color = Color(0xFFD6EBD9)
                            )
                            Text(
                                text = CurrencyFormatter.formatInr(totalTargetAll),
                                style = MaterialTheme.typography.titleMedium.copy(shadow = embossShadow).tabular(),
                                color = Color(0xFFF3D98B)
                            )
                        }
                    }
                }
            }

            itemsIndexed(
                items = plans,
                key = { _, item -> item.plan.id }
            ) { index, planModel ->
                val delayMs = minOf(index, MotionTokens.MAX_STAGGER_ITEMS) * MotionTokens.STAGGER_STEP_MS
                val isActive = planModel.plan.id == activePlanId

                val cardContent: @Composable () -> Unit = {
                    with(sharedTransitionScope) {
                        PlanOverviewCard(
                            planModel = planModel,
                            isActive = isActive,
                            onSelect = { onSelectAndOpenPlan(planModel.plan.id) },
                            onDuplicate = { onDuplicatePlan(planModel) },
                            onReset = { onRequestResetPlan(planModel) },
                            onDelete = { onDeletePlan(planModel) },
                            modifier = Modifier.sharedBounds(
                                sharedContentState = rememberSharedContentState(
                                    key = "plan-${planModel.plan.id}"
                                ),
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                        )
                    }
                }

                if (reducedMotion) {
                    cardContent()
                } else {
                    AnimatedVisibility(
                        visible = entered,
                        enter = fadeIn(tween(260, delayMillis = delayMs)) +
                            slideInVertically(
                                animationSpec = tween(300, delayMillis = delayMs),
                                initialOffsetY = { offsetPx }
                            )
                    ) {
                        cardContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanOverviewCard(
    planModel: PlanUiModel,
    isActive: Boolean,
    onSelect: () -> Unit,
    onDuplicate: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val ext = SanchayTheme.colors
    val formulaType = planModel.plan.parsedFormulaType
    val stats = planModel.stats
    val showWarning = SavingsFormulas.hasHighBurdenWarning(formulaType, planModel.plan.parameter)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .skeuoRaisedCard(
                cornerRadius = 22.dp,
                elevation = if (isActive) 9.dp else 6.dp,
                accentBorder = if (isActive) ext.brassMid else null,
                accentBorderWidth = 1.8.dp
            )
            .clickable(onClick = onSelect)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = planModel.plan.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isActive) {
                        SkeuoBrassPlaque {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF281B04),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF281B04)
                                )
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formulaType.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.secondaryText
                    )
                    Text("·", color = ext.secondaryText)
                    Text(
                        text = SavingsFormulas.parameterBadge(formulaType, planModel.plan.parameter),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold).tabular(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Plan options",
                        tint = ext.secondaryText
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Duplicate") },
                        leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onDuplicate()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Reset Progress") },
                        leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onReset()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }

        if (showWarning) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFDEAB3), Color(0xFFF1CA6A))))
                    .border(1.dp, Color(0xFF8C6218).copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFF6B3E07),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = SavingsFormulas.highBurdenWarningMessage(formulaType, planModel.plan.parameter),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold).tabular(),
                    color = Color(0xFF6B3E07)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AnimatedRupeeText(
                    amount = stats.savedAmount,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    animateFromZero = true
                )
                Text(
                    text = "of ${CurrencyFormatter.formatInr(stats.targetAmount)} goal",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = ext.secondaryText
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                OdometerCounterText(
                    value = stats.percentComplete,
                    suffix = "%",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    animateFromZero = true
                )
                Text(
                    text = "${stats.paidCount}/${stats.totalCount} paid",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = ext.secondaryText
                )
            }
        }

        ShimmerProgressBar(
            progress = stats.progressFraction,
            height = 10.dp,
            trackColor = ext.insetBg,
            fillColor = MaterialTheme.colorScheme.primary,
            shimmerActive = isActive && !stats.isCompleted
        )
    }
}
