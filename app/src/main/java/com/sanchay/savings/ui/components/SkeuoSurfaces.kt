package com.sanchay.savings.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sanchay.savings.ui.theme.LocalReducedMotion
import com.sanchay.savings.ui.theme.MotionTokens
import com.sanchay.savings.ui.theme.SanchayTheme
import kotlin.math.roundToInt

/**
 * 120Hz-optimized tactile textured desk/linen background using `drawWithCache`.
 * All grain lines are batched into a single cached Path built only when size/theme changes.
 */
fun Modifier.skeuoDeskBackground(): Modifier = composed {
    val ext = SanchayTheme.colors
    drawWithCache {
        val baseBrush = Brush.radialGradient(
            colors = listOf(ext.canvasCenter, ext.canvasEdge),
            center = Offset(size.width * 0.5f, size.height * 0.22f),
            radius = maxOf(size.width, size.height) * 0.85f
        )
        val grainPath = Path()
        val stepPx = 12f
        var y = 0f
        while (y < size.height) {
            grainPath.moveTo(0f, y)
            grainPath.lineTo(size.width, y)
            y += stepPx
        }
        val crossPath = if (!ext.isDark) {
            Path().apply {
                var x = 0f
                while (x < size.width) {
                    moveTo(x, 0f)
                    lineTo(x, size.height)
                    x += 18f
                }
            }
        } else {
            null
        }
        val lineColor = if (ext.isDark) Color.White.copy(alpha = 0.018f) else Color(0xFF5A4E3B).copy(alpha = 0.025f)
        val crossColor = Color(0xFF5A4E3B).copy(alpha = 0.015f)
        val grainStroke = Stroke(width = 1f)

        onDrawBehind {
            drawRect(brush = baseBrush)
            drawPath(path = grainPath, color = lineColor, style = grainStroke)
            if (crossPath != null) {
                drawPath(path = crossPath, color = crossColor, style = grainStroke)
            }
        }
    }
}

/**
 * Raised physical slab / ceramic-cardstock panel with cached gradients, bevels, and rims.
 */
fun Modifier.skeuoRaisedCard(
    cornerRadius: Dp = 20.dp,
    elevation: Dp = 7.dp,
    topColor: Color? = null,
    bottomColor: Color? = null,
    accentBorder: Color? = null,
    accentBorderWidth: Dp = 1.5.dp
): Modifier = composed {
    val ext = SanchayTheme.colors
    val shape: Shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val cTop = topColor ?: ext.cardTop
    val cBottom = bottomColor ?: ext.cardBottom
    this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = ext.dropShadowAmbient,
            spotColor = ext.dropShadowSpot
        )
        .clip(shape)
        .drawWithCache {
            val cr = cornerRadius.toPx()
            val crObj = CornerRadius(cr, cr)
            val fillBrush = Brush.verticalGradient(colors = listOf(cTop, cBottom))
            val rimBrush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, ext.bevelHighlight, ext.bevelHighlight, Color.Transparent)
            )
            val borderColor = accentBorder ?: ext.bevelShade
            val borderStroke = Stroke(width = if (accentBorder != null) accentBorderWidth.toPx() else 1.6f)
            val innerSize = Size(size.width - 1f, size.height - 1f)
            val rimStart = Offset(cr * 0.65f, 1.4f)
            val rimEnd = Offset(size.width - cr * 0.65f, 1.4f)

            onDrawWithContent {
                drawRect(brush = fillBrush)
                drawContent()
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(0.5f, 0.5f),
                    size = innerSize,
                    cornerRadius = crObj,
                    style = borderStroke
                )
                drawLine(brush = rimBrush, start = rimStart, end = rimEnd, strokeWidth = 2.1f)
            }
        }
}

/**
 * Recessed engraved trough/well with cached inner shadows and bottom highlight lip.
 */
