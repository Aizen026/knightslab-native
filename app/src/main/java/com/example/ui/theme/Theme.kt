package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ColorErrorText = androidx.compose.ui.graphics.Color(0xFFFECACA)

private val KnightLabColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = SkySecondary,
    onSecondary = ObsidianBackground,
    tertiary = AmberWarning,
    onTertiary = ObsidianBackground,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = SlateSurfaceDeep,
    surfaceContainer = SlateSurface,
    surfaceContainerHigh = SlateSurfaceHigh,
    surfaceContainerHighest = SlateSurfaceHigher,
    outline = SlateBorderStrong,
    outlineVariant = SlateBorder,
    error = CrimsonError,
    onError = TextPrimary,
    errorContainer = CrimsonErrorBg,
    onErrorContainer = ColorErrorText
)

@Composable
fun KnightLabTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KnightLabColorScheme,
        typography = Typography,
        content = content
    )
}
