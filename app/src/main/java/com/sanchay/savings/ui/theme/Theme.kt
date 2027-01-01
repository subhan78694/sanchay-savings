package com.sanchay.savings.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.sanchay.savings.data.prefs.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = PrimaryEmeraldLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerMintLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondarySlateLight,
    onSecondary = Color(0xFFFDFBF6),
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = TertiaryGoldLight,
    onTertiary = Color(0xFFFDFBF6),
    tertiaryContainer = TertiaryContainerAmberLight,
    onTertiaryContainer = TertiaryGoldLight,
    background = CanvasLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceCardLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = SecondarySlateLight,
    surfaceContainerLowest = Color(0xFFFBF9F4),
    surfaceContainerLow = Color(0xFFF3EFE6),
    surfaceContainer = SurfaceCardLight,
    surfaceContainerHigh = Color(0xFFE3DDD1),
    surfaceContainerHighest = Color(0xFFD6CFC2),
    outline = OutlineLight,
    outlineVariant = HairlineLight,
    error = ErrorLight,
    errorContainer = ErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryEmeraldDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerTealDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondarySlateDark,
    onSecondary = Color(0xFF141817),
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryGoldDark,
    onTertiary = Color(0xFF3A2706),
    tertiaryContainer = TertiaryContainerAmberDark,
    onTertiaryContainer = TertiaryGoldDark,
    background = CanvasDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceCardDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = SecondarySlateDark,
    surfaceContainerLowest = Color(0xFF131716),
    surfaceContainerLow = Color(0xFF1E2321),
    surfaceContainer = SurfaceCardDark,
    surfaceContainerHigh = Color(0xFF1A1F1E),
    surfaceContainerHighest = Color(0xFF121615),
    outline = OutlineDark,
    outlineVariant = HairlineDark,
    error = ErrorDark,
    errorContainer = ErrorContainerDark
)

@Immutable
data class SanchayExtendedColors(
    val hairlineBorder: Color,
    val warningText: Color,
    val warningContainer: Color,
    val secondaryText: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val paidTileContainer: Color,
    val paidTileContent: Color,
    val isDark: Boolean,
    // Skeuomorphic material tokens
    val canvasCenter: Color,
    val canvasEdge: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val bevelHighlight: Color,
    val bevelShade: Color,
    val insetBg: Color,
    val insetTopShadow: Color,
    val insetBottomHighlight: Color,
    val dropShadowAmbient: Color,
    val dropShadowSpot: Color,
    val leatherTop: Color,
    val leatherMid: Color,
    val leatherBottom: Color,
    val leatherStitch: Color,
    val brassTop: Color,
    val brassMid: Color,
    val brassBottom: Color,
    val keycapTop: Color,
    val keycapBottom: Color,
    val keycapLip: Color,
    val sealTop: Color,
    val sealBottom: Color,
    val primaryBtnTop: Color,
    val primaryBtnBottom: Color,
    val primaryBtnLip: Color
)

val LocalSanchayColors = staticCompositionLocalOf {
    SanchayExtendedColors(
        hairlineBorder = HairlineLight,
        warningText = TertiaryGoldLight,
        warningContainer = TertiaryContainerAmberLight,
        secondaryText = SecondarySlateLight,
        heroGradientStart = PrimaryEmeraldLightTop,
        heroGradientEnd = PrimaryEmeraldLightBottom,
        paidTileContainer = PrimaryContainerMintLight,
        paidTileContent = OnPrimaryContainerLight,
        isDark = false,
        canvasCenter = CanvasLight,
        canvasEdge = CanvasLightEdge,
        cardTop = SurfaceCardLight,
        cardBottom = SurfaceCardLightBottom,
        bevelHighlight = Color(0xEEFFFFFF),
        bevelShade = Color(0x38504637),
        insetBg = Color(0xFFD9D2C4),
        insetTopShadow = Color(0x3D3E3528),
        insetBottomHighlight = Color(0xB8FFFFFF),
        dropShadowAmbient = Color(0x2842392B),
        dropShadowSpot = Color(0x403D3426),
        leatherTop = Color(0xFF1E6643),
        leatherMid = Color(0xFF11472E),
        leatherBottom = Color(0xFF092B1C),
        leatherStitch = Color(0x9AEED080),
        brassTop = BrassHighlight,
        brassMid = BrassMid,
        brassBottom = BrassShadow,
        keycapTop = Color(0xFFFCFBF7),
        keycapBottom = Color(0xFFE5DFD3),
        keycapLip = Color(0xFFBFB7A7),
        sealTop = Color(0xFFBAE0CA),
        sealBottom = Color(0xFF9AD0B1),
        primaryBtnTop = PrimaryEmeraldLightTop,
        primaryBtnBottom = PrimaryEmeraldLightBottom,
        primaryBtnLip = Color(0xFF062516)
    )
}

