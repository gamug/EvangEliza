package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Verse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VerseTagAndSentVersesTest {
    private val first = Verse(VerseId(43, 3, 16), "Porque de tal manera amó Dios al mundo")
    private val second = Verse(VerseId(49, 2, 8), "Porque por gracia sois salvos")

    @Test
    fun theTagIsTheCanonicalIdBetweenMarkers() {
        assertEquals("[v:49-2-8]", VerseTag.of(VerseId(49, 2, 8)))
        assertEquals("[v:1-1-1]", VerseTag.of(VerseId(1, 1, 1)))
        assertEquals("[v:66-22-21]", VerseTag.of(VerseId(66, 22, 21)))
    }

    @Test
    fun sentVersesAnswersOnlyForTheVersesItHolds() {
        val sent = SentVerses("rvg_2004", listOf(first, second))

        assertTrue(first.id in sent)
        assertTrue(sent.contains(second.id))
        assertFalse(sent.contains(VerseId(49, 2, 9)))
        assertEquals(first.text, sent.textOf(first.id))
        assertEquals(second.text, sent.textOf(second.id))
        assertNull(sent.textOf(VerseId(49, 2, 9)))
        assertEquals("rvg_2004", sent.versionCode)
        assertEquals(listOf(first, second), sent.verses)
    }

    @Test
    fun anEmptyListHoldsNothing() {
        val sent = SentVerses("rvg_2004", emptyList())

        assertFalse(sent.contains(first.id))
        assertNull(sent.textOf(first.id))
    }
}
