package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Verse
import org.junit.Assert.assertEquals
import org.junit.Test

private fun citation(vararg verses: Int) =
    Citation(verses.map { Verse(VerseId(49, 2, it), "texto $it") })

class CitationReferenceTest {
    private val books = mapOf(49 to "Efesios")

    @Test
    fun oneVerseShowsItAlone() {
        assertEquals("Efesios 2:8", citation(8).reference(books))
    }

    @Test
    fun aRangeShowsItsFirstAndLastVerse() {
        assertEquals("Efesios 2:9-10", citation(9, 10).reference(books))
    }

    @Test
    fun anUnknownBookLeavesTheNameEmpty() {
        assertEquals(" 2:8", citation(8).reference(emptyMap()))
    }
}
