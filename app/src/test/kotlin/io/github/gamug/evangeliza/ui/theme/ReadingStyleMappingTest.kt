package io.github.gamug.evangeliza.ui.theme

import io.github.gamug.evangeliza.domain.settings.ReadingFontStep
import io.github.gamug.evangeliza.domain.settings.ReadingLineSpacing
import io.github.gamug.evangeliza.domain.settings.ReadingStyle
import io.github.gamug.evangeliza.domain.settings.ReadingTheme
import org.junit.Assert.assertEquals
import org.junit.Test

class ReadingStyleMappingTest {
    @Test
    fun everyThemeMapsToItsAppTheme() {
        assertEquals(AppTheme.Light, ReadingTheme.LIGHT.toAppTheme())
        assertEquals(AppTheme.Dark, ReadingTheme.DARK.toAppTheme())
        assertEquals(AppTheme.Sepia, ReadingTheme.SEPIA.toAppTheme())
    }

    @Test
    fun everyStepMapsToTheSameSize() {
        ReadingFontStep.entries.forEach {
            assertEquals(it.sp, it.toReaderFontSize().sizeSp)
        }
    }

    @Test
    fun everySpacingMapsToItsLineHeight() {
        assertEquals(ReaderLineHeight.Tight, ReadingLineSpacing.TIGHT.toReaderLineHeight())
        assertEquals(ReaderLineHeight.Normal, ReadingLineSpacing.NORMAL.toReaderLineHeight())
        assertEquals(ReaderLineHeight.Wide, ReadingLineSpacing.WIDE.toReaderLineHeight())
    }

    @Test
    fun theDefaultStyleIsTheDefaultReaderType() {
        assertEquals(ReaderType.Default, ReadingStyle.Default.toReaderType())
    }

    @Test
    fun aStyleMapsToItsReaderType() {
        val style = ReadingStyle(ReadingTheme.DARK, ReadingFontStep.SP26, ReadingLineSpacing.WIDE)

        assertEquals(ReaderType(ReaderFontSize.Size26, ReaderLineHeight.Wide), style.toReaderType())
    }
}
