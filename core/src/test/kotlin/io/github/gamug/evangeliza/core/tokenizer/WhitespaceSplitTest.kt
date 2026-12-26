package io.github.gamug.evangeliza.core.tokenizer

import org.junit.Assert.assertEquals
import org.junit.Test

class WhitespaceSplitTest {
    @Test
    fun emptyAndWhitespaceOnlyTextGiveNoWords() {
        assertEquals(emptyList<String>(), WhitespaceSplit.split(""))
        assertEquals(emptyList<String>(), WhitespaceSplit.split(" \t\n"))
    }

    @Test
    fun splitsOnEveryWhiteSpaceCharacterAndDropsEmptyWords() {
        val text = " a  b\u3000c\u2028d\u0085e "
        assertEquals(listOf("a", "b", "c", "d", "e"), WhitespaceSplit.split(text))
    }

    @Test
    fun charactersThatAreNotWhiteSpaceStayInsideTheWord() {
        assertEquals(listOf("a\u200Bb"), WhitespaceSplit.split("a\u200Bb"))
        assertEquals(listOf("a\u180Eb"), WhitespaceSplit.split("a\u180Eb"))
        assertEquals(listOf("a\uFEFFb"), WhitespaceSplit.split("a\uFEFFb"))
    }
}
