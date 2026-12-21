package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.domain.bible.Coverage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class PassageCopyTest {
    @Test
    fun oneVerseShowsTheVerseAlone() {
        assertEquals("Libro Inventado 4:7", passageReference("Libro Inventado", 4, listOf(7..7)))
    }

    @Test
    fun aRangeUsesAHyphen() {
        assertEquals("Libro Inventado 4:1-3", passageReference("Libro Inventado", 4, listOf(1..3)))
    }

    @Test
    fun severalRunsAreSeparatedByCommas() {
        assertEquals(
            "Libro Inventado 4:1-3, 5, 8-9",
            passageReference("Libro Inventado", 4, listOf(1..3, 5..5, 8..9))
        )
    }

    @Test
    fun aPassageWithoutVersesIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            passageReference("Libro Inventado", 4, emptyList())
        }
    }

    @Test
    fun runsComeOutInVerseOrder() {
        assertEquals(
            "Libro Inventado 4:1-3, 5",
            passageReference("Libro Inventado", 4, listOf(5..5, 1..3))
        )
    }

    @Test
    fun bundledVersionsHaveTheirShortNames() {
        assertEquals("RV 1909", shortVersionName(version("rv_1909", "Reina Valera 1909")))
        assertEquals("RV 1858", shortVersionName(version("rv_1858", "Reina Valera 1858")))
        assertEquals("RVG 2004", shortVersionName(version("rvg_2004", "Reina Valera Gómez 2004")))
    }

    @Test
    fun anUnknownCodeFallsBackToTheFullName() {
        assertEquals("Versión de prueba", shortVersionName(version("x", "Versión de prueba")))
    }

    @Test
    fun theCopyHasTwoLinesAndNoTrailingLineFeed() {
        val copy = formatPassageCopy("Palabra inventada uno.", "Libro Inventado 4:1", "RV 1909")

        assertEquals("Palabra inventada uno.\nLibro Inventado 4:1 (RV 1909)", copy)
        assertFalse(copy.endsWith("\n"))
    }

    private fun version(code: String, name: String) = VersionInfo(code, name, Coverage.FULL)
}
