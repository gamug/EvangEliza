package io.github.gamug.evangeliza.core.tokenizer

import java.util.concurrent.Executors
import org.junit.Assert.assertEquals
import org.junit.Test

class E5TokenizerTest {
    private val tokenizer = TinyTokenizerJson.load()
    private val base = TinyTokenizerJson.load(TinyTokenizerJson.baseJson())

    // Ids of the tiny vocabulary: 0 <s>, 2 </s>, 3 <unk>, 4 SPACE, 5 SPACE+a, 6 b, 7 SPACE+b,
    // 8 c, 9 SPACE+fi, 10 <mask>, where SPACE is U+2581.
    private fun ids(text: String) = tokenizer.encode(text).toList()

    @Test
    fun exposesTheSizesAndIds() {
        assertEquals(8, tokenizer.maxLength)
        assertEquals(0, tokenizer.bosId)
        assertEquals(2, tokenizer.eosId)
        assertEquals(11, tokenizer.vocabSize)
    }

    @Test
    fun addsTheStartAndEndTokens() {
        assertEquals(listOf(0, 5, 7, 2), ids("a b"))
    }

    @Test
    fun emptyTextGivesOnlyTheSpecialTokens() {
        assertEquals(listOf(0, 2), ids(""))
    }

    @Test
    fun aSingleSpaceIsOneReplacement() {
        assertEquals(listOf(0, 4, 2), ids(" "))
    }

    @Test
    fun normalizesBeforeSegmenting() {
        assertEquals(listOf(0, 5, 7, 2), ids("a\u00A0\u00A0b"))
        assertEquals(listOf(0, 9, 2), ids("\uFB01"))
    }

    @Test
    fun anUnknownCharacterGivesTheUnkId() {
        assertEquals(listOf(0, 4, 3, 2), ids("z"))
    }

    @Test
    fun aSpecialTokenInsideTextIsKept() {
        assertEquals(listOf(0, 5, 10, 7, 2), ids("a <mask> b"))
        assertEquals(listOf(0, 5, 0, 7, 2), ids("a<s> b"))
    }

    @Test
    fun textWithExactlyTheRoomIsNotTruncated() {
        assertEquals(listOf(0, 5, 7, 7, 7, 7, 7, 2), ids("a b b b b b"))
    }

    @Test
    fun longerTextIsCutOnTheRightKeepingTheEndToken() {
        assertEquals(listOf(0, 5, 7, 7, 7, 7, 7, 2), ids("a b b b b b b b b"))
        assertEquals(8, tokenizer.encode("a b b b b b b").size)
    }

    private fun baseIds(text: String) = base.encode(text).toList()

    @Test
    fun theBaseLayoutDropsLeadingTrailingAndRepeatedSpaces() {
        assertEquals(listOf(0, 5, 2), baseIds("a"))
        assertEquals(listOf(0, 5, 2), baseIds("a "))
        assertEquals(listOf(0, 5, 4, 2), ids("a "))
        assertEquals(listOf(0, 5, 7, 2), baseIds("  a  b  "))
        assertEquals(listOf(0, 5, 7, 4, 2), ids("  a  b  "))
        assertEquals(listOf(0, 2), baseIds("   "))
        assertEquals(listOf(0, 4, 2), ids("   "))
        assertEquals(listOf(0, 2), baseIds(""))
    }

    @Test
    fun theBaseLayoutSplitsOnEveryWhiteSpaceCharacter() {
        assertEquals(listOf(0, 5, 7, 2), baseIds("a\tb"))
        assertEquals(listOf(0, 5, 7, 2), baseIds("a\u3000b"))
        assertEquals(listOf(0, 5, 7, 2), baseIds("a\u00A0b"))
    }

    @Test
    fun theBaseLayoutKeepsTheSpaceMarkOfTheTextAsASplitPoint() {
        assertEquals(listOf(0, 5, 2), baseIds("\u2581a"))
        assertEquals(listOf(0, 5, 7, 2), baseIds("a\u2581b"))
    }

    @Test
    fun theBaseLayoutKeepsSpecialTokensAndNormalizes() {
        assertEquals(listOf(0, 5, 10, 7, 2), baseIds("a <mask> b"))
        assertEquals(listOf(0, 5, 0, 7, 2), baseIds("a <s> b"))
        assertEquals(listOf(0, 5, 4, 0, 7, 2), ids("a <s> b"))
        assertEquals(listOf(0, 9, 2), baseIds("\uFB01"))
    }

    @Test
    fun manyThreadsGetTheSameResult() {
        val pool = Executors.newFixedThreadPool(4)
        try {
            val results = (1..40).map { pool.submit<List<Int>> { ids("a b $it") } }.map { it.get() }
            results.forEachIndexed { index, value -> assertEquals(ids("a b ${index + 1}"), value) }
        } finally {
            pool.shutdown()
        }
    }
}
