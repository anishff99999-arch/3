package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VavasiyaDarkScheme = darkColorScheme(
    primary = NeonViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF281F5C),
    onPrimaryContainer = NeonVioletSoft,
    secondary = ElectricCyan,
    onSecondary = Color(0xFF031B24),
    secondaryContainer = Color(0xFF0B3545),
    onSecondaryContainer = Color(0xFFA5F3FC),
    tertiary = NovaRose,
    onTertiary = Color(0xFF2A082E),
    tertiaryContainer = Color(0xFF42194B),
    onTertiaryContainer = Color(0xFFF5D0FE),
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = MidnightSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = GlassCardDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = GlassCardDark,
    surfaceContainerHigh = GlassCardElevatedDark,
    outline = GlassBorderDark,
    outlineVariant = Color(0xFF1F264A),
    error = CoralAlert,
    onError = Color(0xFF2E0410)
)

private val VavasiyaLightScheme = lightColorScheme(
    primary = RoyalViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = DeepCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = DeepRose,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFAE8FF),
    onTertiaryContainer = Color(0xFF701A75),
    background = PorcelainBg,
    onBackground = TextPrimaryLight,
    surface = PorcelainSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = GlassCardLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLow = PorcelainSurface,
    surfaceContainer = GlassCardLight,
    surfaceContainerHigh = Color(0xFFE3E8FA),
    outline = GlassBorderLight,
    outlineVariant = Color(0xFFE4E9FA),
    error = Color(0xFFE11D48),
    onError = Color.White
)

private val VavasiyaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) VavasiyaDarkScheme else VavasiyaLightScheme,
        typography = AppTypography,
        shapes = VavasiyaShapes,
        content = content
    )
}
