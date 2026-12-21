package io.github.gamug.evangeliza.core.text.spelling

import io.github.gamug.evangeliza.core.text.TextNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class VocabularyBuilderTest {
    @Test
    fun countsEveryNormalizedForm() {
        val vocabulary = vocabularyOf("Aba cada, aba. Cada! aba")

        assertEquals(mapOf("aba" to 3, "cada" to 2), vocabulary.counts)
    }

    @Test
    fun countsCapitalStarts() {
        val vocabulary = vocabularyOf("Dios dios DIOS", "otro")

        assertEquals(mapOf("dios" to 2), vocabulary.capitalized)
        assertEquals(3, vocabulary.counts.getValue("dios"))
    }

    @Test
    fun tokensEqualTheNormalizerSplit() {
        val text = "Hóla, mundo; ni\u00ADño ñandú çu a²b 12 x\u0301y  -z"
        val vocabulary = vocabularyOf(text)
        val expected = TextNormalizer.normalize(text).split(' ').filter { it.isNotEmpty() }

        assertEquals(expected.toSet(), vocabulary.counts.keys)
        assertEquals(expected.size, vocabulary.counts.values.sum())
    }

    @Test
    fun softHyphenCedillaAndEnyeFollowTheNormalizer() {
        val vocabulary = vocabularyOf("ni\u00ADño çu ñu")

        assertEquals(setOf("niño", "cu", "ñu"), vocabulary.counts.keys)
    }

    @Test
    fun joinedFormsAreCountedSeparately() {
        val vocabulary = vocabularyOf("aa-bb aa’bb x'y-z lone")

        assertEquals(mapOf("aa-bb" to 2, "x-y-z" to 1), vocabulary.joined)
        assertEquals(2, vocabulary.counts["aa"])
        assertFalse("aa-bb" in vocabulary.counts)
    }

    @Test
    fun anEmptyBuilderGivesAnEmptyVocabulary() {
        val vocabulary = VocabularyBuilder().build()

        assertEquals(emptyMap<String, Int>(), vocabulary.counts)
        assertEquals(emptyMap<String, Int>(), vocabulary.joined)
    }
}
