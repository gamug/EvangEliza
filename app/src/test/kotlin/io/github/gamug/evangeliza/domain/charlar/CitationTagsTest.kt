package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Verse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun v(book: Int, chapter: Int, verse: Int) =
    Verse(VerseId(book, chapter, verse), "t$book-$chapter-$verse")

private val sentVerses = SentVerses(
    "rvg_2004",
    listOf(
        v(43, 3, 16),
        v(49, 2, 8),
        v(49, 2, 9),
        v(49, 2, 10),
        v(49, 3, 1),
        v(49, 3, 2),
        v(19, 23, 1)
    )
)

private val tags = CitationTags(sentVerses)

private fun ids(line: CheckedLine): List<String> =
    line.citations.map { citation -> citation.verses.joinToString("+") { it.id.toString() } }

class CitationTagsTest {
    // verified, unsent, context

    @Test
    fun aSentTagIsVerifiedAndLeavesTheText() {
        val line = tags.check("Dios amó al mundo [v:43-3-16].")

        assertEquals("Dios amó al mundo.", line.text)
        assertEquals(listOf("43-3-16"), ids(line))
        assertEquals(sentVerses.verses[0], line.citations.single().verses.single())
        assertTrue(line.dropped.isEmpty())
        assertFalse(line.onlyTags)
    }

    @Test
    fun aTagThatWasNotSentIsDroppedAndLeavesTheText() {
        val line = tags.check("Dice [v:43-3-17].")

        assertEquals("Dice.", line.text)
        assertTrue(line.citations.isEmpty())
        assertEquals(listOf("[v:43-3-17]"), line.dropped)
    }

    @Test
    fun aNextVerseNumberInAnotherChapterOrBookIsNotMerged() {
        val sent = SentVerses(
            "rvg_2004",
            listOf(v(49, 2, 10), v(49, 3, 11), v(49, 2, 11), v(50, 2, 11))
        )
        val check = CitationTags(sent)

        assertEquals(listOf("49-2-10", "49-3-11"), ids(check.check("[v:49-2-10][v:49-3-11]")))
        assertEquals(listOf("49-2-10", "50-2-11"), ids(check.check("[v:49-2-10][v:50-2-11]")))
        assertEquals(listOf("49-2-10+49-2-11"), ids(check.check("[v:49-2-10][v:49-2-11]")))
    }

    @Test
    fun aContextVerseCountsAsSent() {
        val context = SentVerses("rvg_2004", listOf(v(43, 3, 16), v(43, 3, 17)))
        val line = CitationTags(context).check("A [v:43-3-17]")

        assertEquals(listOf("43-3-17"), ids(line))
        assertTrue(line.dropped.isEmpty())
    }

    @Test
    fun theExampleTagOfTheInstructionsIsDroppedUnlessThatVerseWasSent() {
        val none = CitationTags(SentVerses("rvg_2004", emptyList()))

        assertEquals(listOf("[v:49-2-8]"), none.check("[v:49-2-8]").dropped)
        assertEquals(emptyList<String>(), tags.check("[v:49-2-8]").dropped)
    }

    @Test
    fun theTextOfACitationComesFromTheSentVersion() {
        val other = SentVerses("other", listOf(Verse(VerseId(49, 2, 8), "texto de otra versión")))
        val line = CitationTags(other).check("[v:49-2-8]")

        assertEquals("texto de otra versión", line.citations.single().verses.single().text)
    }

    @Test
    fun aReferenceWrittenWithoutATagStaysPlainText() {
        val line = tags.check("Juan 3:16 dice así")

        assertEquals("Juan 3:16 dice así", line.text)
        assertTrue(line.citations.isEmpty())
        assertTrue(line.dropped.isEmpty())
    }

    // malformed forms

    @Test
    fun everyMalformedFormIsDroppedWithItsRawText() {
        val malformed = listOf(
            "[V:43-3-16]",
            "[v: 43-3-16]",
            "[v:43-3-16 ]",
            "[ v : 43-3-16]",
            "[v:043-3-16]",
            "[v:49-2-8-10]",
            "[v:49-2-8, 49-2-9]",
            "[v:67-1-1]",
            "[v:99999999999999999999-1-1]",
            "[v:]",
            "[v:abc]"
        )
        for (tag in malformed) {
            val line = tags.check("a $tag b")
            assertTrue(tag, line.citations.isEmpty())
            assertEquals(tag, listOf(tag), line.dropped)
            assertEquals(tag, "a b", line.text)
        }
    }

    @Test
    fun anUnclosedTagBeforeProseLeavesTheProse() {
        val line = tags.check("Mira [v:49-2 y sigue")

        assertEquals("Mira y sigue", line.text)
        assertEquals(listOf("[v:49-2"), line.dropped)
    }

