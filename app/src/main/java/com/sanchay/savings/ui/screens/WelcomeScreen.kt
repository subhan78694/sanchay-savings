package com.sanchay.savings.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanchay.savings.ui.components.MorphingChipRow
import com.sanchay.savings.ui.components.SkeuoBrassPlaque
import com.sanchay.savings.ui.components.SkeuoLeatherCard
import com.sanchay.savings.ui.components.SkeuoPushButton
import com.sanchay.savings.ui.components.skeuoDeskBackground
import com.sanchay.savings.ui.components.skeuoInsetWell
import com.sanchay.savings.ui.components.skeuoRaisedCard
import com.sanchay.savings.ui.theme.SanchayTheme

@Composable
fun WelcomeScreen(
    isBusy: Boolean,
    errorMessage: String?,
    noticeMessage: String?,
    needsConfirmationEmail: String?,
    onEmailSignIn: (String, String) -> Unit,
    onEmailSignUp: (String, String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onResendConfirmation: (String) -> Unit,
    onClearFeedback: () -> Unit,
    onSkipOffline: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = SanchayTheme.colors
    var isCreateAccount by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // If signup sent a confirmation email, smoothly switch user to Sign In tab
    LaunchedEffect(needsConfirmationEmail, noticeMessage) {
        if (needsConfirmationEmail != null && noticeMessage != null && isCreateAccount) {
            isCreateAccount = false
            confirmPassword = ""
        }
    }

    val embossShadow = Shadow(
        color = Color.Black.copy(alpha = 0.55f),
        offset = Offset(0f, 2f),
        blurRadius = 3f
    )

    val submit: () -> Unit = {
        if (isCreateAccount) {
            onEmailSignUp(email, password, confirmPassword)
        } else {
            onEmailSignIn(email, password)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .skeuoDeskBackground()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Stitched Leather Vault Emblem Card
        SkeuoLeatherCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(10.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(ext.brassTop, ext.brassMid, ext.brassBottom)))
                        .border(2.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                ) {
                    Canvas(modifier = Modifier.size(44.dp)) {
                        val w = size.width
                        val h = size.height
                        drawCircle(
                            color = Color(0xFF5D3D08).copy(alpha = 0.35f),
                            radius = w * 0.68f,
                            center = Offset(w / 2f, h / 2f),
                            style = Stroke(width = 2.5f)
                        )
                        val path = Path().apply {
                            moveTo(w * 0.24f, h * 0.22f)
                            lineTo(w * 0.78f, h * 0.22f)
                            moveTo(w * 0.24f, h * 0.40f)
                            lineTo(w * 0.78f, h * 0.40f)
                            moveTo(w * 0.38f, h * 0.22f)
                            cubicTo(w * 0.66f, h * 0.22f, w * 0.68f, h * 0.58f, w * 0.34f, h * 0.58f)
                            lineTo(w * 0.27f, h * 0.58f)
                            lineTo(w * 0.66f, h * 0.85f)
                        }
                        drawPath(
                            path = path,
                            color = Color(0xFF281B04),
                            style = Stroke(width = 5.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }

                SkeuoBrassPlaque {
                    Text(
                        text = "CLOUD SAVINGS PASSBOOK",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = Color(0xFF281B04)
                    )
                }

                Text(
                    text = "Welcome to Sanchay",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        shadow = embossShadow
                    ),
                    color = Color(0xFFFAF6EC),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Sign in with email to back up and auto-sync your savings challenges across devices via Supabase.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD6EBD9),
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WelcomeBadge(Icons.Rounded.AutoAwesome, "4 Formulas", Modifier.weight(1f))
                    WelcomeBadge(Icons.Rounded.CloudSync, "Auto-Sync", Modifier.weight(1f))
                    WelcomeBadge(Icons.Rounded.CurrencyRupee, "en-IN", Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Direct Email Login Card (always open, zero redirects)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .skeuoRaisedCard(cornerRadius = 24.dp, elevation = 8.dp)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MorphingChipRow(
                items = listOf("Sign In", "Create Account"),
                selectedIndex = if (isCreateAccount) 1 else 0,
                onSelect = {
                    isCreateAccount = it == 1
                    onClearFeedback()
                },
                scrollable = false,
                equalWidth = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    onClearFeedback()
                },
                label = { Text("Email address") },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    onClearFeedback()
                },
                label = { Text("Password (min 6 chars)") },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password"
                        )
                    }
                },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = if (isCreateAccount) ImeAction.Next else ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { if (!isCreateAccount && !isBusy) submit() }
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = isCreateAccount,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        onClearFeedback()
                    },
                    label = { Text("Confirm password") },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (!isBusy) submit() }
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Success notice (confirmation sent / reset sent)
            if (!noticeMessage.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .skeuoInsetWell(cornerRadius = 12.dp, backgroundColor = ext.sealTop)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = noticeMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.paidTileContent
                    )
                }
            }

            // Error notice
            if (!errorMessage.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .skeuoInsetWell(
                            cornerRadius = 12.dp,
                            backgroundColor = MaterialTheme.colorScheme.errorContainer
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            SkeuoPushButton(
                onClick = submit,
                enabled = !isBusy,
                fullWidth = true,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = when {
                        isBusy && isCreateAccount -> "Creating account…"
                        isBusy -> "Signing in…"
                        isCreateAccount -> "Create Account & Sync"
                        else -> "Sign In & Auto-Sync"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            // Helper row: Forgot Password / Resend Confirmation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isCreateAccount) {
                    TextButton(
                        onClick = { onForgotPassword(email) },
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Forgot password?",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(4.dp))
                }

                if (!needsConfirmationEmail.isNullOrBlank()) {
                    TextButton(
                        onClick = { onResendConfirmation(needsConfirmationEmail) },
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Resend confirmation",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.warningText
                        )
                    }
                }
            }
        }

        TextButton(
            onClick = onSkipOffline,
            modifier = Modifier.padding(top = 6.dp)
        ) {
            Text(
                text = "Continue offline for now",
                style = MaterialTheme.typography.labelLarge,
                color = ext.secondaryText
            )
        }
    }
}

@Composable
private fun WelcomeBadge(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.24f))
            .border(1.dp, Color(0xFFE5CE96).copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFFF3D98B),
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color(0xFFFAF6EC),
            maxLines = 1
        )
    }
}
