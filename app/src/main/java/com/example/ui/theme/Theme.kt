package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DojoColorScheme = darkColorScheme(
    primary = DojoGold,
    onPrimary = DojoWalnutDeep,
    primaryContainer = DojoAmberDeep,
    onPrimaryContainer = DojoCream,
    secondary = DojoEmerald,
    onSecondary = DojoWalnutDeep,
    secondaryContainer = DojoWalnutElevated,
    onSecondaryContainer = DojoCream,
    tertiary = DojoTangerine,
    onTertiary = DojoWalnutDeep,
    error = DojoCrimson,
    onError = DojoCream,
    errorContainer = DojoCrimsonDark,
    onErrorContainer = DojoCream,
    background = DojoWalnutDeep,
    onBackground = DojoCream,
    surface = DojoWalnutSurface,
    onSurface = DojoCream,
    surfaceVariant = DojoWalnutElevated,
    onSurfaceVariant = DojoSandMuted,
    outline = DojoOutlineWarm,
    outlineVariant = DojoOutlineWarm,
)

private val DojoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun FruitSlashTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DojoColorScheme,
        typography = DojoTypography,
        shapes = DojoShapes,
        content = content,
    )
}
