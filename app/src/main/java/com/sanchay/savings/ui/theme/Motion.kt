package com.sanchay.savings.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

object MotionTokens {
    val InteractiveSpringFloat = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val InteractiveSpringDp = spring<Dp>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val ProgressSpringFloat = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )
    val LayoutSpringOffset = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )
    val CheckmarkTween = tween<Float>(
        durationMillis = 260,
        easing = FastOutSlowInEasing
    )
    val CounterTween = tween<Float>(
        durationMillis = 500,
        easing = FastOutSlowInEasing
    )

    const val TILE_PRESS_SCALE = 0.94f
    const val CHIP_PRESS_SCALE = 0.97f
    const val STAGGER_STEP_MS = 30
    const val MAX_STAGGER_ITEMS = 12
    const val CONFETTI_DURATION_MS = 1400
    val ENTRANCE_OFFSET_Y = 24.dp
}

val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun rememberReducedMotion(): Boolean {
    val isInspection = LocalInspectionMode.current
    val context = LocalContext.current
    return remember(isInspection, context) {
        if (isInspection) {
            true
        } else {
            runCatching {
                val scale = Settings.Global.getFloat(
                    context.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                )
                scale == 0f
            }.getOrDefault(false)
        }
    }
}
