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

private val TwinDeckDarkScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = Color(0xFF00201A),
    primaryContainer = CyberCyanContainer,
    onPrimaryContainer = CyberCyanOnContainer,
    secondary = PulseViolet,
    onSecondary = Color(0xFF1A0947),
    secondaryContainer = PulseVioletContainer,
    onSecondaryContainer = PulseVioletOnContainer,
    tertiary = SignalAmber,
    onTertiary = Color(0xFF2B1800),
    tertiaryContainer = SignalAmberContainer,
    onTertiaryContainer = SignalAmberOnContainer,
    error = AlertCoral,
    onError = Color(0xFF3E0009),
    errorContainer = AlertCoralContainer,
    onErrorContainer = Color(0xFFFFD8DC),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
)

private val TwinDeckLightScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = TealOnContainerLight,
    secondary = VioletSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = VioletContainerLight,
    onSecondaryContainer = VioletOnContainerLight,
    tertiary = AmberTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = AmberOnContainerLight,
    error = ErrorLight,
    onError = Color.White,
    background = SlateBgLight,
    onBackground = TextPrimaryLight,
    surface = SlateSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SlateSurfaceHighLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = SlateSurfaceLight,
    surfaceContainerLow = SlateBgLight,
    surfaceContainer = SlateSurfaceLight,
    surfaceContainerHigh = SlateSurfaceHighLight,
    surfaceContainerHighest = SlateSurfaceHighestLight,
    outline = SlateOutlineLight,
    outlineVariant = SlateOutlineVariantLight,
)

val TwinDeckShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM,
}

@Composable
fun TwinDeckTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) TwinDeckDarkScheme else TwinDeckLightScheme,
        typography = TwinDeckTypography,
        shapes = TwinDeckShapes,
        content = content,
    )
}
