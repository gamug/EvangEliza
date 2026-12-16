package io.github.gamug.evangeliza.core.tokenizer

import org.junit.Assert.assertEquals
import org.junit.Test

class GraphemesTest {
    @Test
    fun emptyTextHasNoCluster() {
        assertEquals(emptyList<String>(), splitGraphemes(""))
    }

    @Test
    fun plainCharactersAreSeparateClusters() {
        assertEquals(listOf("a", "b", "c"), splitGraphemes("abc"))
    }

    @Test
    fun aCombiningMarkJoinsTheCharacterBefore() {
        assertEquals(listOf("e\u0301", "x"), splitGraphemes("e\u0301x"))
        assertEquals(listOf("a\u0301\u0302\u0303"), splitGraphemes("a\u0301\u0302\u0303"))
    }

    @Test
    fun aSpacingMarkAndAnEnclosingMarkJoin() {
        assertEquals(listOf("\u0915\u093E"), splitGraphemes("\u0915\u093E"))
        assertEquals(listOf("a\u20DD"), splitGraphemes("a\u20DD"))
    }

    @Test
    fun joinersAndSkinTonesJoinTheCharacterBefore() {
        assertEquals(listOf("a\u200D", "b"), splitGraphemes("a\u200Db"))
        assertEquals(listOf("a\u200C", "b"), splitGraphemes("a\u200Cb"))
        val thumbs = "\uD83D\uDC4D\uD83C\uDFFD"
        assertEquals(listOf(thumbs, "x"), splitGraphemes(thumbs + "x"))
    }

    @Test
    fun carriageReturnLineFeedIsOneCluster() {
        assertEquals(listOf("a", "\r\n", "b"), splitGraphemes("a\r\nb"))
    }

    @Test
    fun controlAndSeparatorCharactersBreakOnBothSides() {
        assertEquals(listOf("a", "\n", "\u0301"), splitGraphemes("a\n\u0301"))
        assertEquals(listOf("\n", "\n"), splitGraphemes("\n\n"))
        assertEquals(listOf("a", "\u2028", "b"), splitGraphemes("a\u2028b"))
        assertEquals(listOf("a", "\u2029", "b"), splitGraphemes("a\u2029b"))
    }

    @Test
    fun aLeadingMarkIsItsOwnCluster() {
        assertEquals(listOf("\u0301", "a"), splitGraphemes("\u0301a"))
    }

    @Test
    fun surrogatePairsStayWhole() {
        val smile = "\uD83D\uDE00"
        assertEquals(listOf(smile, smile), splitGraphemes(smile + smile))
    }
}