fun Modifier.skeuoInsetWell(
    cornerRadius: Dp = 16.dp,
    backgroundColor: Color? = null
): Modifier = composed {
    val ext = SanchayTheme.colors
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val bg = backgroundColor ?: ext.insetBg
    this
        .clip(shape)
        .drawWithCache {
            val cr = cornerRadius.toPx()
            val crObj = CornerRadius(cr, cr)
            val topShadow = Brush.verticalGradient(
                colors = listOf(ext.insetTopShadow, Color.Transparent),
                startY = 0f,
                endY = minOf(size.height * 0.45f, 18f)
            )
            val leftShadow = Brush.horizontalGradient(
                colors = listOf(ext.insetTopShadow.copy(alpha = ext.insetTopShadow.alpha * 0.55f), Color.Transparent),
                startX = 0f,
                endX = minOf(size.width * 0.25f, 10f)
            )
            val bottomLip = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, ext.insetBottomHighlight, ext.insetBottomHighlight, Color.Transparent)
            )
            val perimeterColor = ext.insetTopShadow.copy(alpha = ext.insetTopShadow.alpha * 0.65f)
            val perimeterStroke = Stroke(width = 1.1f)
            val innerSize = Size(size.width - 1f, size.height - 1f)
            val lipStart = Offset(cr * 0.6f, size.height - 1.2f)
            val lipEnd = Offset(size.width - cr * 0.6f, size.height - 1.2f)

            onDrawWithContent {
                drawRect(color = bg)
                drawContent()
                drawRect(brush = topShadow)
                drawRect(brush = leftShadow)
                drawLine(brush = bottomLip, start = lipStart, end = lipEnd, strokeWidth = 1.8f)
                drawRoundRect(
                    color = perimeterColor,
                    topLeft = Offset(0.5f, 0.5f),
                    size = innerSize,
                    cornerRadius = crObj,
                    style = perimeterStroke
                )
            }
        }
}

/**
 * Stitched leather vault passbook card optimized with `drawWithCache`.
 * Pebble grain is rendered in a single batched `drawPoints()` call instead of hundreds of `drawCircle()`.
 */
@Composable
fun SkeuoLeatherCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val ext = SanchayTheme.colors
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    Box(
        modifier = modifier
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (ext.isDark) 0.85f else 0.38f),
                spotColor = Color.Black.copy(alpha = if (ext.isDark) 0.92f else 0.48f)
            )
            .clip(shape)
            .drawWithCache {
                val cr = cornerRadius.toPx()
                val bgBrush = Brush.linearGradient(
                    colors = listOf(ext.leatherTop, ext.leatherMid, ext.leatherBottom),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                val sheenBrush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.32f
                )
                // Batch leather pebble grain into a single PointMode.Points list!
                val step = 20f
                val pebblePoints = ArrayList<Offset>(((size.width / step) * (size.height / step)).toInt())
                var y = step / 2f
                var row = 0
                while (y < size.height) {
                    var x = if (row % 2 == 0) step / 2f else step
                    while (x < size.width) {
                        pebblePoints.add(Offset(x, y))
                        x += step
                    }
                    y += step * 0.9f
                    row++
                }
                val pebbleColor = Color.White.copy(alpha = 0.036f)
                val inset = 10.dp.toPx()
                val stitchRadius = (cr - inset * 0.65f).coerceAtLeast(8f)
                val stitchSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val stitchStroke = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(11f, 7f))
                )
                val topRimBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.30f),
                        Color.White.copy(alpha = 0.30f),
                        Color.Transparent
                    )
                )
                val borderStroke = Stroke(width = 1.6f)
                val outerCorner = CornerRadius(cr, cr)
                val outerSize = Size(size.width - 1f, size.height - 1f)

                onDrawWithContent {
                    drawRect(brush = bgBrush)
                    drawPoints(
                        points = pebblePoints,
                        pointMode = PointMode.Points,
                        color = pebbleColor,
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round
                    )
                    drawRect(brush = sheenBrush)
                    drawContent()
                    drawRoundRect(
                        color = ext.leatherStitch,
                        topLeft = Offset(inset, inset),
                        size = stitchSize,
                        cornerRadius = CornerRadius(stitchRadius, stitchRadius),
                        style = stitchStroke
                    )
                    drawLine(
                        brush = topRimBrush,
                        start = Offset(cr * 0.55f, 1.5f),
                        end = Offset(size.width - cr * 0.55f, 1.5f),
                        strokeWidth = 2.2f
                    )
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.48f),
                        topLeft = Offset(0.5f, 0.5f),
                        size = outerSize,
                        cornerRadius = outerCorner,
                        style = borderStroke
                    )
                }
            },
        content = content
    )
}

