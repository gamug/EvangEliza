package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppliedMarksTest {
    private val two = MenuTarget.Verses(setOf(1, 2))

    @Test
    fun bookmarkedOnlyWhenEveryVerseHasOne() {
        val half = chapterMarks(mapOf(1 to verseMarks(bookmarked = true)))
        val both = chapterMarks(
            mapOf(1 to verseMarks(bookmarked = true), 2 to verseMarks(bookmarked = true))
        )

        assertFalse(appliedMarks(half, two).bookmarked)
        assertTrue(appliedMarks(both, two).bookmarked)
        assertEquals(AppliedMarks.NONE, appliedMarks(null, two))
    }

    @Test
    fun colorOnlyWhenEveryVerseSharesIt() {
        val yellow = piece(HighlightColor.YELLOW)
        val same = chapterMarks(
            mapOf(
                1 to verseMarks(highlights = listOf(yellow)),
                2 to verseMarks(highlights = listOf(yellow))
            )
        )
        val missing = chapterMarks(mapOf(1 to verseMarks(highlights = listOf(yellow))))

        assertEquals(HighlightColor.YELLOW, appliedMarks(same, two).color)
        assertNull(appliedMarks(missing, two).color)
    }

    @Test
    fun mixedSelectionHasNoColorButOffersQuitar() {
        val mixed = chapterMarks(
            mapOf(
                1 to verseMarks(highlights = listOf(piece(HighlightColor.YELLOW))),
                2 to verseMarks(highlights = listOf(piece(HighlightColor.GREEN, id = 2)))
            )
        )

        val applied = appliedMarks(mixed, two)

        assertNull(applied.color)
        assertTrue(applied.anyHighlight)
    }

    @Test
    fun noteAppliedOnlyForExactlyThatRange() {
        val marks = chapterMarks(emptyMap(), notes = listOf(noteOver(9, first = 1, last = 2)))

        assertEquals(9L, appliedMarks(marks, two).note?.id)
        assertNull(appliedMarks(marks, MenuTarget.Verses(setOf(1))).note)
        assertNull(appliedMarks(marks, MenuTarget.Verses(setOf(1, 2, 3))).note)
        assertNull(appliedMarks(marks, MenuTarget.Verses(setOf(1, 3))).note)
    }
}
