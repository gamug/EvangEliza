package io.github.gamug.evangeliza.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme

/** Every Material 3 role comes from a token, so no default Material color can appear. */
fun EvangelizaColors.toColorScheme(isDark: Boolean): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = selection,
        onPrimaryContainer = ink,
        inversePrimary = onInverse,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = selection,
        onSecondaryContainer = ink,
        tertiary = accent,
        onTertiary = onAccent,
        tertiaryContainer = selection,
        onTertiaryContainer = ink,
        background = bg,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = surface,
        onSurfaceVariant = muted,
        surfaceTint = surface,
        inverseSurface = inverseSurface,
        inverseOnSurface = onInverse,
        error = error,
        onError = onError,
        errorContainer = surface,
        onErrorContainer = error,
        outline = muted,
        outlineVariant = line,
        scrim = scrim,
        surfaceBright = surface,
        surfaceDim = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceContainerHighest = surface,
        surfaceContainerLow = surface,
        surfaceContainerLowest = surface,
        primaryFixed = selection,
        primaryFixedDim = selection,
        onPrimaryFixed = ink,
        onPrimaryFixedVariant = ink,
        secondaryFixed = selection,
        secondaryFixedDim = selection,
        onSecondaryFixed = ink,
        onSecondaryFixedVariant = ink,
        tertiaryFixed = selection,
        tertiaryFixedDim = selection,
        onTertiaryFixed = ink,
        onTertiaryFixedVariant = ink
    )
}
