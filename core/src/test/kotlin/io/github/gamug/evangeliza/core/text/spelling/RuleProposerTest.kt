package io.github.gamug.evangeliza.core.text.spelling

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RuleProposerTest {
    @Test
    fun twoStepsFindTheModernForm() {
        val proposal = RuleProposer(mapOf("hacer" to 10)).propose("fazer")

        assertEquals(Proposal("hacer", "C_Z+F_H", emptyList()), proposal)
    }

    @Test
    fun threeStepsAreNotFound() {
        assertNull(RuleProposer(mapOf("hacer" to 10)).propose("phazer"))
    }

    @Test
    fun theMostUsedModernFormWins() {
        val modern = mapOf("vavo" to 9, "babo" to 8, "bauo" to 7, "vabo" to 6)

        val proposal = RuleProposer(modern).propose("bavo")

        assertEquals("vavo", proposal?.modern)
        assertEquals(listOf("babo", "bauo"), proposal?.alternatives)
    }

    @Test
    fun aTieGoesToTheFewerStepsThenToTheForm() {
        val byStepsThenForm = RuleProposer(mapOf("vavo" to 1, "vabo" to 1)).propose("bavo")
        val byForm = RuleProposer(mapOf("vavo" to 1, "babo" to 1)).propose("bavo")

        assertEquals(Proposal("vavo", "B_V", listOf("vabo")), byStepsThenForm)
        assertEquals("babo", byForm?.modern)
        assertEquals(listOf("vavo"), byForm?.alternatives)
    }

    @Test
    fun noProposalWhenNothingIsAttested() {
        assertNull(RuleProposer(mapOf("zzz" to 1)).propose("bavo"))
    }
}
