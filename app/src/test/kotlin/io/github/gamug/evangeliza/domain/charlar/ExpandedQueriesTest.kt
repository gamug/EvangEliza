package io.github.gamug.evangeliza.domain.charlar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpandedQueriesTest {
    @Test
    fun oneQueryPerLineIsRead() {
        assertEquals(listOf("fe", "gracia"), ExpandedQueries.parse("fe\ngracia"))
    }

    @Test
    fun bulletsDashesAndAsterisksAreRemoved() {
        val text = "- fe\n* gracia\n\u2022 amor\n\u2014 paz"

        assertEquals(listOf("fe", "gracia", "amor"), ExpandedQueries.parse(text))
    }

    @Test
    fun numberingIsRemovedWithBothMarks() {
        assertEquals(listOf("fe", "gracia"), ExpandedQueries.parse("1. fe\n2) gracia"))
    }

    @Test
    fun aLineWithOnlyNumberingIsDropped() {
        assertEquals(listOf("fe"), ExpandedQueries.parse("1.\n2)\n3. \nfe"))
    }

    @Test
    fun quotesAroundANumberedLineAreRemovedFirst() {
        assertEquals(listOf("fe"), ExpandedQueries.parse("\"1. fe\""))
    }

    @Test
    fun aNumberThatIsPartOfTheQueryIsKept() {
        assertEquals(listOf("2 reyes 5"), ExpandedQueries.parse("2 reyes 5"))
    }

    @Test
    fun surroundingQuotesAreRemoved() {
        val text = "\u00ABfe viva\u00BB\n\"gracia\"\n'amor'\n- \"paz\""

        assertEquals(listOf("fe viva", "gracia", "amor"), ExpandedQueries.parse(text))
    }

    @Test
    fun blankLinesAndLinesWithoutLettersAreDropped() {
        assertEquals(listOf("fe"), ExpandedQueries.parse("\n   \n-\n...\nfe\n"))
    }

    @Test
    fun aLineLongerThanTheLimitIsDroppedAndOneAtTheLimitIsKept() {
        val atLimit = "a".repeat(RetrievalLimits.MAX_QUERY_CHARACTERS)
        val tooLong = "b".repeat(RetrievalLimits.MAX_QUERY_CHARACTERS + 1)

        assertEquals(listOf(atLimit), ExpandedQueries.parse("$tooLong\n$atLimit"))
    }

    @Test
    fun repeatsAfterNormalisationAreDropped() {
        assertEquals(listOf("Fe"), ExpandedQueries.parse("Fe\n- fe\n\"FE\""))
    }

    @Test
    fun theQuestionAndEarlierQueriesAreDropped() {
        val text = "\u00BFQu\u00E9 es la fe?\nesperanza\nconfianza"

        val queries = ExpandedQueries.parse(text, listOf("\u00BFque es la fe?", "Esperanza"))

        assertEquals(listOf("confianza"), queries)
    }

    @Test
    fun atMostThreeUsableQueriesAreKept() {
        val text = "- \n uno\ndos\ntres\ncuatro\ncinco"

        assertEquals(listOf("uno", "dos", "tres"), ExpandedQueries.parse(text))
    }

    @Test
    fun nothingUsableGivesAnEmptyList() {
        assertTrue(ExpandedQueries.parse("").isEmpty())
        assertTrue(ExpandedQueries.parse("\n\n").isEmpty())
        assertTrue(ExpandedQueries.parse("???").isEmpty())
    }
}
