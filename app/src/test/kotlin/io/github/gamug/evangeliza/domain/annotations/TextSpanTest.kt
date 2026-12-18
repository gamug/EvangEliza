package io.github.gamug.evangeliza.domain.annotations

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TextSpanTest {
    @Test
    fun aSpanMustHaveSomethingBetweenItsEnds() {
        assertThrows(IllegalArgumentException::class.java) { span(point(1, 2), point(1, 2)) }
        assertThrows(IllegalArgumentException::class.java) { span(point(2, 0), point(1, 5)) }
    }

    @Test
    fun aPointNeedsAVerseAndAnOffset() {
        assertThrows(IllegalArgumentException::class.java) { point(0, 0) }
        assertThrows(IllegalArgumentException::class.java) { point(1, -1) }
    }

    @Test
    fun theVersesOfASpanRunFromItsStartToItsEnd() {
        assertEquals(range(1, 3), span(point(1, 4), point(3, 2)).verses)
    }
}
