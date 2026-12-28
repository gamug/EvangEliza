package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PassageSizingTest {
    private val chapter = (1..10).toSet()

    @Test
    fun theWindowHoldsTheContextOnBothSides() {
        assertEquals(listOf(3, 4, 5, 6, 7), PassageSizing.window(5, 2, chapter))
        assertEquals(listOf(4, 5, 6), PassageSizing.window(5, 1, chapter))
        assertEquals(listOf(5), PassageSizing.window(5, 0, chapter))
    }

    @Test
    fun theWindowIsClippedAtTheChapterEdges() {
        assertEquals(listOf(1, 2, 3), PassageSizing.window(1, 2, chapter))
        assertEquals(listOf(1, 2, 3, 4), PassageSizing.window(2, 2, chapter))
        assertEquals(listOf(8, 9, 10), PassageSizing.window(10, 2, chapter))
    }

    @Test
    fun theWindowKeepsOnlyVersesTheChapterHolds() {
        assertEquals(listOf(3, 5, 6), PassageSizing.window(5, 2, setOf(3, 5, 6, 9)))
        assertTrue(PassageSizing.window(5, 2, setOf(1, 2)).isEmpty())
    }

    @Test
    fun aLineIsTheTagASpaceTheTextAndALineBreak() {
        val id = VerseId(49, 2, 8)

        assertEquals("[v:49-2-8] ".length + "abc".length + 1, PassageSizing.lineLength(id, "abc"))
    }

    @Test
    fun anAdditionThatReachesTheLimitFitsAndOneMoreCharacterDoesNot() {
        assertTrue(PassageSizing.fits(used = 90, added = 10, max = 100))
        assertFalse(PassageSizing.fits(used = 90, added = 11, max = 100))
        assertTrue(PassageSizing.fits(used = 0, added = 0, max = 100))
    }
}
