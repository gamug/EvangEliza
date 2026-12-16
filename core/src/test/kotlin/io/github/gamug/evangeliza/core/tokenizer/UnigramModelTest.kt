package io.github.gamug.evangeliza.core.tokenizer

import org.junit.Assert.assertEquals
import org.junit.Test

class UnigramModelTest {
    private fun model(vararg pieces: Pair<String, Double>): UnigramModel = UnigramModel(
        UnigramVocabulary(
            pieces.map {
                it.first
            },
            pieces.map { it.second }.toDoubleArray(),
            0
        )
    )

    private fun ids(model: UnigramModel, text: String) = model.encode(text).toList()

    @Test
    fun viterbiBeatsTheGreedyLongestMatch() {
        // "ab" would be the longest first match, but a + b scores -4 against -5.
        val model = model("<unk>" to 0.0, "a" to -2.0, "b" to -2.0, "ab" to -5.0)
        assertEquals(listOf(1, 2), ids(model, "ab"))
    }

    @Test
    fun theLongerPieceWinsWhenItScoresBetter() {
        val model = model("<unk>" to 0.0, "a" to -2.0, "b" to -2.0, "ab" to -3.0)
        assertEquals(listOf(3), ids(model, "ab"))
    }

    @Test
    fun theFirstPathWinsATie() {
        // [x, yz] and [xy, z] both score -3; the path found first (shorter first piece) stays.
        val model = model("<unk>" to 0.0, "x" to -1.0, "yz" to -2.0, "xy" to -2.0, "z" to -1.0)
        assertEquals(listOf(1, 2), ids(model, "xyz"))
    }

    @Test
    fun anUnknownCharacterGivesOneUnk() {
        val model = model("<unk>" to 0.0, "a" to -1.0)
        assertEquals(listOf(1, 0, 1), ids(model, "aza"))
    }

    @Test
    fun consecutiveUnknownCharactersFuseIntoOneUnk() {
        val model = model("<unk>" to 0.0, "a" to -1.0)
        assertEquals(listOf(0), ids(model, "zzz"))
        assertEquals(listOf(1, 0, 1), ids(model, "azzza"))
    }

    @Test
    fun aSurrogatePairIsOneUnknownCharacter() {
        val model = model("<unk>" to 0.0, "a" to -1.0)
        assertEquals(listOf(1, 0), ids(model, "a\uD83D\uDE00"))
        assertEquals(listOf(0), ids(model, "\uD83D\uDE00\uD83D\uDE01"))
    }

    @Test
    fun theUnknownScoreIsTheMinimumScoreMinusTen() {
        // With unkScore -15 the path [za, b] (-14) beats [unk, ab] (-19); with a small penalty it would not.
        val model = model("<unk>" to 0.0, "b" to -5.0, "ab" to -4.0, "za" to -9.0)
        assertEquals(listOf(3, 1), ids(model, "zab"))
    }

    @Test
    fun aDuplicatePieceTakesTheLastId() {
        val model = model("<unk>" to 0.0, "a" to -1.0, "a" to -1.0)
        assertEquals(listOf(2), ids(model, "a"))
    }

    @Test
    fun anEmptyPieceGivesNoIds() {
        assertEquals(emptyList<Int>(), ids(model("<unk>" to 0.0, "a" to -1.0), ""))
    }
}
