package io.github.gamug.evangeliza.core.text.spelling

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NearestModernWordTest {
    private val nearest = NearestModernWord(mapOf("casa" to 10, "cosa" to 3, "mesa" to 5))

    @Test
    fun theNearestWordWins() {
        assertEquals(Proposal("casa", "EDIT1", emptyList()), nearest.find("casz", 1))
    }

    @Test
    fun aTieOnDistanceGoesToTheMostUsedWord() {
        assertEquals("casa", nearest.find("cxsa", 1)?.modern)
    }

    @Test
    fun distanceTwoNeedsEnoughUses() {
        assertEquals(Proposal("mesa", "EDIT2", emptyList()), nearest.find("mxxa", 5))
        assertNull(nearest.find("mxxa", 6))
    }

    @Test
    fun nothingNearGivesNull() {
        assertNull(nearest.find("zzzzzz", 1))
    }

    @Test
    fun aWordIsNeverItsOwnProposal() {
        assertEquals(
            "cosa",
            NearestModernWord(mapOf("casa" to 1, "cosa" to 1)).find("casa", 1)?.modern
        )
    }
}
