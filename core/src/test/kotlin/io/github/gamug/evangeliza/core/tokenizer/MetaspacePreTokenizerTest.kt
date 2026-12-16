package io.github.gamug.evangeliza.core.tokenizer

import org.junit.Assert.assertEquals
import org.junit.Test

class MetaspacePreTokenizerTest {
    private val s = MetaspacePreTokenizer.REPLACEMENT

    @Test
    fun emptyTextHasNoPiece() {
        assertEquals(emptyList<String>(), MetaspacePreTokenizer.split(""))
    }

    @Test
    fun aWordGetsALeadingReplacement() {
        assertEquals(listOf("${s}hola"), MetaspacePreTokenizer.split("hola"))
    }

    @Test
    fun spacesBecomeReplacementsThatStartNewPieces() {
        assertEquals(listOf("${s}hola", "${s}mundo"), MetaspacePreTokenizer.split("hola mundo"))
    }

    @Test
    fun aLeadingSpaceDoesNotGetASecondReplacement() {
        assertEquals(listOf("${s}hola"), MetaspacePreTokenizer.split(" hola"))
    }

    @Test
    fun aTrailingSpaceIsItsOwnPiece() {
        assertEquals(listOf("${s}hola", "$s"), MetaspacePreTokenizer.split("hola "))
    }

    @Test
    fun aLoneSpaceIsOneReplacement() {
        assertEquals(listOf("$s"), MetaspacePreTokenizer.split(" "))
    }

    @Test
    fun doubleReplacementsSplitIntoSinglePieces() {
        assertEquals(listOf("$s", "${s}a"), MetaspacePreTokenizer.split("  a"))
    }

    @Test
    fun aLiteralReplacementCharacterIsTreatedLikeASpace() {
        assertEquals(listOf("${s}a", "${s}b"), MetaspacePreTokenizer.split("a${s}b"))
        assertEquals(listOf("${s}a"), MetaspacePreTokenizer.split("${s}a"))
    }
}
