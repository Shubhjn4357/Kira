package com.emptysol.kira.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KiraDarkColorScheme = darkColorScheme(
    primary = KiraCyan,
    onPrimary = ObsidianBg,
    primaryContainer = KiraCyanContainer,
    onPrimaryContainer = KiraCyanSoft,
    secondary = KiraIndigo,
    onSecondary = ObsidianBg,
    secondaryContainer = KiraIndigoContainer,
    onSecondaryContainer = KiraTextPrimary,
    tertiary = KiraEmerald,
    onTertiary = ObsidianBg,
    tertiaryContainer = KiraEmeraldContainer,
    onTertiaryContainer = KiraEmerald,
    error = KiraRose,
    onError = ObsidianBg,
    errorContainer = KiraRoseContainer,
    onErrorContainer = KiraRose,
    background = ObsidianBg,
    onBackground = KiraTextPrimary,
    surface = ObsidianSurface,
    onSurface = KiraTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = KiraTextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF233354),
    outline = ObsidianOutline,
    outlineVariant = ObsidianSurfaceHighest,
)

private val KiraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun KiraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KiraDarkColorScheme,
        typography = KiraTypography,
        shapes = KiraShapes,
        content = content
    )
}
