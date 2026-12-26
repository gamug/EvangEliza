package io.github.gamug.evangeliza.core.index

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class IndexLayoutTest {
    @Test
    fun threeVectorsOfFour() {
        val layout = IndexLayout.of(3, 4)
        assertEquals(4096L, layout.verseIdsOffset)
        assertEquals(4108L, layout.scalesOffset)
        assertEquals(16384L, layout.vectorsOffset)
        assertEquals(16396L, layout.fileSize)
    }

    @Test
    fun fullVersion() {
        val layout = IndexLayout.of(31102, 768)
        assertEquals(262144L, layout.vectorsOffset)
        assertEquals(24148480L, layout.fileSize)
    }

    @Test
    fun reina1858() {
        val layout = IndexLayout.of(7957, 768)
        assertEquals(81920L, layout.vectorsOffset)
        assertEquals(6192896L, layout.fileSize)
    }

    @Test
    fun anExactMultipleIsNotPaddedAgain() {
        // 4096 + 8 x count = 16384 when count = 1536.
        assertEquals(16384L, IndexLayout.of(1536, 1).vectorsOffset)
        assertEquals(32768L, IndexLayout.of(1537, 1).vectorsOffset)
    }

    @Test
    fun limits() {
        assertTrue(IndexLayout.isValid(1, 1))
        assertTrue(IndexLayout.isValid(100_000, 4096))
        assertFalse(IndexLayout.isValid(0, 4))
        assertFalse(IndexLayout.isValid(100_001, 4))
        assertFalse(IndexLayout.isValid(3, 0))
        assertFalse(IndexLayout.isValid(3, 4097))
        assertThrows(IllegalArgumentException::class.java) { IndexLayout.of(0, 4) }
        assertThrows(IllegalArgumentException::class.java) { IndexLayout.of(3, 4097) }
    }
}
