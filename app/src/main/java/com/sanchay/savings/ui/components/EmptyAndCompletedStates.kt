package com.sanchay.savings.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sanchay.savings.ui.theme.ConfettiGold
import com.sanchay.savings.ui.theme.SanchayTheme

@Composable
fun EmptyStateIllustration(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.primaryContainer
    val outline = MaterialTheme.colorScheme.outline

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(116.dp)) {
            val w = size.width
            val h = size.height

            // Soft backdrop disc
            drawCircle(
                color = container.copy(alpha = 0.65f),
                radius = w * 0.42f,
                center = Offset(w * 0.5f, h * 0.52f)
            )

            // Stylized savings jar / piggy card
            drawRoundRect(
                color = primary.copy(alpha = 0.16f),
                topLeft = Offset(w * 0.27f, h * 0.34f),
                size = Size(w * 0.46f, h * 0.44f),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawRoundRect(
                color = primary,
                topLeft = Offset(w * 0.27f, h * 0.34f),
                size = Size(w * 0.46f, h * 0.44f),
                cornerRadius = CornerRadius(18f, 18f),
                style = Stroke(width = 4f)
            )
            // Jar lid
            drawRoundRect(
                color = primary,
                topLeft = Offset(w * 0.36f, h * 0.25f),
                size = Size(w * 0.28f, h * 0.09f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Falling coin
            drawCircle(
                color = ConfettiGold,
                radius = w * 0.085f,
                center = Offset(w * 0.5f, h * 0.15f)
            )
            // Decorative lines inside jar
            drawLine(
                color = outline,
                start = Offset(w * 0.36f, h * 0.55f),
                end = Offset(w * 0.64f, h * 0.55f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = primary.copy(alpha = 0.45f),
                start = Offset(w * 0.41f, h * 0.64f),
                end = Offset(w * 0.59f, h * 0.64f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = SanchayTheme.colors.secondaryText,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(text = actionLabel)
            }
        }
    }
}

@Composable
fun CompletedStateIllustration(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.primaryContainer

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(96.dp)) {
            val w = size.width
            val h = size.height
            drawCircle(
                color = container,
                radius = w * 0.44f,
                center = Offset(w * 0.5f, h * 0.5f)
            )
            drawCircle(
                color = ConfettiGold.copy(alpha = 0.85f),
                radius = w * 0.06f,
                center = Offset(w * 0.17f, h * 0.25f)
            )
            drawCircle(
                color = primary.copy(alpha = 0.65f),
                radius = w * 0.045f,
                center = Offset(w * 0.85f, h * 0.27f)
            )
            drawCircle(
                color = ConfettiGold.copy(alpha = 0.7f),
                radius = w * 0.04f,
                center = Offset(w * 0.82f, h * 0.79f)
            )
            val trophy = Path().apply {
                moveTo(w * 0.30f, h * 0.52f)
                lineTo(w * 0.44f, h * 0.66f)
                lineTo(w * 0.72f, h * 0.36f)
            }
            drawPath(
                path = trophy,
                color = primary,
                style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SanchayTheme.colors.secondaryText,
            textAlign = TextAlign.Center
        )
    }
}
