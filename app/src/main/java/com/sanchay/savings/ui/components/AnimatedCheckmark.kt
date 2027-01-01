package com.sanchay.savings.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sanchay.savings.ui.theme.LocalReducedMotion
import com.sanchay.savings.ui.theme.MotionTokens

/**
 * Animated SVG-style checkmark that strokes from 0f to 1f using PathMeasure
 * over 260ms with FastOutSlowInEasing. Fast-paths static checked state so
 * recycled scrolling rows incur zero PathMeasure allocations.
 */
@Composable
fun AnimatedCheckmark(
    checked: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.dp
) {
    val reducedMotion = LocalReducedMotion.current
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.CheckmarkTween,
        label = "checkmarkStroke"
    )
    val fullPath = remember { Path() }
    val segmentPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    Canvas(modifier = modifier) {
        if (progress <= 0.01f) return@Canvas
        val w = size.width
        val h = size.height
        val stroke = Stroke(
            width = strokeWidth.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        fullPath.reset()
        fullPath.moveTo(w * 0.20f, h * 0.54f)
        fullPath.lineTo(w * 0.42f, h * 0.76f)
        fullPath.lineTo(w * 0.82f, h * 0.28f)

        if (progress >= 0.99f) {
            drawPath(path = fullPath, color = color, style = stroke)
            return@Canvas
        }

        pathMeasure.setPath(fullPath, forceClosed = false)
        segmentPath.reset()
        pathMeasure.getSegment(
            startDistance = 0f,
            stopDistance = pathMeasure.length * progress,
            destination = segmentPath,
            startWithMoveTo = true
        )
        drawPath(path = segmentPath, color = color, style = stroke)
    }
}
