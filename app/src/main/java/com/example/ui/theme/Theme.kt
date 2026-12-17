package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val VentaDarkColorScheme = darkColorScheme(
    primary = VentaOrange,
    onPrimary = ObsidianBg,
    primaryContainer = VentaOrangeDim,
    onPrimaryContainer = TextPrimary,
    secondary = VentaGold,
    onSecondary = ObsidianBg,
    secondaryContainer = ElevatedSurface,
    onSecondaryContainer = VentaGold,
    tertiary = LiveCyan,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = TextSecondary,
    outline = CardBorder,
    outlineVariant = CardBorder,
    error = DangerRed,
    onError = TextPrimary
)

val VentaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun VentaEsportsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VentaDarkColorScheme,
        typography = VentaTypography,
        shapes = VentaShapes,
        content = content
    )
}