    @Test
    fun anUnclosedTagStopsAtTheFirstCharacterThatIsNotADigitOrADash() {
        val line = tags.check("[v:49-2-8 [v:49-2-9]")

        assertEquals(listOf("[v:49-2-8"), line.dropped)
        assertEquals(listOf("49-2-9"), ids(line))
    }

    @Test
    fun aBareStartOfATagIsDropped() {
        val line = tags.check("x [v: hola")

        assertEquals("x hola", line.text)
        assertEquals(listOf("[v: "), line.dropped)
    }

    @Test
    fun aBracketThatIsNotATagIsKept() {
        val line = tags.check("a [nota] b [x:1] [vv:1]")

        assertEquals("a [nota] b [x:1] [vv:1]", line.text)
        assertTrue(line.dropped.isEmpty())
    }

    // merging

    @Test
    fun twoConsecutiveVersesMergeIntoOneCitation() {
        val line = tags.check("[v:49-2-8][v:49-2-9]")

        assertEquals(listOf("49-2-8+49-2-9"), ids(line))
    }

    @Test
    fun threeConsecutiveVersesMergeIntoOneCitation() {
        val line = tags.check("x [v:49-2-8] [v:49-2-9] [v:49-2-10]")

        assertEquals(listOf("49-2-8+49-2-9+49-2-10"), ids(line))
    }

    @Test
    fun reversedVersesStaySeparate() {
        assertEquals(listOf("49-2-9", "49-2-8"), ids(tags.check("[v:49-2-9][v:49-2-8]")))
    }

    @Test
    fun aGapStopsTheMerge() {
        assertEquals(listOf("49-2-8", "49-2-10"), ids(tags.check("[v:49-2-8][v:49-2-10]")))
    }

    @Test
    fun aChapterChangeStopsTheMerge() {
        assertEquals(listOf("49-3-1+49-3-2"), ids(tags.check("[v:49-3-1][v:49-3-2]")))
        assertEquals(listOf("49-2-10", "49-3-1"), ids(tags.check("[v:49-2-10][v:49-3-1]")))
    }

    @Test
    fun aDroppedTagBetweenConsecutiveVersesDoesNotStopTheMerge() {
        val line = tags.check("[v:49-2-8][v:99-1-1][v:49-2-9]")

        assertEquals(listOf("49-2-8+49-2-9"), ids(line))
        assertEquals(listOf("[v:99-1-1]"), line.dropped)
        assertTrue(line.onlyTags)
    }

    @Test
    fun commaSemicolonAndYAreSeparatorsInARun() {
        assertEquals(listOf("49-2-8+49-2-9"), ids(tags.check("[v:49-2-8], [v:49-2-9]")))
        assertEquals(listOf("49-2-8+49-2-9"), ids(tags.check("[v:49-2-8]; [v:49-2-9]")))
        assertEquals(listOf("49-2-8+49-2-9"), ids(tags.check("[v:49-2-8] y [v:49-2-9]")))
        assertEquals(listOf("49-2-8+49-2-9"), ids(tags.check("[v:49-2-8] , ; [v:49-2-9]")))
    }

    @Test
    fun otherTextBetweenTagsMakesSeparateRuns() {
        val line = tags.check("[v:49-2-8] luego [v:49-2-9]")

        assertEquals(listOf("49-2-8", "49-2-9"), ids(line))
        assertEquals("luego", line.text.trim())
    }

    @Test
    fun aYGluedToATagIsNotASeparator() {
        val line = tags.check("[v:49-2-8]y[v:49-2-9]")

        assertEquals(listOf("49-2-8", "49-2-9"), ids(line))
        assertEquals("y", line.text)
    }

    @Test
    fun theSameVerseTwiceStaysTwoCitationsAtThisLayer() {
        assertEquals(listOf("49-2-8", "49-2-8"), ids(tags.check("[v:49-2-8] [v:49-2-8]")))
    }

    // clean-up of the text

    @Test
    fun punctuationAfterATagStaysAndTheSpaceBeforeItGoes() {
        assertEquals("Dios amó.", tags.check("Dios amó [v:43-3-16].").text)
        assertEquals("Dios amó; sigue", tags.check("Dios amó [v:43-3-16]; sigue").text)
        assertEquals("Dios amó, sigue", tags.check("Dios amó [v:43-3-16], sigue").text)
    }

    @Test
    fun aSeparatorDirectlyBeforeTheFirstTagGoesWithIt() {
        assertEquals("Dios amó.", tags.check("Dios amó, [v:43-3-16].").text)
        assertEquals("Dios amó.", tags.check("Dios amó ; [v:43-3-16].").text)
        assertEquals("Dios amó.", tags.check("Dios amó y [v:43-3-16].").text)
    }

