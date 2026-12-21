package io.github.gamug.evangeliza.core.text

import io.github.gamug.evangeliza.core.text.TextNormalizer.normalize
import io.github.gamug.evangeliza.core.text.spelling.OldSpellingMap
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextNormalizerTest {
    @Test
    fun accentsFoldToThePlainVowel() {
        assertEquals("a e i o u u a e i o u", normalize("á é í ó ú ü â ê î ô ù"))
        assertEquals("a e i o u u a e i o u", normalize("Á É Í Ó Ú Ü Â Ê Î Ô Ù"))
    }

    @Test
    fun enyeStaysDistinctFromN() {
        assertEquals("ñ ñ", normalize("ñ Ñ"))
        assertNotEquals(normalize("año"), normalize("ano"))
    }

    @Test
    fun decomposedInputGivesTheSameResultAsComposedInput() {
        assertEquals("año", normalize("an\u0303o"))
        assertEquals("año", normalize("AN\u0303O"))
        assertEquals("cancion", normalize("cancio\u0301n"))
    }

    @Test
    fun droppedCharactersDoNotSeparateTheTildeFromItsN() {
        assertEquals("año", normalize("an\u00AD\u0303o"))
        assertEquals("año", normalize("an\u0323\u0303o"))
        assertEquals("año", normalize("an\u0303\u0303o"))
        assertEquals("n a", normalize("n \u0303a"))
    }

    @Test
    fun tildeOnAnotherLetterIsDropped() {
        assertEquals("a o", normalize("ã õ"))
        assertEquals("a", normalize("\u0303a"))
    }

    @Test
    fun accentedAndPlainWordsMatch() {
        assertEquals(normalize("fue"), normalize("fué"))
        assertEquals(normalize("a"), normalize("á"))
    }

    @Test
    fun punctuationBecomesASpace() {
        assertEquals("quien va", normalize("¿Quién va?"))
        assertEquals("oh si", normalize("¡Oh, [sí]!"))
        assertEquals("uno dos tres", normalize("uno;dos—tres."))
    }

    @Test
    fun lettersAndDigitsAreKept() {
        assertEquals("salmo 23 4", normalize("Salmo 23:4"))
    }

    @Test
    fun formatCharactersJoinTheWord() {
        assertEquals("palabra", normalize("pala\u00ADbra"))
        assertEquals("palabra", normalize("pa\u200Bla\u200Dbra\uFEFF"))
    }

    @Test
    fun runsOfWhitespaceCollapseAndTheResultIsTrimmed() {
        assertEquals("uno dos tres", normalize(" \t uno\u00A0\u00A0dos\t\n tres  \n"))
        assertEquals("uno", normalize("...uno..."))
    }

    @Test
    fun lowercasingIgnoresTheDefaultLocale() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"))
            assertEquals("isaias", normalize("ISAÍAS"))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun emptyOrSeparatorOnlyInputGivesEmptyOutput() {
        assertEquals("", normalize(""))
        assertEquals("", normalize(" ¿¡[]!? \u00AD"))
    }

    @Test
    fun normalizingTwiceChangesNothing() {
        val sample = " ¿AÑO, Pingüino?\u00A0[Pala\u00ADbra] 12 "
        assertEquals(normalize(sample), normalize(normalize(sample)))

        for (codePoint in 0..Character.MAX_CODE_POINT) {
            val once = normalize("n" + String(Character.toChars(codePoint)) + "a")
            assertEquals("code point $codePoint", once, normalize(once))
        }
    }

    @Test
    fun versionIsTwo() {
        assertEquals(2, TextNormalizer.NORMALIZATION_VERSION)
    }

    @Test
    fun reviewedOldSpellingsNormalizeToTheModernForm() {
        assertEquals(normalize("Celo"), normalize("ZELÓ"))
        assertEquals("celo", normalize("Zelo"))
        assertEquals(normalize("Zacarías"), normalize("ZACHARÍAS"))
        assertEquals("zacarias", normalize("Zacharias"))
    }

    @Test
    fun anOldSpellingInsideASentenceIsReplacedAndTheRestStays() {
        assertEquals(
            "el zafnat de la frase inventada",
            normalize("El Zaphnath, de la FRASE inventada.")
        )
        assertEquals("frase 12 celo ñandu", normalize("Frase 12: zelo ñandú"))
    }

    @Test
    fun aWordThatIsNotInTheMapIsUnchanged() {
        assertEquals("palabra inventada", normalize("Palabra inventada"))
        assertEquals("celo", normalize("celo"))
    }

    @Test
    fun everyMapEntryNormalizesToItsModernForm() {
        assertTrue(OldSpellingMap.entries.isNotEmpty())
        OldSpellingMap.entries.forEach { (variant, modern) ->
            assertEquals(variant, modern, normalize(variant))
            assertEquals(variant, modern, normalize(modern))
        }
    }
}
