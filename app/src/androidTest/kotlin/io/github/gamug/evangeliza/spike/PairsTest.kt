package io.github.gamug.evangeliza.spike

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/** Checks how query and passage ids are joined and padded for the reranker. Needs no model. */
@RunWith(AndroidJUnit4::class)
class PairsTest {
    private val eos = 2
    private val sep = 2

    @Test
    fun shortPairIsJoinedWithoutCutting() {
        val pair = Pairs.pair(intArrayOf(0, 5, 6, 2), intArrayOf(0, 7, 8, 9, 2), sep, 256)
        assertArrayEquals(intArrayOf(0, 5, 6, 2, 2, 7, 8, 9, 2), pair)
    }

    @Test
    fun longPassageIsCutToMaxLength() {
        val query = intArrayOf(0, 5, 6, 2)
        val passage = IntArray(100) {
            if (it == 0) {
                0
            } else if (it == 99) {
                eos
            } else {
                10 + it
            }
        }
        val pair = Pairs.pair(query, passage, sep, 20)
        assertEquals(20, pair.size)
        assertEquals(eos, pair.last())
        assertEquals(sep, pair[query.size])
    }

    @Test
    fun longQueryIsCutToHalfAndKeepsEos() {
        val query = IntArray(40) {
            if (it == 0) {
                0
            } else if (it == 39) {
                eos
            } else {
                100 + it
            }
        }
        val passage = IntArray(40) {
            if (it == 0) {
                0
            } else if (it == 39) {
                eos
            } else {
                200 + it
            }
        }
        val pair = Pairs.pair(query, passage, sep, 20)
        assertEquals(20, pair.size)
        assertEquals(eos, pair[9])
        assertEquals(sep, pair[10])
        assertEquals(eos, pair.last())
    }

    @Test
    fun batchPadsToTheLongestPair() {
        val batch = Pairs.batch(listOf(intArrayOf(0, 5, 2), intArrayOf(0, 7, 8, 9, 2)), 1)
        assertEquals(2, batch.rows)
        assertEquals(5, batch.width)
        assertArrayEquals(longArrayOf(0, 5, 2, 1, 1, 0, 7, 8, 9, 2), batch.ids)
        assertArrayEquals(longArrayOf(1, 1, 1, 0, 0, 1, 1, 1, 1, 1), batch.mask)
    }

    @Test
    fun badInputsAreRejected() {
        val ok = intArrayOf(0, 5, 2)
        val single = intArrayOf(0)
        assertThrows(IllegalArgumentException::class.java) { Pairs.pair(single, ok, sep, 256) }
        assertThrows(IllegalArgumentException::class.java) { Pairs.pair(ok, single, sep, 256) }
        assertThrows(IllegalArgumentException::class.java) { Pairs.pair(ok, ok, sep, 5) }
        assertThrows(IllegalArgumentException::class.java) { Pairs.batch(emptyList(), 1) }
    }
}