    @Test
    fun aYThatIsPartOfAWordIsKept() {
        assertEquals("Dios hoy", tags.check("Dios hoy [v:43-3-16]").text)
    }

    @Test
    fun aYFollowedByAWordNotATagIsKept() {
        val line = tags.check("Pablo dice [v:49-2-8] y Juan [v:43-3-16]")

        assertEquals("Pablo dice y Juan", line.text)
        assertEquals(listOf("49-2-8", "43-3-16"), ids(line))
    }

    @Test
    fun parenthesesLeftEmptyAreRemovedWithTheSpaceBeforeThem() {
        assertEquals("dice más", tags.check("dice ([v:43-3-16]) más").text)
        assertEquals("dice más", tags.check("dice ( [v:43-3-16] ) más").text)
        assertEquals("dice más", tags.check("dice (([v:43-3-16])) más").text)
        assertEquals("dice.", tags.check("dice ([v:43-3-16]).").text)
        assertEquals("(Juan 3:16)", tags.check("(Juan 3:16, [v:43-3-16])").text)
    }

    @Test
    fun parenthesesWithTextAreKept() {
        assertEquals("a (b) c", tags.check("a (b) c").text)
    }

    @Test
    fun noWordsAreGluedByTheRemoval() {
        assertEquals("foo bar", tags.check("foo[v:43-3-16]bar").text)
        assertEquals("a1 2b", tags.check("a1[v:43-3-16]2b").text)
        assertEquals("foo bar", tags.check("foo [v:43-3-16]bar").text)
        assertEquals("foo.bar", tags.check("foo.[v:43-3-16]bar").text)
    }

    @Test
    fun textWithNoTagIsUnchanged() {
        val text = "  Sin etiquetas, y todo (igual)  y ;  ,  "

        assertEquals(text, tags.check(text).text)
    }

    @Test
    fun anEmptyLineGivesNothing() {
        val line = tags.check("")

        assertEquals(CheckedLine("", emptyList(), emptyList(), true), line)
    }

    @Test
    fun onlyTagsMeansNoLetterOrDigitIsLeft() {
        assertTrue(tags.check("[v:43-3-16]").onlyTags)
        assertTrue(tags.check(" [v:43-3-16] . ").onlyTags)
        assertTrue(tags.check("- [v:43-3-16]").onlyTags)
        assertTrue(tags.check("[v:43-3-17]").onlyTags)
        assertFalse(tags.check("[v:43-3-16] 1").onlyTags)
        assertFalse(tags.check("a [v:43-3-16]").onlyTags)
    }

    // size and safety

    @Test(timeout = 20_000)
    fun aVeryLongInputOfOpeningsDoesNotThrowOrHang() {
        val line = tags.check("[v:".repeat(100_000))

        assertEquals(100_000, line.dropped.size)
    }

    @Test(timeout = 20_000)
    fun aVeryLongNumberIsDroppedWithoutOverflow() {
        val digits = "9".repeat(100_000)
        val closed = tags.check("[v:$digits-1-1]")
        val unclosed = tags.check("[v:$digits")

        assertEquals(listOf("[v:$digits-1-1]"), closed.dropped)
        assertEquals(listOf("[v:$digits"), unclosed.dropped)
        assertTrue(closed.citations.isEmpty())
    }

    @Test(timeout = 20_000)
    fun aVeryLongLineOfSpacesAndBracketsDoesNotHang() {
        tags.check("[" + " ".repeat(100_000) + "x")
        tags.check("[ ".repeat(100_000))
        tags.check("[v:49-2-8]" + " ".repeat(100_000) + "[v:49-2-9]")
        tags.check("(".repeat(100_000) + "[v:49-2-8]" + ")".repeat(100_000))
        tags.check("[v:49-2-8]".repeat(100_000))
    }

    @Test
    fun aYNeedsASpaceOnEachSideToSeparateTwoTags() {
        assertEquals(listOf("49-2-8", "49-2-9"), ids(tags.check("[v:49-2-8],y [v:49-2-9]")))
        assertEquals(listOf("49-2-8", "49-2-9"), ids(tags.check("[v:49-2-8] y,[v:49-2-9]")))
        assertEquals(listOf("49-2-8+49-2-9"), ids(tags.check("[v:49-2-8] y [v:49-2-9]")))
    }

    @Test
    fun aYGluedToTheTagThatFollowsItStaysInTheText() {
        assertEquals("Casa y", tags.check("Casa y[v:43-3-16]").text)
        assertEquals("y", tags.check("y[v:43-3-16]").text)
        assertEquals("Casa", tags.check("Casa y [v:43-3-16]").text)
    }
}
