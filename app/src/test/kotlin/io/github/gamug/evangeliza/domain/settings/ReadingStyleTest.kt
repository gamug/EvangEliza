package io.github.gamug.evangeliza.domain.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadingStyleTest {
    @Test
    fun theDefaultStyleIsLightNineteenNormal() {
        val style = ReadingStyle.Default

        assertEquals(ReadingTheme.LIGHT, style.theme)
        assertEquals(ReadingFontStep.SP19, style.fontStep)
        assertEquals(ReadingLineSpacing.NORMAL, style.lineSpacing)
    }

    @Test
    fun fontStepsAreTheSevenOfTheDesign() {
        assertEquals(listOf(14, 16, 18, 19, 22, 26, 30), ReadingFontStep.entries.map { it.sp })
        assertEquals(7, ReadingFontStep.COUNT)
        assertEquals(4, ReadingFontStep.Default.position)
    }

    @Test
    fun smallerAndLargerWalkTheSteps() {
        assertEquals(ReadingFontStep.SP18, ReadingFontStep.SP19.smaller())
        assertEquals(ReadingFontStep.SP22, ReadingFontStep.SP19.larger())
    }

    @Test
    fun theEndsHaveNoFurtherStep() {
        assertNull(ReadingFontStep.SP14.smaller())
        assertNull(ReadingFontStep.SP30.larger())
        assertEquals(1, ReadingFontStep.SP14.position)
        assertEquals(7, ReadingFontStep.SP30.position)
    }

    private fun <T> roundTrip(key: SettingKey<T>, values: List<T>) {
        values.forEach { assertEquals(it, key.decode(key.encode(it))) }
    }

    @Test
    fun keysEncodeAndDecodeEveryValue() {
        roundTrip(SettingKeys.ReadingThemeKey, ReadingTheme.entries)
        roundTrip(SettingKeys.ReadingFontSizeKey, ReadingFontStep.entries)
        roundTrip(SettingKeys.ReadingLineSpacingKey, ReadingLineSpacing.entries)
    }

    @Test
    fun keysUseTheStoredNamesAndFontSizeIsInSp() {
        assertEquals("reading.theme", SettingKeys.ReadingThemeKey.name)
        assertEquals("reading.font_size", SettingKeys.ReadingFontSizeKey.name)
        assertEquals("reading.line_spacing", SettingKeys.ReadingLineSpacingKey.name)
        assertEquals("22", SettingKeys.ReadingFontSizeKey.encode(ReadingFontStep.SP22))
    }

    @Test
    fun unknownStoredValuesDecodeToNull() {
        assertNull(SettingKeys.ReadingThemeKey.decode("neon"))
        assertNull(SettingKeys.ReadingFontSizeKey.decode("20"))
        assertNull(SettingKeys.ReadingFontSizeKey.decode("big"))
        assertNull(SettingKeys.ReadingLineSpacingKey.decode("huge"))
    }
}
