package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val NaserColorScheme = darkColorScheme(
    primary = SaffronAmber,
    onPrimary = ObsidianAsphalt,
    primaryContainer = CopperRust,
    onPrimaryContainer = WarmIvory,
    secondary = PersianTurquoise,
    onSecondary = ObsidianAsphalt,
    secondaryContainer = DeepLapis,
    onSecondaryContainer = TurquoiseGlow,
    tertiary = SaffronGold,
    onTertiary = ObsidianAsphalt,
    background = ObsidianAsphalt,
    onBackground = WarmIvory,
    surface = NightPlum,
    onSurface = WarmIvory,
    surfaceVariant = GarageCharcoal,
    onSurfaceVariant = SandMuted,
    outline = SurfaceBorderWarm,
    error = CrimsonWarn,
    onError = WarmIvory
)

val NaserShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NaserShooferTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = NaserColorScheme,
            typography = AppTypography,
            shapes = NaserShapes,
            content = content
        )
    }
}
