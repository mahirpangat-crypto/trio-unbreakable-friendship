package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TrioDarkColorScheme = darkColorScheme(
    primary = NeonOrchid,
    onPrimary = VoidPlum,
    primaryContainer = DeepAmethyst,
    onPrimaryContainer = RoseQuartzGlow,
    secondary = ElectricViolet,
    onSecondary = InkPure,
    secondaryContainer = VelvetSurface,
    onSecondaryContainer = SoftLavender,
    tertiary = IridescentCyan,
    onTertiary = VoidPlum,
    background = VoidPlum,
    onBackground = InkPure,
    surface = MidnightViolet,
    onSurface = InkPure,
    surfaceVariant = VelvetSurface,
    onSurfaceVariant = InkMuted,
    outline = GlassBorderLight,
    outlineVariant = GlassBorderDim,
    error = StatusDanger,
    onError = VoidPlum,
)

private val TrioShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun TrioSecretsTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = TrioDarkColorScheme,
        typography = TrioTypography,
        shapes = TrioShapes,
        content = content,
    )
}
