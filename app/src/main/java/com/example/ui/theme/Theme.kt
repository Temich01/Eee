package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NeonApexColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DeepCarbon,
    primaryContainer = ElevatedCarbon,
    onPrimaryContainer = ElectricCyan,
    secondary = NeonMagenta,
    onSecondary = TextPrimary,
    secondaryContainer = ElevatedCarbon,
    onSecondaryContainer = NeonMagenta,
    tertiary = TurboGold,
    onTertiary = DeepCarbon,
    background = DeepCarbon,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCarbon,
    onSurfaceVariant = TextSecondary,
    outline = OutlineNeon,
    error = CrimsonAlert,
    onError = TextPrimary
)

private val NeonApexShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NeonApexTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NeonApexColorScheme,
        typography = NeonApexTypography,
        shapes = NeonApexShapes,
        content = content
    )
}
