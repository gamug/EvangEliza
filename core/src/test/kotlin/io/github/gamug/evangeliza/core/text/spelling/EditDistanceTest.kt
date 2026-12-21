package io.github.gamug.evangeliza.core.text.spelling

import org.junit.Assert.assertEquals
import org.junit.Test

class EditDistanceTest {
    @Test
    fun countsEditsAndSwaps() {
        assertEquals(0, EditDistance.bounded("casa", "casa", 2))
        assertEquals(1, EditDistance.bounded("casa", "cosa", 2))
        assertEquals(1, EditDistance.bounded("abcd", "acbd", 2))
        assertEquals(1, EditDistance.bounded("casa", "casas", 2))
        assertEquals(2, EditDistance.bounded("casa", "ca", 2))
    }

    @Test
    fun aDistanceOverTheLimitGivesLimitPlusOne() {
        assertEquals(3, EditDistance.bounded("abcd", "wxyz", 2))
        assertEquals(3, EditDistance.bounded("a", "abcdef", 2))
        assertEquals(2, EditDistance.bounded("ab", "cd", 1))
    }

    @Test
    fun emptyStringsWork() {
        assertEquals(0, EditDistance.bounded("", "", 2))
        assertEquals(2, EditDistance.bounded("", "ab", 2))
    }
}
