package io.github.gamug.evangeliza.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastTest {
    private val rows = DesignDoc.contrastRows()

    @Test
    fun contrastFunctionMatchesKnownValues() {
        assertEquals(21.0, contrastRatio(Color.Black, Color.White), 0.001)
        assertEquals(1.0, contrastRatio(Color.White, Color.White), 0.001)
    }

    @Test
    fun documentHasAllContrastRows() {
        assertEquals(75, rows.size)
    }

    @Test
    fun everyRowPassesWithThePaletteColors() {
        rows.forEach { row ->
            val palette = paletteByDocName.getValue(row.theme)
            val foreground = tokenByCssName.getValue(row.foreground)(palette)
            val background = tokenByCssName.getValue(row.background)(palette)
            val name = "${row.theme} ${row.foreground} on ${row.background}"
            assertEquals(name, DesignDoc.cssHexToColor(row.foregroundHex), foreground)
            assertEquals(name, DesignDoc.cssHexToColor(row.backgroundHex), background)
            val ratio = contrastRatio(foreground, background)
            assertTrue("$name is $ratio", ratio >= row.target)
            assertTrue("$name is $ratio", abs(ratio - row.ratio) <= 0.0051)
            assertTrue("$name is below AA", ratio >= 4.5)
        }
    }

    @Test
    fun readingInkRowsTargetAaa() {
        val readingBackgrounds = setOf("--bg", "--surface", "--selection")
        val reading = rows.filter {
            it.foreground == "--ink" &&
                (it.background in readingBackgrounds || it.background.startsWith("--hl-"))
        }
        assertEquals(21, reading.size)
        reading.forEach { assertEquals("${it.theme} ${it.background}", 7.0, it.target, 0.0) }
    }
}
