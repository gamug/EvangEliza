package io.github.gamug.evangeliza.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

internal val tokenByCssName: Map<String, (EvangelizaColors) -> Color> = mapOf(
    "--bg" to { it.bg },
    "--surface" to { it.surface },
    "--ink" to { it.ink },
    "--muted" to { it.muted },
    "--accent" to { it.accent },
    "--on-accent" to { it.onAccent },
    "--line" to { it.line },
    "--error" to { it.error },
    "--on-error" to { it.onError },
    "--success" to { it.success },
    "--warning" to { it.warning },
    "--hl-y" to { it.hlY },
    "--hl-g" to { it.hlG },
    "--hl-b" to { it.hlB },
    "--hl-p" to { it.hlP },
    "--selection" to { it.selection },
    "--inverse-surface" to { it.inverseSurface },
    "--on-inverse" to { it.onInverse },
    "--scrim" to { it.scrim }
)

internal val paletteByDocName = mapOf(
    "light" to lightColors,
    "dark" to darkColors,
    "sepia" to sepiaColors
)

class ColorTokensTest {
    private val doc = DesignDoc.colorTokens()

    @Test
    fun documentHasTheExpectedTokens() {
        doc.values.forEach { tokens ->
            assertEquals(20, tokens.size)
            assertEquals(tokenByCssName.keys, tokens.keys - "--page")
        }
    }

    @Test
    fun palettesMatchTheDocument() {
        paletteByDocName.forEach { (theme, palette) ->
            tokenByCssName.forEach { (name, token) ->
                val expected = DesignDoc.cssHexToColor(doc.getValue(theme).getValue(name))
                assertEquals("$theme $name", expected, token(palette))
            }
        }
    }

    @Test
    fun scrimKeepsItsAlpha() {
        assertEquals(Color(color = 0x59140A05), lightColors.scrim)
        assertEquals(Color(color = 0x99000000), darkColors.scrim)
    }

    @Test
    fun colorsForReturnsThePaletteOfEachTheme() {
        assertEquals(lightColors, colorsFor(AppTheme.Light))
        assertEquals(darkColors, colorsFor(AppTheme.Dark))
        assertEquals(sepiaColors, colorsFor(AppTheme.Sepia))
    }

    @Test
    fun onlyDarkIsDarkAndLightIsTheDefault() {
        assertEquals(listOf(false, true, false), AppTheme.entries.map { it.isDark })
        assertEquals(AppTheme.Light, AppTheme.Default)
    }
}
