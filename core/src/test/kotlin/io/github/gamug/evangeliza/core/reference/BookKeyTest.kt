package io.github.gamug.evangeliza.core.reference

import org.junit.Assert.assertEquals
import org.junit.Test

class BookKeyTest {
    @Test
    fun everyOrdinalFormOfFirstJohnGivesTheSameKey() {
        val forms = listOf(
            "1 Juan",
            "1Juan",
            "I Juan",
            "i juan",
            "1º Juan",
            "1ª Juan",
            "1o Juan",
            "1a Juan",
            "1er Juan",
            "1ra Juan",
            "Primera Juan",
            "Primera de Juan",
            "Primer Juan",
            "Primero de Juan",
            "  PRIMERA   DE   JUAN  "
        )

        for (form in forms) assertEquals(form, "1juan", BookKey.of(form))
    }

    @Test
    fun secondAndThirdOrdinalsGiveTheirDigit() {
        assertEquals("2juan", BookKey.of("II Juan"))
        assertEquals("2juan", BookKey.of("Segunda de Juan"))
        assertEquals("2juan", BookKey.of("2º Juan"))
        assertEquals("3juan", BookKey.of("III Juan"))
        assertEquals("3juan", BookKey.of("Tercera de Juan"))
        assertEquals("3juan", BookKey.of("3ª Juan"))
    }

    @Test
    fun theAbbreviationsAreOneKeyWhateverTheSpacing() {
        assertEquals("1jn", BookKey.of("1 Jn"))
        assertEquals("1jn", BookKey.of("1Jn"))
        assertEquals("1jn", BookKey.of("1. Jn"))
        assertEquals("1corintios", BookKey.of("1 Corintios"))
    }

    @Test
    fun caseAccentsAndDotsDoNotMatterButTheEnyeStays() {
        assertEquals("gen", BookKey.of("Gén."))
        assertEquals("gen", BookKey.of("GEN"))
        assertEquals("smateo", BookKey.of("S. Mateo"))
        assertEquals("sanmateo", BookKey.of("San Mateo"))
        assertEquals("cantardeloscantares", BookKey.of("Cantar de los Cantares"))
        assertEquals("ña", BookKey.of("Ña"))
    }

    @Test
    fun theOfAfterAnOrdinalIsDroppedOnlyWhenAWordFollowsIt() {
        assertEquals("1", BookKey.of("Primera"))
        assertEquals("1de", BookKey.of("Primera de"))
    }

    @Test
    fun aWordThatIsNotAnOrdinalIsKept() {
        assertEquals("isaias", BookKey.of("Isaías"))
        assertEquals("1r", BookKey.of("1R"))
        assertEquals("", BookKey.of("  . "))
    }
}
