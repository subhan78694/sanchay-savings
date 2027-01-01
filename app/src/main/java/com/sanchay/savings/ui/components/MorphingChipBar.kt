package com.sanchay.savings.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sanchay.savings.ui.theme.LocalReducedMotion
import com.sanchay.savings.ui.theme.MotionTokens
import com.sanchay.savings.ui.theme.SanchayTheme
import com.sanchay.savings.ui.theme.tabular
import kotlin.math.roundToInt

/**
 * Skeuomorphic recessed segmented hardware track with a raised physical
 * convex pill thumb that slides and stretches horizontally with spring physics.
 */
@Composable
fun MorphingChipRow(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = SanchayTheme.colors.insetBg,
    indicatorColor: Color = MaterialTheme.colorScheme.primary,
    selectedTextColor: Color = MaterialTheme.colorScheme.onPrimary,
    unselectedTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    scrollable: Boolean = true,
    equalWidth: Boolean = false
) {
    val density = LocalDensity.current
    val ext = SanchayTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val scrollState = rememberScrollState()

    val itemOffsets = remember { mutableStateMapOf<Int, Float>() }
    val itemWidths = remember { mutableStateMapOf<Int, Float>() }

    val targetOffsetPx = itemOffsets[selectedIndex] ?: 0f
    val targetWidthPx = itemWidths[selectedIndex] ?: 0f

    val animatedOffsetX by animateFloatAsState(
        targetValue = targetOffsetPx,
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.InteractiveSpringFloat,
        label = "chipIndicatorX"
    )
    val animatedWidthDp by animateDpAsState(
        targetValue = with(density) { targetWidthPx.toDp() },
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.InteractiveSpringDp,
        label = "chipIndicatorW"
    )

    val trackBase = if (scrollable) {
        modifier
            .horizontalScroll(scrollState)
            .skeuoInsetWell(cornerRadius = 999.dp, backgroundColor = containerColor)
            .padding(4.dp)
            .height(40.dp)
    } else {
        modifier
            .skeuoInsetWell(cornerRadius = 999.dp, backgroundColor = containerColor)
            .padding(4.dp)
            .height(40.dp)
    }

    Box(modifier = trackBase) {
        // Raised physical convex sliding toggle thumb
        if (targetWidthPx > 0f) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                    .width(animatedWidthDp)
                    .fillMaxHeight()
                    .shadow(
                        elevation = 4.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = Color.Black.copy(alpha = 0.4f),
                        spotColor = Color.Black.copy(alpha = 0.55f)
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(ext.primaryBtnTop, indicatorColor, ext.primaryBtnBottom)
                        )
                    )
                    .drawWithContent {
                        // Top glossy dome reflection
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                                startY = 0f,
                                endY = size.height * 0.55f
                            ),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                        drawContent()
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.5f),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(size.height * 0.3f, 1.2f),
                            end = Offset(size.width - size.height * 0.3f, 1.2f),
                            strokeWidth = 1.6f
                        )
                    }
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxHeight()
                .then(if (equalWidth) Modifier.fillMaxWidth() else Modifier)
        ) {
            items.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (pressed && !isSelected) MotionTokens.CHIP_PRESS_SCALE else 1f,
                    animationSpec = if (reducedMotion) tween(0) else MotionTokens.InteractiveSpringFloat,
                    label = "chipPressScale"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) selectedTextColor else unselectedTextColor,
                    animationSpec = if (reducedMotion) tween(0) else tween(180),
                    label = "chipTextColor"
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .then(if (equalWidth) Modifier.weight(1f) else Modifier)
                        .fillMaxHeight()
                        .onGloballyPositioned { coords ->
                            itemOffsets[index] = coords.positionInParent().x
                            itemWidths[index] = coords.size.width.toFloat()
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelect(index) }
                        )
                        .padding(horizontal = 14.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ).tabular(),
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
