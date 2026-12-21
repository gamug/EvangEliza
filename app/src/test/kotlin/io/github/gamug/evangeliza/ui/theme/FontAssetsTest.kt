package io.github.gamug.evangeliza.ui.theme

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** The bundled fonts and their OFL license texts ship together. Paths are relative to app/. */
class FontAssetsTest {
    @Test
    fun fontFilesExist() {
        listOf("source_serif_4.ttf", "unifraktur_cook_bold.ttf").forEach { name ->
            val font = File("src/main/res/font/$name")
            assertTrue(font.absolutePath, font.isFile && font.length() > 0)
        }
    }

    @Test
    fun licensesShipWithTheirCopyright() {
        assertLicense(
            "ofl_source_serif_4.txt",
            "Copyright 2014 The Source Serif 4 Project Authors"
        )
        assertLicense(
            "ofl_unifraktur_cook.txt",
            "Copyright (c) 2010, j. 'mach' wust, with Reserved Font Name UnifrakturCook"
        )
    }

    private fun assertLicense(name: String, copyright: String) {
        val license = File("src/main/assets/licenses/$name")
        assertTrue(license.absolutePath, license.isFile)
        val text = license.readText()
        assertTrue(name, text.contains("SIL OPEN FONT LICENSE Version 1.1"))
        assertTrue(name, text.contains(copyright))
    }
}
