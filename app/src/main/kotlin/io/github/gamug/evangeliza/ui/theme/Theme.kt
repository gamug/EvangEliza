package io.github.gamug.evangeliza.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

internal val LocalEvangelizaColors = staticCompositionLocalOf { lightColors }

internal val LocalEvangelizaTextStyles = staticCompositionLocalOf { evangelizaTextStyles }

internal val LocalReaderType = staticCompositionLocalOf { ReaderType.Default }

/** Applies the design tokens. Dynamic color is never used. */
@Composable
fun EvangelizaTheme(
    theme: AppTheme = AppTheme.Default,
    reader: ReaderType = ReaderType.Default,
    content: @Composable () -> Unit
) {
    val colors = colorsFor(theme)
    CompositionLocalProvider(
        LocalEvangelizaColors provides colors,
        LocalEvangelizaTextStyles provides evangelizaTextStyles,
        LocalReaderType provides reader
    ) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(theme.isDark),
            typography = evangelizaTextStyles.toMaterialTypography(),
            content = content
        )
    }
}

object EvangelizaTheme {
    val colors: EvangelizaColors
        @Composable
        @ReadOnlyComposable
        get() = LocalEvangelizaColors.current

    val textStyles: EvangelizaTextStyles
        @Composable
        @ReadOnlyComposable
        get() = LocalEvangelizaTextStyles.current

    val reader: ReaderType
        @Composable
        @ReadOnlyComposable
        get() = LocalReaderType.current
}