/**
 * Physical convex push-button with molded bottom skirt/lip that physically
 * depresses downward on touch with haptic feedback.
 */
@Composable
fun SkeuoPushButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    topColor: Color = SanchayTheme.colors.primaryBtnTop,
    bottomColor: Color = SanchayTheme.colors.primaryBtnBottom,
    lipColor: Color = SanchayTheme.colors.primaryBtnLip,
    cornerRadius: Dp = 999.dp,
    lipHeight: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    hapticOnClick: HapticFeedbackType = HapticFeedbackType.Confirm,
    fullWidth: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pressOffsetDp by animateDpAsState(
        targetValue = if (pressed && enabled) lipHeight * 0.78f else 0.dp,
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.InteractiveSpringDp,
        label = "btnDepress"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.InteractiveSpringFloat,
        label = "btnScale"
    )

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val ext = SanchayTheme.colors

    Box(
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(bottom = lipHeight)
    ) {
        // Lower molded lip/skirt resting on the surface
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = lipHeight)
                .shadow(
                    elevation = if (pressed) 2.dp else 6.dp,
                    shape = shape,
                    ambientColor = ext.dropShadowAmbient,
                    spotColor = ext.dropShadowSpot
                )
                .clip(shape)
                .background(if (enabled) lipColor else lipColor.copy(alpha = 0.45f))
        )

        // Top convex glossy cap
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
                .offset { IntOffset(0, pressOffsetDp.roundToPx()) }
                .clip(shape)
                .drawWithCache {
                    val capBrush = Brush.verticalGradient(
                        colors = if (enabled) listOf(topColor, bottomColor)
                        else listOf(topColor.copy(alpha = 0.5f), bottomColor.copy(alpha = 0.5f))
                    )
                    val glossBrush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
                        startY = 0f,
                        endY = size.height * 0.52f
                    )
                    val rimBrush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    )
                    val pillCorner = CornerRadius(size.height / 2f, size.height / 2f)
                    val rimStart = Offset(size.height * 0.35f, 1.5f)
                    val rimEnd = Offset(size.width - size.height * 0.35f, 1.5f)

                    onDrawWithContent {
                        drawRect(brush = capBrush)
                        drawRoundRect(brush = glossBrush, cornerRadius = pillCorner)
                        drawContent()
                        drawLine(brush = rimBrush, start = rimStart, end = rimEnd, strokeWidth = 2f)
                    }
                }
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(hapticOnClick)
                        onClick()
                    }
                )
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Embossed brushed-brass pill plaque for badges (e.g., `2x`, `365d Standard`).
 */
@Composable
fun SkeuoBrassPlaque(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val ext = SanchayTheme.colors
    val shape = remember { RoundedCornerShape(999.dp) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .shadow(2.dp, shape, ambientColor = Color.Black.copy(alpha = 0.35f))
            .clip(shape)
            .drawWithCache {
                val brassBrush = Brush.linearGradient(
                    colors = listOf(ext.brassTop, ext.brassMid, ext.brassBottom),
                    start = Offset.Zero,
                    end = Offset(0f, size.height)
                )
                val rimStroke = Stroke(width = 1.2f)
                val pillCorner = CornerRadius(size.height / 2f, size.height / 2f)
                onDrawWithContent {
                    drawRect(brush = brassBrush)
                    drawContent()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.42f),
                        cornerRadius = pillCorner,
                        style = rimStroke
                    )
                }
            }
            .padding(horizontal = 9.dp, vertical = 3.dp),
        content = content
    )
}
