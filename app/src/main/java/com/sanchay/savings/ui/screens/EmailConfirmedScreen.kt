package com.sanchay.savings.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanchay.savings.ui.components.AnimatedCheckmark
import com.sanchay.savings.ui.components.ConfettiCelebrationOverlay
import com.sanchay.savings.ui.components.SkeuoBrassPlaque
import com.sanchay.savings.ui.components.SkeuoLeatherCard
import com.sanchay.savings.ui.components.SkeuoPushButton
import com.sanchay.savings.ui.components.skeuoDeskBackground
import com.sanchay.savings.ui.theme.SanchayTheme
import kotlinx.coroutines.delay

sealed interface EmailConfirmScreenState {
    data object Verifying : EmailConfirmScreenState
    data class Verified(
        val email: String,
        val autoSignedIn: Boolean,
        val subtitle: String
    ) : EmailConfirmScreenState
    data class Failed(val error: String) : EmailConfirmScreenState
}

/**
 * Tactile skeuomorphic confirmation screen shown when the user clicks the
 * Supabase email verification link and redirects back into Sanchay.
 * Celebrates with a stroked checkmark seal + confetti burst and smoothly
 * redirects straight into the app!
 */
@Composable
fun EmailConfirmedScreen(
    state: EmailConfirmScreenState,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SanchayTheme.colors
    var burstTrigger by remember { mutableStateOf(0L) }
    var countdown by remember { mutableIntStateOf(3) }
    val sealScale = remember { Animatable(0.65f) }

    val embossShadow = Shadow(
        color = Color.Black.copy(alpha = 0.55f),
        offset = Offset(0f, 2f),
        blurRadius = 3f
    )

    LaunchedEffect(state) {
        if (state is EmailConfirmScreenState.Verified) {
            burstTrigger = System.nanoTime()
            sealScale.animateTo(1.08f, animationSpec = tween(260))
            sealScale.animateTo(1f, animationSpec = tween(180))
            if (state.autoSignedIn) {
                for (sec in 3 downTo 1) {
                    countdown = sec
                    delay(900L)
                }
                onContinue()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .skeuoDeskBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SkeuoLeatherCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (state) {
                        EmailConfirmScreenState.Verifying -> {
                            CircularProgressIndicator(
                                color = ext.brassTop,
                                strokeWidth = 3.5.dp,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = "Confirming your email…",
                                style = MaterialTheme.typography.headlineSmall.copy(shadow = embossShadow),
                                color = Color(0xFFFAF6EC),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Linking your account and syncing your savings ledger.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD6EBD9),
                                textAlign = TextAlign.Center
                            )
                        }

                        is EmailConfirmScreenState.Verified -> {
                            // Raised Emerald & Brass Verification Seal
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(92.dp)
                                    .scale(sealScale.value)
                                    .shadow(12.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF4BE0A2), Color(0xFF1B9664))
                                        )
                                    )
                                    .border(3.dp, ext.brassTop, CircleShape)
                            ) {
                                AnimatedCheckmark(
                                    checked = true,
                                    color = Color(0xFF042618),
                                    strokeWidth = 5.dp,
                                    modifier = Modifier.size(48.dp)
                                )
                            }

                            SkeuoBrassPlaque {
                                Text(
                                    text = "EMAIL VERIFIED",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    ),
                                    color = Color(0xFF281B04)
                                )
                            }

                            Text(
                                text = "Welcome Aboard!",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    shadow = embossShadow
                                ),
                                color = Color(0xFFFAF6EC),
                                textAlign = TextAlign.Center
                            )

                            if (state.email.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.Black.copy(alpha = 0.28f))
                                        .border(1.dp, ext.brassMid.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = null,
                                        tint = Color(0xFF6EE7B7),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = state.email,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFFAF6EC)
                                    )
                                }
                            }

                            Text(
                                text = state.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD6EBD9),
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            SkeuoPushButton(
                                onClick = onContinue,
                                fullWidth = true,
                                topColor = Color(0xFFF6DF99),
                                bottomColor = Color(0xFFC89635),
                                lipColor = Color(0xFF6B4B10),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (state.autoSignedIn) {
                                        "Open Sanchay (${countdown}s)"
                                    } else {
                                        "Continue to Sign In"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF281B04)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = Color(0xFF281B04),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        is EmailConfirmScreenState.Failed -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.errorContainer)
                                    .border(2.dp, MaterialTheme.colorScheme.error, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(40.dp)
                                )
                            }

                            Text(
                                text = "Verification Issue",
                                style = MaterialTheme.typography.headlineSmall.copy(shadow = embossShadow),
                                color = Color(0xFFFAF6EC),
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = state.error,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFDE8E8),
                                textAlign = TextAlign.Center
                            )

                            SkeuoPushButton(
                                onClick = onContinue,
                                fullWidth = true,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Back to Sign In",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (burstTrigger != 0L) {
            ConfettiCelebrationOverlay(
                triggerId = burstTrigger,
                milestonePercent = 100,
                onFinished = { burstTrigger = 0L },
                showBanner = false
            )
        }
    }
}
