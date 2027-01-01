package com.sanchay.savings.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import com.sanchay.savings.domain.CurrencyFormatter
import com.sanchay.savings.ui.theme.LocalReducedMotion
import com.sanchay.savings.ui.theme.tabular
import kotlin.math.abs
import kotlin.math.roundToLong

private val SmoothCountOutEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val SmoothDigitRollEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Silky-smooth Indian Rupee counter with exact Double-precision interpolation,
 * luxury ease-out deceleration (`780ms`), subtle upward bump pop on increase,
 * optional entrance count-up from 0, and tabular numerals (`tnum`).
 */
@Composable
fun AnimatedRupeeText(
    amount: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    prefix: String = "",
    suffix: String = "",
    durationMillis: Int = 780,
    animateFromZero: Boolean = false
) {
    val reducedMotion = LocalReducedMotion.current
    var displayed by remember { mutableLongStateOf(if (animateFromZero && !reducedMotion) 0L else amount) }
    val pulseScale = remember { Animatable(1f) }
    val animProgress = remember { Animatable(1f) }

    LaunchedEffect(amount, reducedMotion) {
        if (reducedMotion) {
            displayed = amount
            pulseScale.snapTo(1f)
            return@LaunchedEffect
        }

        val startVal = displayed
        if (startVal == amount) return@LaunchedEffect

        val increasing = amount > startVal
        val distance = abs(amount - startVal)
        // Adaptive duration: tiny changes (e.g. +₹2) still feel smooth, large jumps glide luxuriously
        val adaptiveDuration = when {
            distance <= 5L -> 340
            distance <= 50L -> 500
            distance <= 1_000L -> 650
            else -> durationMillis
        }

        // Tactile micro-pop when value increases
        if (increasing) {
            pulseScale.snapTo(1f)
            pulseScale.animateTo(1.06f, animationSpec = tween(140, easing = SmoothDigitRollEasing))
            pulseScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    LaunchedEffect(amount, reducedMotion) {
        if (reducedMotion) {
            displayed = amount
            return@LaunchedEffect
        }

        val startVal = displayed
        if (startVal == amount) return@LaunchedEffect

        val distance = abs(amount - startVal)
        val adaptiveDuration = when {
            distance <= 5L -> 340
            distance <= 50L -> 500
            distance <= 1_000L -> 650
            else -> durationMillis
        }

        val startDouble = startVal.toDouble()
        val deltaDouble = (amount - startVal).toDouble()

        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = adaptiveDuration, easing = SmoothCountOutEasing)
        ) {
            displayed = (startDouble + deltaDouble * value).roundToLong()
        }
        displayed = amount
    }

    val formatted = remember(displayed, prefix, suffix) {
        "$prefix${CurrencyFormatter.formatInr(displayed)}$suffix"
    }

    Text(
        text = formatted,
        modifier = modifier.graphicsLayer {
            scaleX = pulseScale.value
            scaleY = pulseScale.value
        },
        style = style.tabular(),
        color = color,
        maxLines = 1
    )
}

/**
 * Smooth odometer-style digit wheel counter for streaks, counts, and percentages.
 * Interpolates smoothly between values with vertical digit rolling and subtle
 * bump pop, locked to tabular numerals (`tnum`) so nothing jitters horizontally.
 */
@Composable
fun OdometerCounterText(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    prefix: String = "",
    suffix: String = "",
    animateFromZero: Boolean = false
) {
    val reducedMotion = LocalReducedMotion.current
    val tabularStyle = style.tabular()
    var shownValue by remember { mutableLongStateOf(if (animateFromZero && !reducedMotion) 0L else value.toLong()) }
    val pulseScale = remember { Animatable(1f) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(value, reducedMotion) {
        if (reducedMotion) {
            shownValue = value.toLong()
            pulseScale.snapTo(1f)
            return@LaunchedEffect
        }
        val start = shownValue
        val target = value.toLong()
        if (start == target) return@LaunchedEffect

        val delta = target - start
        val absDelta = abs(delta)

        // If it's a small change (1..3), let the crisp vertical digit wheel handle it directly
        if (absDelta <= 3L) {
            shownValue = target
        } else {
            // For larger jumps (e.g. 0% -> 25%), glide smoothly through intermediate numbers
            progress.snapTo(0f)
            val duration = (340 + (absDelta * 12).coerceAtMost(380)).toInt()
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = duration, easing = SmoothCountOutEasing)
            ) {
                shownValue = (start + delta * this.value).roundToLong()
            }
            shownValue = target
        }
    }

    LaunchedEffect(value, reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        if (value > 0) {
            pulseScale.animateTo(1.07f, tween(130, easing = SmoothDigitRollEasing))
            pulseScale.animateTo(
                1f,
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val digits = shownValue.toString()

    if (reducedMotion) {
        Text(
            text = "$prefix$digits$suffix",
            modifier = modifier,
            style = tabularStyle,
            color = color,
            maxLines = 1
        )
        return
    }

    Row(
        modifier = modifier.graphicsLayer {
            scaleX = pulseScale.value
            scaleY = pulseScale.value
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prefix.isNotEmpty()) {
            Text(text = prefix, style = tabularStyle, color = color, maxLines = 1)
        }
        digits.forEachIndexed { index, ch ->
            val keyFromRight = digits.length - index
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    val rollingUp = targetState >= initialState
                    (slideInVertically(animationSpec = tween(240, easing = SmoothDigitRollEasing)) { h ->
                        if (rollingUp) h * 3 / 4 else -h * 3 / 4
                    } + fadeIn(tween(180))) togetherWith
                        (slideOutVertically(animationSpec = tween(240, easing = SmoothDigitRollEasing)) { h ->
                            if (rollingUp) -h * 3 / 4 else h * 3 / 4
                        } + fadeOut(tween(140)))
                },
                label = "digit_$keyFromRight"
            ) { targetChar ->
                Text(
                    text = targetChar.toString(),
                    style = tabularStyle,
                    color = color,
                    maxLines = 1
                )
            }
        }
        if (suffix.isNotEmpty()) {
            Text(text = suffix, style = tabularStyle, color = color, maxLines = 1)
        }
    }
}
