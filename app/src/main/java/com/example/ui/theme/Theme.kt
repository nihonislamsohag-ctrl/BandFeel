package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BandFeelDarkColorScheme = darkColorScheme(
    primary = LedOrangeStart,
    onPrimary = ChassisBlack,
    primaryContainer = ChassisElevated,
    onPrimaryContainer = TextPrimary,
    secondary = LedCyan,
    onSecondary = ChassisBlack,
    tertiary = LedAmber,
    onTertiary = ChassisBlack,
    background = ChassisBlack,
    onBackground = TextPrimary,
    surface = ChassisDark,
    onSurface = TextPrimary,
    surfaceVariant = ChassisPanel,
    onSurfaceVariant = TextSecondary,
    outline = ChassisBorder,
    error = LedRedStart,
    onError = TextPrimary,
)

@Composable
fun BandFeelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BandFeelDarkColorScheme,
        typography = BandFeelTypography,
        content = content,
    )
}
