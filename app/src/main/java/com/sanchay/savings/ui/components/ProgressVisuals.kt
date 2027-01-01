package com.sanchay.savings.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sanchay.savings.ui.theme.LocalReducedMotion
import com.sanchay.savings.ui.theme.MotionTokens
import com.sanchay.savings.ui.theme.SanchayTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Skeuomorphic recessed glass liquid tube progress bar with inner trough shadow,
 * glossy beveled emerald fill, bright top specular streak, and subtle moving glint.
 */
@Composable
fun ShimmerProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    trackColor: Color,
    fillColor: Color,
    shimmerActive: Boolean = true
) {
    val reducedMotion = LocalReducedMotion.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.ProgressSpringFloat,
        label = "progressBarFill"
    )

    val shimmerOffset = if (!reducedMotion && shimmerActive && animatedProgress > 0.02f) {
        val infinite = rememberInfiniteTransition(label = "barShimmer")
        val value by infinite.animateFloat(
            initialValue = -0.3f,
            targetValue = 1.3f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmerX"
        )
        value
    } else {
        -1f
    }

    val shape = RoundedCornerShape(height / 2)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
    ) {
        val corner = CornerRadius(size.height / 2f, size.height / 2f)
        // Recessed velvet/glass groove background
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0.42f),
                    trackColor,
                    trackColor.copy(alpha = 0.85f)
                )
            ),
            cornerRadius = corner,
            size = size
        )

        val fillWidth = (size.width * animatedProgress).coerceAtLeast(0f)
        if (fillWidth > 0f) {
            // Convex glossy liquid fill
            val brightTop = Color(
                red = (fillColor.red * 1.18f + 0.14f).coerceIn(0f, 1f),
                green = (fillColor.green * 1.16f + 0.12f).coerceIn(0f, 1f),
                blue = (fillColor.blue * 1.12f + 0.08f).coerceIn(0f, 1f),
                alpha = 1f
            )
            val deepBottom = Color(
                red = (fillColor.red * 0.72f).coerceIn(0f, 1f),
                green = (fillColor.green * 0.72f).coerceIn(0f, 1f),
                blue = (fillColor.blue * 0.72f).coerceIn(0f, 1f),
                alpha = 1f
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(brightTop, fillColor, deepBottom)
                ),
                cornerRadius = corner,
                size = Size(fillWidth, size.height)
            )

            // Crisp horizontal glass specular highlight on upper third
            if (fillWidth > size.height * 0.9f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.36f),
                    topLeft = Offset(size.height * 0.25f, size.height * 0.14f),
                    size = Size(fillWidth - size.height * 0.5f, size.height * 0.28f),
                    cornerRadius = CornerRadius(size.height * 0.2f, size.height * 0.2f)
                )
            }

            if (shimmerOffset >= -0.3f) {
                val bandWidth = size.width * 0.28f
                val startX = shimmerOffset * fillWidth - bandWidth / 2f
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.35f),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + bandWidth, size.height)
                    ),
                    cornerRadius = corner,
                    size = Size(fillWidth, size.height)
                )
            }
        }

        // Bottom inner bright lip of groove
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(0.5f, 0.5f),
            size = Size(size.width - 1f, size.height - 1f),
            cornerRadius = corner,
            style = Stroke(width = 1.2f)
        )
    }
}

/**
 * Skeuomorphic watch-dial / brass gauge progress ring with recessed outer bezel,
 * subtle engraved dial ticks, glossy emerald arc, and raised center medallion.
 */
@Composable
fun AnimatedProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 14.dp,
    trackColor: Color,
    progressColor: Color,
    accentGlowColor: Color = progressColor.copy(alpha = 0.35f),
    centerContent: @Composable () -> Unit = {}
) {
    val ext = SanchayTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.ProgressSpringFloat,
        label = "ringFill"
    )

    val shimmerAngle = if (!reducedMotion && animatedProgress > 0.04f) {
        val infinite = rememberInfiniteTransition(label = "ringShimmer")
        val angle by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "ringSweepAngle"
        )
        angle
    } else {
        0f
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 4f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = minOf(size.width, size.height) / 2f

            // Outer brushed metallic bezel ring
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(ext.bevelHighlight, ext.bevelShade),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height)
                ),
                radius = outerRadius - 1f,
                center = center,
                style = Stroke(width = 3f)
            )

            // Recessed dial groove track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            // Inner dark groove depth ring
            drawArc(
                color = Color.Black.copy(alpha = if (ext.isDark) 0.52f else 0.14f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset + strokePx * 0.25f, inset + strokePx * 0.25f),
                size = Size(arcSize.width - strokePx * 0.5f, arcSize.height - strokePx * 0.5f),
                style = Stroke(width = 2f)
            )

            // Engraved watch-dial ticks (12 major ticks)
            val tickRadiusOuter = outerRadius - strokePx - 10f
            val tickRadiusInner = tickRadiusOuter - 6f
            for (i in 0 until 12) {
                val angleRad = (i * 30.0 - 90.0) * PI / 180.0
                val isQuarter = i % 3 == 0
                drawLine(
                    color = if (isQuarter) ext.brassMid.copy(alpha = 0.85f)
                    else ext.secondaryText.copy(alpha = 0.32f),
                    start = Offset(
                        center.x + (tickRadiusInner * cos(angleRad)).toFloat(),
                        center.y + (tickRadiusInner * sin(angleRad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (tickRadiusOuter * cos(angleRad)).toFloat(),
                        center.y + (tickRadiusOuter * sin(angleRad)).toFloat()
                    ),
                    strokeWidth = if (isQuarter) 3f else 1.8f,
                    cap = StrokeCap.Round
                )
            }

            // Main progress arc
            val sweep = animatedProgress * 360f
            if (sweep > 0.5f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                // Gloss specular rim on filled arc
                drawArc(
                    color = Color.White.copy(alpha = 0.28f),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset - strokePx * 0.14f, inset - strokePx * 0.14f),
                    size = Size(arcSize.width + strokePx * 0.28f, arcSize.height + strokePx * 0.28f),
                    style = Stroke(width = strokePx * 0.28f, cap = StrokeCap.Round)
                )

                // Subtle moving shimmer glint
                if (!reducedMotion && sweep > 25f) {
                    val localAngle = (shimmerAngle % sweep)
                    val highlightSweep = minOf(36f, sweep * 0.25f)
                    drawArc(
                        color = accentGlowColor.copy(alpha = 0.52f),
                        startAngle = -90f + localAngle,
                        sweepAngle = highlightSweep.coerceAtMost(sweep - localAngle),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx * 0.52f, cap = StrokeCap.Round)
                    )
                }
            }
        }

        // Raised center porcelain/slate medallion
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .shadow(4.dp, RoundedCornerShape(999.dp))
                .skeuoRaisedCard(
                    cornerRadius = 999.dp,
                    elevation = 4.dp,
                    topColor = ext.keycapTop,
                    bottomColor = ext.keycapBottom
                )
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            centerContent()
        }
    }
}
