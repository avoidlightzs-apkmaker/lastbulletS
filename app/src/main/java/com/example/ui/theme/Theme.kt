package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LastShellColorScheme = darkColorScheme(
    primary = AmberBrass,
    onPrimary = ObsidianBg,
    primaryContainer = RuinSurfaceElevated,
    onPrimaryContainer = AmberBrassBright,
    secondary = CrimsonRage,
    onSecondary = BoneWhite,
    secondaryContainer = RuinSurfaceElevated,
    onSecondaryContainer = BoneWhite,
    tertiary = CloakCyan,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = BoneWhite,
    surface = RuinSurface,
    onSurface = BoneWhite,
    surfaceVariant = RuinSurfaceElevated,
    onSurfaceVariant = AshGray,
    outline = RuinBorder,
    error = BloodRed,
    onError = BoneWhite
)

@Composable
fun LastShellTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LastShellColorScheme,
        typography = Typography,
        content = content
    )
}
