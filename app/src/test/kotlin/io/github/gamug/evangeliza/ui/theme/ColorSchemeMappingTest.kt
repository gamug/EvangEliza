package io.github.gamug.evangeliza.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class ColorSchemeMappingTest {
    @Test
    fun rolesMappedByTheDesign() = forEachTheme { c, s ->
        assertEquals(c.accent, s.primary)
        assertEquals(c.onAccent, s.onPrimary)
        assertEquals(c.bg, s.background)
        assertEquals(c.ink, s.onBackground)
        assertEquals(c.surface, s.surface)
        assertEquals(c.ink, s.onSurface)
        assertEquals(c.muted, s.onSurfaceVariant)
        assertEquals(c.muted, s.outline)
        assertEquals(c.line, s.outlineVariant)
        assertEquals(c.error, s.error)
        assertEquals(c.onError, s.onError)
        assertEquals(c.inverseSurface, s.inverseSurface)
        assertEquals(c.onInverse, s.inverseOnSurface)
        assertEquals(c.scrim, s.scrim)
    }

    @Test
    fun accentAndContainerRoles() = forEachTheme { c, s ->
        assertEquals(c.accent, s.secondary)
        assertEquals(c.accent, s.tertiary)
        assertEquals(c.onAccent, s.onSecondary)
        assertEquals(c.onAccent, s.onTertiary)
        assertEquals(c.selection, s.primaryContainer)
        assertEquals(c.selection, s.secondaryContainer)
        assertEquals(c.selection, s.tertiaryContainer)
        assertEquals(c.ink, s.onPrimaryContainer)
        assertEquals(c.ink, s.onSecondaryContainer)
        assertEquals(c.ink, s.onTertiaryContainer)
        assertEquals(c.onInverse, s.inversePrimary)
        assertEquals(c.surface, s.errorContainer)
        assertEquals(c.error, s.onErrorContainer)
    }

    @Test
    fun surfaceRoles() = forEachTheme { c, s ->
        listOf(
            s.surfaceVariant,
            s.surfaceTint,
            s.surfaceBright,
            s.surfaceDim,
            s.surfaceContainerLowest,
            s.surfaceContainerLow,
            s.surfaceContainer,
            s.surfaceContainerHigh,
            s.surfaceContainerHighest
        ).forEach { assertEquals(c.surface, it) }
    }

    @Test
    fun fixedRoles() = forEachTheme { c, s ->
        listOf(
            s.primaryFixed,
            s.primaryFixedDim,
            s.secondaryFixed,
            s.secondaryFixedDim,
            s.tertiaryFixed,
            s.tertiaryFixedDim
        ).forEach { assertEquals(c.selection, it) }
        listOf(
            s.onPrimaryFixed,
            s.onPrimaryFixedVariant,
            s.onSecondaryFixed,
            s.onSecondaryFixedVariant,
            s.onTertiaryFixed,
            s.onTertiaryFixedVariant
        ).forEach { assertEquals(c.ink, it) }
    }

    private fun forEachTheme(
        check: (EvangelizaColors, androidx.compose.material3.ColorScheme) -> Unit
    ) {
        AppTheme.entries.forEach { theme ->
            val colors = colorsFor(theme)
            check(colors, colors.toColorScheme(theme.isDark))
        }
    }
}
