package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val OjDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBg,
    primaryContainer = Color(0xFF0A3D39),
    onPrimaryContainer = NeonCyan,
    secondary = ElectricViolet,
    onSecondary = TextPrimary,
    secondaryContainer = Color(0xFF2D1F52),
    onSecondaryContainer = Color(0xFFE9D5FF),
    tertiary = CyberGold,
    onTertiary = ObsidianBg,
    tertiaryContainer = Color(0xFF3F2C06),
    onTertiaryContainer = CyberGold,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CarbonSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCard,
    onSurfaceVariant = TextSecondary,
    outline = CardStroke,
    error = CrimsonAlert,
    onError = Color.White
)

private val OjShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OjRedeemTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OjDarkColorScheme,
        typography = AppTypography,
        shapes = OjShapes,
        content = content
    )
}
