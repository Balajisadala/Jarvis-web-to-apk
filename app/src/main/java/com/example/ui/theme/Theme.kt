package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val JarvisColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = VoidNavy,
    primaryContainer = DeepCyanDim,
    onPrimaryContainer = TextPrimary,
    secondary = ArcGlowBlue,
    onSecondary = VoidNavy,
    secondaryContainer = SurfaceHudElevated,
    onSecondaryContainer = TextSecondary,
    tertiary = HologramTeal,
    onTertiary = VoidNavy,
    tertiaryContainer = Color(0xFF0E3A4D),
    onTertiaryContainer = TextPrimary,
    background = VoidNavy,
    onBackground = TextPrimary,
    surface = DeepHudNavy,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceHud,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidNavy,
    surfaceContainerLow = DeepHudNavy,
    surfaceContainer = SurfaceHud,
    surfaceContainerHigh = SurfaceHudCard,
    surfaceContainerHighest = SurfaceHudElevated,
    outline = BorderGlow,
    outlineVariant = Color(0xFF173152),
    error = CrimsonAlert,
    onError = Color.White,
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFCA5A5)
)

val JarvisShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = JarvisColorScheme,
        typography = Typography,
        shapes = JarvisShapes,
        content = content
    )
}
