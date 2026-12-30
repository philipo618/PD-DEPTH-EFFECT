package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemePalette
import com.example.data.model.AppearanceMode

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PDDepthTheme(
    palette: AppThemePalette = AppThemePalette.BLUE,
    appearanceMode: AppearanceMode = AppearanceMode.DARK,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when {
        palette == AppThemePalette.LIGHT -> false
        appearanceMode == AppearanceMode.LIGHT -> false
        appearanceMode == AppearanceMode.DARK -> true
        else -> systemDark
    }

    val lightAccent = when (palette) {
        AppThemePalette.PURE_BLACK, AppThemePalette.BLACK -> Color(0xFF111827)
        AppThemePalette.LIGHT -> ElectricBlue
        AppThemePalette.DARK_BLUE -> Color(0xFF1D4ED8)
        else -> Color(palette.accentHex)
    }

    val darkAccent = when (palette) {
        AppThemePalette.BLACK -> Color(0xFF60A5FA)
        AppThemePalette.DARK_BLUE -> Color(0xFF3B82F6)
        AppThemePalette.LIGHT -> ElectricBlue
        else -> Color(palette.accentHex)
    }

    val colorScheme = if (!useDark) {
        lightColorScheme(
            primary = lightAccent,
            onPrimary = PureWhite,
            primaryContainer = lightAccent.copy(alpha = 0.13f),
            onPrimaryContainer = lightAccent,
            secondary = Color(0xFF0284C7),
            onSecondary = PureWhite,
            secondaryContainer = LightSurfaceAlt,
            onSecondaryContainer = LightTextPrimary,
            tertiary = PdCrimson,
            onTertiary = PureWhite,
            background = LightCanvas,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightSurfaceAlt,
            onSurfaceVariant = LightTextMuted,
            outline = LightOutline,
            outlineVariant = Color(0xFFE1E8F3),
            error = PdCrimson,
            onError = PureWhite,
        )
    } else {
        val (bg, surface, card, elevated, outline) = when (palette) {
            AppThemePalette.PURE_BLACK -> ThemeNeutrals(
                Color(0xFF000000), Color(0xFF08090C), Color(0xFF12141A), Color(0xFF1B1F28), Color(0xFF2D3342)
            )
            AppThemePalette.BLACK -> ThemeNeutrals(
                Color(0xFF090B0F), Color(0xFF11141B), Color(0xFF171B24), Color(0xFF202633), Color(0xFF323B4D)
            )
            AppThemePalette.PURPLE -> ThemeNeutrals(
                Color(0xFF0A0714), Color(0xFF110D21), Color(0xFF1A1332), Color(0xFF241B46), Color(0xFF3A2C6B)
            )
            AppThemePalette.TEAL -> ThemeNeutrals(
                Color(0xFF050F12), Color(0xFF0A191D), Color(0xFF10242A), Color(0xFF16323B), Color(0xFF214A57)
            )
            AppThemePalette.RED -> ThemeNeutrals(
                Color(0xFF11080B), Color(0xFF190C11), Color(0xFF241219), Color(0xFF321923), Color(0xFF4F2737)
            )
            AppThemePalette.GREEN -> ThemeNeutrals(
                Color(0xFF05100B), Color(0xFF0A1B12), Color(0xFF10261B), Color(0xFF163525), Color(0xFF23523A)
            )
            else -> ThemeNeutrals(
                NavyVoid, NavyDeep, NavySurface, NavySurfaceElevated, NavyOutline
            )
        }
        val onAccent = if (palette == AppThemePalette.PURE_BLACK) Color.Black else PureWhite
        darkColorScheme(
            primary = darkAccent,
            onPrimary = onAccent,
            primaryContainer = elevated,
            onPrimaryContainer = SoftWhite,
            secondary = SkyCyan,
            onSecondary = bg,
            secondaryContainer = card,
            onSecondaryContainer = SoftWhite,
            tertiary = PdCrimson,
            onTertiary = PureWhite,
            background = bg,
            onBackground = SoftWhite,
            surface = surface,
            onSurface = SoftWhite,
            surfaceVariant = card,
            onSurfaceVariant = SlateTextMuted,
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.55f),
            error = PdCrimson,
            onError = PureWhite,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

private data class ThemeNeutrals(
    val bg: Color,
    val surface: Color,
    val card: Color,
    val elevated: Color,
    val outline: Color,
)
