package io.github.gamug.evangeliza.core.tokenizer

import org.junit.Assert.assertEquals
import org.junit.Test

class AddedTokenSplitterTest {
    private val splitter =
        AddedTokenSplitter(
            listOf(
                AddedToken("<s>", 0, false),
                AddedToken("</s>", 2, false),
                AddedToken("<mask>", 9, true)
            )
        )

    private fun describe(text: String): List<String> =
        splitter.split(text).map { if (it.isSpecial) "#${it.specialId}" else "'${it.text}'" }

    @Test
    fun textWithoutTokensIsOneSegment() {
        assertEquals(listOf("'hola mundo'"), describe("hola mundo"))
    }

    @Test
    fun emptyTextHasNoSegment() {
        assertEquals(emptyList<String>(), describe(""))
    }

    @Test
    fun splitsAroundATokenInTheMiddle() {
        assertEquals(listOf("'x'", "#0", "'y'"), describe("x<s>y"))
    }

    @Test
    fun distinguishesTheStartTokenFromTheEndToken() {
        assertEquals(listOf("#0", "#2"), describe("<s></s>"))
        assertEquals(listOf("'a'", "#2", "'b'"), describe("a</s>b"))
    }

    @Test
    fun adjacentTokensGiveNoEmptyTextBetweenThem() {
        assertEquals(listOf("#0", "#0", "#9"), describe("<s><s><mask>"))
    }

    @Test
    fun aTokenAtTheStartAndEndKeepsTheRestAsText() {
        assertEquals(listOf("#0", "' texto '", "#2"), describe("<s> texto </s>"))
    }

    @Test
    fun anLstripTokenTakesTheWhiteSpaceBeforeIt() {
        assertEquals(listOf("'a'", "#9", "' b'"), describe("a <mask> b"))
        assertEquals(listOf("'a'", "#9"), describe("a\u00A0 \t<mask>"))
    }

    @Test
    fun anLstripTokenDoesNotTakeNonWhiteSpace() {
        assertEquals(listOf("'a.'", "#9"), describe("a.<mask>"))
    }

    @Test
    fun anLstripTokenNeverReachesBeforeThePreviousMatch() {
        assertEquals(listOf("#0", "#9"), describe("<s> <mask>"))
        assertEquals(listOf("#9", "#9"), describe("<mask> <mask>"))
    }

    @Test
    fun otherTokensKeepTheWhiteSpaceBeforeThem() {
        assertEquals(listOf("'a '", "#0"), describe("a <s>"))
    }
}
