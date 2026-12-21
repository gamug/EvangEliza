package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class VerseRangeTest {
    @Test
    fun aRangeStaysInsideOneChapterAndInOrder() {
        assertThrows(IllegalArgumentException::class.java) {
            VerseRange(VerseId(1, 1, 1), VerseId(1, 2, 1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            VerseRange(VerseId(1, 1, 1), VerseId(2, 1, 1))
        }
        assertThrows(IllegalArgumentException::class.java) { range(2, 1) }
        assertEquals(REF, range(1, 3).ref)
        assertEquals(1..3, range(1, 3).numbers)
    }

    @Test
    fun rangesIntersectWhenTheyShareAVerse() {
        assertTrue(range(1, 2).intersects(range(2, 3)))
        assertTrue(range(1, 3).intersects(range(2)))
        assertFalse(range(1).intersects(range(2)))
        assertFalse(range(1).intersects(VerseRange(VerseId(1, 2, 1), VerseId(1, 2, 1))))
    }

    @Test
    fun aDraftRejectsWordsOutsideItsVerses() {
        assertThrows(IllegalArgumentException::class.java) {
            HighlightDraft(range(1, 2), words(point(1, 0), point(1, 2)), HighlightColor.BLUE, null)
        }
    }

    @Test
    fun colorsReadBackFromTheirCodes() {
        for (color in HighlightColor.entries) {
            assertEquals(color, HighlightColor.fromCode(color.code))
        }
        assertNull(HighlightColor.fromCode("red"))
    }
}
