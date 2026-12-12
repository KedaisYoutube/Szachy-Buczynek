package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ClubDarkColorScheme = darkColorScheme(
    primary = BrassGold,
    onPrimary = ObsidianBg,
    primaryContainer = BrassGoldDim,
    onPrimaryContainer = WarmIvory,
    secondary = EmeraldAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = WarmIvory,
    tertiary = AmberInfo,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = WarmIvory,
    surface = ObsidianSurface,
    onSurface = WarmIvory,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = MutedStone,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutline,
    error = CrimsonAlert,
    onError = WarmIvory,
    errorContainer = CrimsonContainer,
    onErrorContainer = WarmIvory
)

val ClubShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SzachyKlubTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ClubDarkColorScheme,
        typography = Typography,
        shapes = ClubShapes,
        content = content
    )
}
