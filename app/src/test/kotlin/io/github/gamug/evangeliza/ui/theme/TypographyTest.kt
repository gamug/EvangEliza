package io.github.gamug.evangeliza.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class TypographyTest {
    private val styles = evangelizaTextStyles

    @Test
    fun uiStylesMatchTheDesign() {
        assertStyle(styles.titleLg, FontFamily.Default, 22.sp, 28.sp, FontWeight.SemiBold)
        assertStyle(styles.title, FontFamily.Default, 16.sp, 24.sp, FontWeight.SemiBold)
        assertStyle(styles.subtitle, FontFamily.Default, 15.sp, 20.sp, FontWeight.SemiBold)
        assertStyle(styles.body, FontFamily.Default, 14.sp, 20.sp, FontWeight.Normal)
        assertStyle(styles.bodySm, FontFamily.Default, 13.sp, 18.sp, FontWeight.Normal)
        assertStyle(styles.caption, FontFamily.Default, 12.sp, 16.sp, FontWeight.Normal)
        assertStyle(styles.label, FontFamily.Default, 11.sp, 16.sp, FontWeight.Normal)
        assertEquals(0.04.em, styles.label.letterSpacing)
        assertEquals(styles.label.copy(fontWeight = FontWeight.Bold), styles.labelActive)
    }

    @Test
    fun readingStylesUseTheReadingFont() {
        assertStyle(styles.readTitle, sourceSerif4, 26.sp, 32.sp, FontWeight.SemiBold)
        assertStyle(styles.readQuote, sourceSerif4, 17.sp, 1.5.em, FontWeight.Normal)
    }

    @Test
    fun materialRolesUseTheDesignStyles() {
        val material = styles.toMaterialTypography()
        assertEquals(styles.titleLg, material.titleLarge)
        assertEquals(styles.title, material.titleMedium)
        assertEquals(styles.subtitle, material.titleSmall)
        assertEquals(styles.body, material.bodyLarge)
        assertEquals(styles.body, material.bodyMedium)
        assertEquals(styles.bodySm, material.bodySmall)
        assertEquals(styles.body, material.labelLarge)
        assertEquals(styles.caption, material.labelMedium)
        assertEquals(styles.label, material.labelSmall)
    }

    private fun assertStyle(
        style: TextStyle,
        family: FontFamily,
        size: TextUnit,
        lineHeight: TextUnit,
        weight: FontWeight
    ) {
        assertEquals(family, style.fontFamily)
        assertEquals(size, style.fontSize)
        assertEquals(lineHeight, style.lineHeight)
        assertEquals(weight, style.fontWeight)
    }
}
