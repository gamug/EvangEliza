package io.github.gamug.evangeliza.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.em
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderScaleTest {
    @Test
    fun fontSizeStepsAndDefault() {
        assertEquals(
            listOf(14, 16, 18, 19, 22, 26, 30),
            ReaderFontSize.entries.map { it.sizeSp }
        )
        assertEquals(ReaderFontSize.Size19, ReaderFontSize.Default)
        assertEquals(3, ReaderFontSize.Default.ordinal)
    }

    @Test
    fun lineHeightStepsAndDefault() {
        assertEquals(listOf(1.3f, 1.5f, 1.7f), ReaderLineHeight.entries.map { it.multiplier })
        assertEquals(ReaderLineHeight.Normal, ReaderLineHeight.Default)
    }

    @Test
    fun computedLineHeightsMatchTheDesignTable() {
        val table = DesignDoc.lineHeights()
        assertEquals(ReaderFontSize.entries.map { it.sizeSp }.toSet(), table.keys)
        ReaderFontSize.entries.forEach { size ->
            ReaderLineHeight.entries.forEachIndexed { index, step ->
                val expected = table.getValue(size.sizeSp)[index]
                val actual = (size.sizeSp * step.multiplier).toDouble()
                assertEquals("$size $step", expected, actual, TOLERANCE)
            }
        }
    }

    @Test
    fun bodyStyleUsesTheSelectedSteps() {
        ReaderFontSize.entries.forEach { size ->
            ReaderLineHeight.entries.forEach { step ->
                val style = readerBodyStyle(size, step)
                assertEquals(size.fontSize, style.fontSize)
                assertEquals(step.multiplier.em, style.lineHeight)
                assertEquals(sourceSerif4, style.fontFamily)
                assertEquals(FontWeight.Normal, style.fontWeight)
                assertEquals(Hyphens.Auto, style.hyphens)
            }
        }
    }

    @Test
    fun extremeSizesStayReadableInEveryTheme() {
        val expected = mapOf(
            ReaderFontSize.Size14 to listOf(18.2, 21.0, 23.8),
            ReaderFontSize.Size30 to listOf(39.0, 45.0, 51.0)
        )
        AppTheme.entries.forEach { theme ->
            val colors = colorsFor(theme)
            expected.forEach { (size, heights) ->
                ReaderLineHeight.entries.zip(heights).forEach { (step, height) ->
                    val case = "$theme $size $step"
                    val style = readerBodyStyle(size, step)
                    assertEquals(case, size.fontSize, style.fontSize)
                    assertEquals(case, step.multiplier.em, style.lineHeight)
                    val computed = (style.fontSize.value * style.lineHeight.value).toDouble()
                    assertEquals(case, height, computed, TOLERANCE)
                    assertTrue(case, contrastRatio(colors.ink, colors.bg) >= 7.0)
                }
            }
        }
    }

    @Test
    fun verseNumberHasAMinimumSize() {
        val expected = listOf(10f, 10f, 10f, 10.45f, 12.1f, 14.3f, 16.5f)
        ReaderFontSize.entries.zip(expected).forEach { (size, sp) ->
            val style = verseNumberStyle(size)
            assertEquals("$size", sp, verseNumberFontSize(size).value, TOLERANCE.toFloat())
            assertEquals(verseNumberFontSize(size), style.fontSize)
            assertEquals(FontFamily.Default, style.fontFamily)
            assertEquals(FontWeight.Bold, style.fontWeight)
            assertEquals(BaselineShift.Superscript, style.baselineShift)
        }
    }

    @Test
    fun initialScalesWithTheReadingSize() {
        val expected = listOf(57.4f, 65.6f, 73.8f, 77.9f, 90.2f, 106.6f, 123f)
        ReaderFontSize.entries.zip(expected).forEach { (size, sp) ->
            val style = initialStyle(size)
            assertEquals("$size", sp, style.fontSize.value, TOLERANCE.toFloat())
            assertEquals(0.78f.em, style.lineHeight)
            assertEquals(unifrakturCook, style.fontFamily)
            assertEquals(FontWeight.Bold, style.fontWeight)
        }
    }

    private companion object {
        const val TOLERANCE = 0.001
    }
}
