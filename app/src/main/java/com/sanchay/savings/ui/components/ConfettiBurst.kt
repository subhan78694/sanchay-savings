package com.sanchay.savings.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sanchay.savings.ui.theme.ConfettiCream
import com.sanchay.savings.ui.theme.ConfettiEmerald
import com.sanchay.savings.ui.theme.ConfettiGold
import com.sanchay.savings.ui.theme.ConfettiMint
import com.sanchay.savings.ui.theme.LocalReducedMotion
import com.sanchay.savings.ui.theme.MotionTokens
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val x0: Float,
    val y0: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val rotation0: Float,
    val spin: Float,
    val color: Color,
    val isCircle: Boolean
)

/**
 * Lightweight Canvas confetti burst (emerald, gold, mint particles with gravity,
 * air drag, and rotation decay over 1.4s). Respects reduced motion by collapsing
 * to a clean fade + subtle badge pulse.
 */
@Composable
fun ConfettiCelebrationOverlay(
    triggerId: Long,
    milestonePercent: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    showBanner: Boolean = true
) {
    if (triggerId == 0L) return

    val reducedMotion = LocalReducedMotion.current
    val progress = remember(triggerId) { Animatable(0f) }

    val particles = remember(triggerId) {
        val rng = Random(triggerId)
        val palette = listOf(ConfettiEmerald, ConfettiGold, ConfettiMint, ConfettiCream, Color(0xFF059669))
        List(72) {
            val angle = -Math.PI * (0.15 + rng.nextDouble() * 0.70)
            val speed = 0.55f + rng.nextFloat() * 0.85f
            ConfettiParticle(
                x0 = 0.5f + (rng.nextFloat() - 0.5f) * 0.16f,
                y0 = 0.34f + (rng.nextFloat() - 0.5f) * 0.06f,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat(),
                size = 8f + rng.nextFloat() * 12f,
                rotation0 = rng.nextFloat() * 360f,
                spin = (rng.nextFloat() - 0.5f) * 720f,
                color = palette[rng.nextInt(palette.size)],
                isCircle = rng.nextFloat() < 0.38f
            )
        }
    }

    LaunchedEffect(triggerId) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (reducedMotion) 950 else MotionTokens.CONFETTI_DURATION_MS,
                easing = LinearEasing
            )
        )
        onFinished()
    }

    val t = progress.value

    Box(modifier = modifier.fillMaxSize()) {
        if (!reducedMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val timeSec = t * (MotionTokens.CONFETTI_DURATION_MS / 1000f)
                val gravity = 0.92f
                val drag = 0.985f.pow(timeSec * 60f)
                val alphaFade = (1f - ((t - 0.65f) / 0.35f).coerceIn(0f, 1f))

                particles.forEach { p ->
                    val px = (p.x0 + p.vx * timeSec * 0.58f * drag) * w
                    val py = (p.y0 + p.vy * timeSec * 0.72f * drag + 0.5f * gravity * timeSec * timeSec) * h
                    val rot = p.rotation0 + p.spin * timeSec * (1f - 0.35f * t)
                    val color = p.color.copy(alpha = alphaFade * 0.95f)

                    rotate(degrees = rot, pivot = Offset(px, py)) {
                        if (p.isCircle) {
                            drawCircle(
                                color = color,
                                radius = p.size * 0.52f,
                                center = Offset(px, py)
                            )
                        } else {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(px - p.size * 0.65f, py - p.size * 0.32f),
                                size = Size(p.size * 1.3f, p.size * 0.64f),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }
                }
            }
        }

        if (showBanner) {
            // Celebratory floating milestone badge pulse
            val badgeAlpha = when {
                t < 0.14f -> t / 0.14f
                t > 0.75f -> ((1f - t) / 0.25f).coerceIn(0f, 1f)
                else -> 1f
            }
            val badgeScale = if (reducedMotion) {
                1f
            } else {
                when {
                    t < 0.20f -> 0.8f + (t / 0.20f) * 0.28f
                    t < 0.34f -> 1.08f - ((t - 0.20f) / 0.14f) * 0.08f
                    else -> 1f
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 88.dp)
                    .alpha(badgeAlpha)
                    .scale(badgeScale)
                    .background(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = if (milestonePercent >= 100) {
                        "100% Challenge Complete!"
                    } else {
                        "$milestonePercent% Milestone Unlocked"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}