object SanchayTheme {
    val colors: SanchayExtendedColors
        @Composable get() = LocalSanchayColors.current
}

@Composable
fun SanchayTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColors: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        useDynamicColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val extended = if (darkTheme) {
        SanchayExtendedColors(
            hairlineBorder = HairlineDark,
            warningText = TertiaryGoldDark,
            warningContainer = TertiaryContainerAmberDark,
            secondaryText = SecondarySlateDark,
            heroGradientStart = Color(0xFF1A5A3E),
            heroGradientEnd = Color(0xFF0B2C1F),
            paidTileContainer = colorScheme.primaryContainer,
            paidTileContent = colorScheme.onPrimaryContainer,
            isDark = true,
            canvasCenter = CanvasDark,
            canvasEdge = CanvasDarkEdge,
            cardTop = SurfaceCardDark,
            cardBottom = SurfaceCardDarkBottom,
            bevelHighlight = Color(0x28FFFFFF),
            bevelShade = Color(0x88000000),
            insetBg = Color(0xFF121615),
            insetTopShadow = Color(0x99000000),
            insetBottomHighlight = Color(0x1FFFFFFF),
            dropShadowAmbient = Color(0x99000000),
            dropShadowSpot = Color(0xCC000000),
            leatherTop = Color(0xFF1B573D),
            leatherMid = Color(0xFF0F3827),
            leatherBottom = Color(0xFF082016),
            leatherStitch = Color(0x8AE8C76E),
            brassTop = Color(0xFFF3DA8F),
            brassMid = Color(0xFFC89B3B),
            brassBottom = Color(0xFF7B5614),
            keycapTop = Color(0xFF313936),
            keycapBottom = Color(0xFF212725),
            keycapLip = Color(0xFF111514),
            sealTop = Color(0xFF0D4430),
            sealBottom = Color(0xFF145940),
            primaryBtnTop = Color(0xFF4BE0A2),
            primaryBtnBottom = Color(0xFF1B9664),
            primaryBtnLip = Color(0xFF0B4E32)
        )
    } else {
        SanchayExtendedColors(
            hairlineBorder = HairlineLight,
            warningText = TertiaryGoldLight,
            warningContainer = TertiaryContainerAmberLight,
            secondaryText = SecondarySlateLight,
            heroGradientStart = PrimaryEmeraldLightTop,
            heroGradientEnd = PrimaryEmeraldLightBottom,
            paidTileContainer = colorScheme.primaryContainer,
            paidTileContent = colorScheme.onPrimaryContainer,
            isDark = false,
            canvasCenter = CanvasLight,
            canvasEdge = CanvasLightEdge,
            cardTop = SurfaceCardLight,
            cardBottom = SurfaceCardLightBottom,
            bevelHighlight = Color(0xEEFFFFFF),
            bevelShade = Color(0x38504637),
            insetBg = Color(0xFFD9D2C4),
            insetTopShadow = Color(0x3D3E3528),
            insetBottomHighlight = Color(0xB8FFFFFF),
            dropShadowAmbient = Color(0x2842392B),
            dropShadowSpot = Color(0x403D3426),
            leatherTop = Color(0xFF1E6643),
            leatherMid = Color(0xFF11472E),
            leatherBottom = Color(0xFF092B1C),
            leatherStitch = Color(0x9AEED080),
            brassTop = BrassHighlight,
            brassMid = BrassMid,
            brassBottom = BrassShadow,
            keycapTop = Color(0xFFFCFBF7),
            keycapBottom = Color(0xFFE5DFD3),
            keycapLip = Color(0xFFBFB7A7),
            sealTop = Color(0xFFBAE0CA),
            sealBottom = Color(0xFF9AD0B1),
            primaryBtnTop = PrimaryEmeraldLightTop,
            primaryBtnBottom = PrimaryEmeraldLightBottom,
            primaryBtnLip = Color(0xFF062516)
        )
    }

    val reducedMotion = rememberReducedMotion()

    CompositionLocalProvider(
        LocalSanchayColors provides extended,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SanchayTypography,
            content = content
        )
    }
}
