package com.sanchay.savings.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sanchay.savings.domain.CurrencyFormatter
import com.sanchay.savings.domain.PlanStats
import com.sanchay.savings.domain.SavingsFormulas
import com.sanchay.savings.ui.PlanUiModel
import com.sanchay.savings.ui.theme.SanchayTheme
import com.sanchay.savings.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanSwitcherSheet(
    plans: List<PlanUiModel>,
    activePlanId: Long?,
    onSelectPlan: (Long) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Switch Challenge",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            plans.forEach { item ->
                val isSelected = item.plan.id == activePlanId
                val bg = if (isSelected) SanchayTheme.colors.sealTop else SanchayTheme.colors.keycapTop
                val rowModifier = if (isSelected) {
                    Modifier
                        .fillMaxWidth()
                        .skeuoInsetWell(cornerRadius = 18.dp, backgroundColor = bg)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .skeuoRaisedCard(
                            cornerRadius = 18.dp,
                            elevation = 4.dp,
                            topColor = SanchayTheme.colors.keycapTop,
                            bottomColor = SanchayTheme.colors.keycapBottom
                        )
                }

                Row(
                    modifier = rowModifier
                        .clickable {
                            onSelectPlan(item.plan.id)
                            onDismiss()
                        }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = item.plan.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = SavingsFormulas.parameterBadge(
                                    item.plan.parsedFormulaType,
                                    item.plan.parameter
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "${CurrencyFormatter.formatInr(item.stats.savedAmount)} / ${
                                CurrencyFormatter.formatInr(item.stats.targetAmount)
                            } · ${item.stats.percentComplete}%",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = SanchayTheme.colors.secondaryText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        ShimmerProgressBar(
                            progress = item.stats.progressFraction,
                            height = 5.dp,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            fillColor = MaterialTheme.colorScheme.primary,
                            shimmerActive = false
                        )
                    }

                    if (isSelected) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Active",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            SkeuoPushButton(
                onClick = {
                    onDismiss()
                    onCreateNew()
                },
                fullWidth = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Create New Challenge",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}
