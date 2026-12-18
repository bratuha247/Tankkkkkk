package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val TacticalColorScheme = darkColorScheme(
    primary = TacticalAmber,
    onPrimary = SteelDarkest,
    primaryContainer = TacticalAmberDark,
    onPrimaryContainer = TextPrimary,
    secondary = OliveArmor,
    onSecondary = TextPrimary,
    secondaryContainer = SteelSurfaceElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = DiamondCyan,
    onTertiary = SteelDarkest,
    background = SteelBackground,
    onBackground = TextPrimary,
    surface = SteelSurface,
    onSurface = TextPrimary,
    surfaceVariant = SteelSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SteelBorder,
    error = CrimsonAlert,
    onError = TextPrimary
)

val TacticalShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp)
)

@Composable
fun TankBattleTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TacticalColorScheme,
        typography = Typography,
        shapes = TacticalShapes,
        content = content
    )
}
