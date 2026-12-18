package io.github.gamug.evangeliza.domain.annotations

import org.junit.Assert.assertEquals
import org.junit.Test

class ChapterAnnotationResolverTest {
    private fun resolve(
        vararg highlights: StoredHighlight,
        version: String = "rvg_2004",
        texts: Map<Int, String> = TEXTS
    ) = resolveChapter(
        chapter(version, texts),
        StoredAnnotations(emptySet(), highlights.toList(), emptyList())
    )

    private fun piece(id: Long, start: Int, end: Int, whole: Boolean = false) =
        HighlightPiece(id, HighlightColor.YELLOW, start, end, whole)

    @Test
    fun theVersionWhereItWasMadeShowsTheExactWords() {
        val marks = resolve(highlight(1, point(2, 3), point(2, 8)))

        assertEquals(listOf(piece(1, 3, 8)), marks.of(2).highlights)
        assertEquals(VerseAnnotations.NONE, marks.of(1))
    }

    @Test
    fun aRangeShowsTheExactEndsAndTheWholeMiddle() {
        val marks = resolve(highlight(1, point(1, 4), point(3, 2)))

        assertEquals(listOf(piece(1, 4, len(1))), marks.of(1).highlights)
        assertEquals(listOf(piece(1, 0, len(2))), marks.of(2).highlights)
        assertEquals(listOf(piece(1, 0, 2)), marks.of(3).highlights)
    }

    @Test
    fun anotherVersionShowsTheWholeVerses() {
        val other = mapOf(1 to "Otra redacción inventada", 2 to "Más palabras inventadas")

        val marks = resolve(
            highlight(1, point(1, 4), point(2, 2)),
            version = "rv_1909",
            texts = other
        )

        assertEquals(listOf(piece(1, 0, other.getValue(1).length, true)), marks.of(1).highlights)
        assertEquals(listOf(piece(1, 0, other.getValue(2).length, true)), marks.of(2).highlights)
    }

    @Test
    fun aCorrectedTextShowsTheWholeVerse() {
        val corrected = TEXTS + (2 to "Palabrxs corregidas dos")

        val marks = resolve(highlight(1, point(2, 0), point(2, 8)), texts = corrected)

        val whole = piece(1, 0, corrected.getValue(2).length, true)
        assertEquals(listOf(whole), marks.of(2).highlights)
    }

    @Test
    fun aMigratedRowShowsTheWholeVerseInEveryVersion() {
        val migrated = StoredHighlight(
            1,
            HighlightDraft(range(3), null, HighlightColor.YELLOW, null),
            Stamps(1, 1)
        )

        for (version in listOf("rvg_2004", "rv_1909")) {
            assertEquals(
                listOf(piece(1, 0, len(3), true)),
                resolve(migrated, version = version).of(3).highlights
            )
        }
    }

    @Test
    fun wholeVersesArePaintedFirstAndTheNewestOnTop() {
        val marks = resolve(
            highlight(1, point(1, 0), point(1, 4)).at(9),
            highlight(2, point(1, 1), point(1, 5)).at(5),
            highlight(4, point(1, 0), point(1, 3), version = "rv_1909").at(20),
            highlight(3, point(1, 2), point(1, 6)).at(5)
        )

        assertEquals(listOf(4L, 2L, 3L, 1L), marks.of(1).highlights.map { it.highlightId })
    }

    @Test
    fun bookmarksAndNotesAreMarkedPerVerse() {
        val notes = listOf(NoteHeader(7, range(1, 2), 1), NoteHeader(8, range(2), 2))
        val stored = StoredAnnotations(setOf(verseId(3), verseId(9)), emptyList(), notes)

        val marks = resolveChapter(chapter(), stored)

        assertEquals(listOf(7L), marks.of(1).noteIds)
        assertEquals(listOf(7L, 8L), marks.of(2).noteIds)
        assertEquals(true, marks.of(3).bookmarked)
        assertEquals(notes, marks.notes)
        // A bookmark on a verse that this version does not hold is not shown.
        assertEquals(setOf(1, 2, 3), marks.verses.keys)
    }

    @Test
    fun versesThatThisVersionDoesNotHoldAreIgnored() {
        val marks = resolve(
            highlight(1, point(2, 0), point(3, 4)),
            version = "rv_1909",
            texts = TEXTS - 3
        )

        assertEquals(setOf(2), marks.verses.keys)
    }
}
