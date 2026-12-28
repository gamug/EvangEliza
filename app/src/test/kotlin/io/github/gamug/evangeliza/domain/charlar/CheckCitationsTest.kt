package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.reading.Verse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private fun v(book: Int, chapter: Int, verse: Int) =
    Verse(VerseId(book, chapter, verse), "t$book-$chapter-$verse")

private val sent = SentVerses(
    "rvg_2004",
    listOf(v(43, 3, 16), v(49, 2, 8), v(49, 2, 9), v(49, 2, 10), v(49, 3, 1), v(19, 23, 1))
)

private fun check(text: String, truncated: Boolean = false): CheckedAnswer =
    CheckCitations(ChatAnswer(text, truncated), sent)

private fun ids(citation: Citation) = citation.verses.joinToString("+") { it.id.toString() }

/** The answer as a flat list: the part of each section, then its blocks as `P[text]{chips}` or `Q{ids}`. */
private fun shape(answer: CheckedAnswer): List<String> = answer.sections.flatMap { section ->
    listOf(section.part.name) + section.blocks.map { block ->
        when (block) {
            is AnswerBlock.Paragraph ->
                "P[${block.text}]" + block.citations.joinToString(",", "{", "}") { ids(it) }

            is AnswerBlock.Quote -> "Q{${ids(block.citation)}}"
        }
    }
}

private fun explanation(vararg blocks: String) = listOf("EXPLANATION") + blocks

class CheckCitationsTest {
    // basic

    @Test
    fun textWithoutTagsIsOneExplanationParagraph() {
        val answer = check("Hola mundo")

        assertEquals(explanation("P[Hola mundo]{}"), shape(answer))
        assertEquals(0, answer.dropped)
        assertFalse(answer.truncated)
        assertEquals("rvg_2004", answer.versionCode)
    }

    @Test
    fun aSentTagBecomesAChipOfItsParagraph() {
        val answer = check("Dios amó al mundo [v:43-3-16].")

        assertEquals(explanation("P[Dios amó al mundo.]{43-3-16}"), shape(answer))
        assertEquals(listOf("43-3-16"), answer.citations.map { ids(it) })
        assertEquals(sent.verses[0], answer.citations.single().verses.single())
    }

    @Test
    fun aTagThatWasNotSentIsDroppedAndCounted() {
        val answer = check("Dice [v:43-3-17].")

        assertEquals(explanation("P[Dice.]{}"), shape(answer))
        assertEquals(1, answer.dropped)
        assertTrue(answer.citations.isEmpty())
    }

    @Test
    fun theCitationsPropertyListsEveryCitationInOrder() {
        val answer = check("A [v:49-2-8]\n[v:19-23-1]\n\n## Tradiciones\nB [v:43-3-16]")

        assertEquals(listOf("49-2-8", "19-23-1", "43-3-16"), answer.citations.map { ids(it) })
    }

    @Test
    fun emptyTextHasNoSections() {
        val answer = check("")

        assertTrue(answer.sections.isEmpty())
        assertEquals(0, answer.dropped)
    }

    @Test
    fun textOfOnlyDroppedTagsHasNoSectionsAndKeepsTheCount() {
        val answer = check("[v:9-9-9]")

        assertTrue(answer.sections.isEmpty())
        assertEquals(1, answer.dropped)
    }

    @Test
    fun blankLinesAndSpacesOnlyGiveNothing() {
        assertTrue(check("\n  \n\t\n").sections.isEmpty())
    }

    @Test
    fun crlfIsAcceptedLikeLf() {
        val crlf = "A [v:49-2-8]\r\n\r\n## Interpretación\r\nB\r\n- [v:49-2-9]\r\n"
        val lf = crlf.replace("\r\n", "\n")

        assertEquals(shape(check(lf)), shape(check(crlf)))
        assertEquals(
            listOf("EXPLANATION", "P[A]{49-2-8}", "INTERPRETATION", "P[B]{}", "Q{49-2-9}"),
            shape(check(crlf))
        )
    }

    // paragraphs

    @Test
    fun aBlankLineEndsAParagraphAndASingleBreakStays() {
        val answer = check("Uno\nDos\n\n\nTres")

        assertEquals(explanation("P[Uno\nDos]{}", "P[Tres]{}"), shape(answer))
    }

    @Test
    fun aHorizontalRuleLineIsRemoved() {
        assertEquals(explanation("P[A\nB]{}"), shape(check("A\n---\nB")))
    }

    // headings

    @Test
    fun bothHeadingsMakeThreeSections() {
        val answer = check("Texto\n\n## Interpretación\nLa idea\n\n## Tradiciones\nSe cree")

        assertEquals(
            listOf(
                "EXPLANATION",
                "P[Texto]{}",
                "INTERPRETATION",
                "P[La idea]{}",
                "TRADITIONS",
                "P[Se cree]{}"
            ),
            shape(answer)
        )
    }

    @Test
    fun everyHeadingVariantIsRecognised() {
        val variants = listOf(
            "## Interpretación",
            "# interpretación",
            "###### INTERPRETACIÓN",
            "**Interpretación**",
            "**Interpretación**:",
            "**Interpretación:**",
            "__Interpretación__:",
            "Interpretación:",
            "Interpretación",
            "  Interpretacion  ",
            "- Interpretación",
            "1. Interpretación",
            "> Interpretación"
        )
        for (heading in variants) {
            assertEquals(
                heading,
                listOf("EXPLANATION", "P[A]{}", "INTERPRETATION", "P[B]{}"),
                shape(check("A\n$heading\nB"))
            )
        }
    }

    @Test
    fun theTraditionsHeadingVariantsAreRecognised() {
        for (heading in listOf(
            "## Tradiciones",
            "**Tradiciones**:",
            "Tradiciones:",
            "tradiciones"
        )) {
            assertEquals(
                heading,
                listOf("EXPLANATION", "P[A]{}", "TRADITIONS", "P[B]{}"),
                shape(check("A\n$heading\nB"))
            )
        }
    }

    @Test
    fun headingsInReverseOrderKeepTheModelOrder() {
        val answer = check("## Tradiciones\nT\n\n## Interpretación\nI")

        assertEquals(listOf("TRADITIONS", "P[T]{}", "INTERPRETATION", "P[I]{}"), shape(answer))
    }

    @Test
    fun aMissingHeadingLeavesTheTextAsExplanation() {
        assertEquals(
            listOf("EXPLANATION", "P[A]{}", "INTERPRETATION", "P[B]{}"),
            shape(check("A\n## Interpretación\nB"))
        )
        assertEquals(explanation("P[A]{}"), shape(check("A")))
    }

    @Test
    fun aRepeatedHeadingStartsAnotherSectionOfThatPart() {
        val answer = check("## Interpretación\nA\n\n## Interpretación\nB")

        assertEquals(
            listOf("INTERPRETATION", "P[A]{}", "INTERPRETATION", "P[B]{}"),
            shape(answer)
        )
    }

    @Test
    fun aSectionWithNoBlocksIsLeftOut() {
        assertEquals(
            listOf("TRADITIONS", "P[X]{}"),
            shape(check("## Interpretación\n\n## Tradiciones\nX"))
        )
        assertTrue(check("## Interpretación").sections.isEmpty())
    }

    @Test
    fun theWordInsideASentenceIsNotAHeading() {
        assertEquals(
            explanation("P[La Interpretación de Pablo]{}"),
            shape(check("La Interpretación de Pablo"))
        )
        assertEquals(
            explanation("P[Interpretación es clave]{}"),
            shape(check("Interpretación es clave"))
        )
    }

    @Test
    fun aHeadingWithATagIsAParagraphLine() {
        assertEquals(
            explanation("P[Interpretación]{49-2-8}"),
            shape(check("Interpretación [v:49-2-8]"))
        )
    }

    @Test
    fun aHeadingWithOtherCharactersIsNotAHeading() {
        assertEquals(explanation("P[Interpretación.]{}"), shape(check("Interpretación.")))
    }

    @Test
    fun aHeadingEndsTheParagraphAndTheRepeatScope() {
        val answer = check("A [v:49-2-8]\n## Interpretación\nB [v:49-2-8]")

        assertEquals(
            listOf("EXPLANATION", "P[A]{49-2-8}", "INTERPRETATION", "P[B]{49-2-8}"),
            shape(answer)
        )
    }

    // marks

    @Test
    fun boldAndUnderlineMarksAreRemovedAndTheWordsKept() {
        assertEquals(
            explanation("P[Esto es importante y esto.]{}"),
            shape(check("Esto es **importante** y __esto__."))
        )
    }

    @Test
    fun singleEmphasisAndBackticksAreRemovedButNotInsideWords() {
        assertEquals(
            explanation("P[Un énfasis y otro y código y snake_case y 2*3]{}"),
            shape(check("Un *énfasis* y _otro_ y `código` y snake_case y 2*3"))
        )
    }

    @Test
    fun anUnknownHeadingBecomesAParagraphLine() {
        assertEquals(explanation("P[Resumen\nTexto]{}"), shape(check("## Resumen\nTexto")))
    }

    @Test
    fun listLinesLoseTheirMarksAndStayOwnLines() {
        val answer = check("- uno\n* dos\n• tres\n1. cuatro\n2) cinco\n- 1. seis\n> siete")

        assertEquals(
            explanation("P[uno\ndos\ntres\ncuatro\ncinco\nseis\nsiete]{}"),
            shape(answer)
        )
    }

    @Test
    fun aBoldWordAtTheStartOfALineIsNotABullet() {
        assertEquals(explanation("P[Fe es clave]{}"), shape(check("**Fe** es clave")))
    }

    @Test
    fun aLinkBecomesItsText() {
        assertEquals(
            explanation("P[Efesios dice]{}"),
            shape(check("[Efesios](http://x.org/a) dice"))
        )
    }

    @Test
    fun aTagInFrontOfALinkTargetLeavesTheTargetAsText() {
        val answer = check("[v:49-2-8](Efesios 2:8)")

        assertEquals(explanation("P[(Efesios 2:8)]{49-2-8}"), shape(answer))
        assertEquals(1, check("[v:43-3-17](Juan 3:17)").dropped)
    }

    // quotes

    @Test
    fun aLineWithOneTagIsAQuote() {
        assertEquals(explanation("Q{49-2-8}"), shape(check("[v:49-2-8]")))
    }

    @Test
    fun aLineWithSeveralConsecutiveTagsIsOneQuote() {
        assertEquals(explanation("Q{49-2-9+49-2-10}"), shape(check("[v:49-2-9][v:49-2-10]")))
    }

    @Test
    fun aLineWithSeveralNonConsecutiveTagsGivesOneQuoteEach() {
        assertEquals(
            explanation("Q{49-2-8}", "Q{49-2-10}"),
            shape(check("[v:49-2-8] [v:49-2-10]"))
        )
    }

    @Test
    fun aBlankLineBetweenQuoteLinesResetsTheRepeatScope() {
        assertEquals(
            explanation("Q{49-2-8}", "Q{49-2-8}"),
            shape(check("[v:49-2-8]\n\n[v:49-2-8]"))
        )
    }

    @Test
    fun consecutiveTagsSeparatedByAPeriodAreTwoQuotes() {
        assertEquals(
            explanation("Q{49-2-8}", "Q{49-2-9}"),
            shape(check("[v:49-2-8]. [v:49-2-9]"))
        )
    }

    @Test
    fun consecutiveTagsSeparatedByACommaAreOneQuote() {
        assertEquals(explanation("Q{49-2-8+49-2-9}"), shape(check("[v:49-2-8], [v:49-2-9]")))
    }

    @Test
    fun quoteLinesWithMarksAndPunctuationAreQuotes() {
        for (line in listOf(
            "- [v:49-2-8]",
            "> [v:49-2-8]",
            "- 1. [v:49-2-8]",
            "[v:49-2-8].",
            "* [v:49-2-8]"
        )) {
            assertEquals(line, explanation("Q{49-2-8}"), shape(check(line)))
        }
    }

    @Test
    fun aQuoteLineOfOnlyDroppedTagsGivesNothing() {
        val answer = check("[v:43-3-17] [v:99-1-1]")

        assertTrue(answer.sections.isEmpty())
        assertEquals(2, answer.dropped)
    }

    @Test
    fun aQuoteLineEndsTheParagraph() {
        assertEquals(
            explanation("P[Texto]{}", "Q{49-2-8}", "P[Más texto]{}"),
            shape(check("Texto\n[v:49-2-8]\nMás texto"))
        )
    }

    @Test
    fun aLineOfOnlyDroppedTagsAlsoEndsTheParagraph() {
        assertEquals(
            explanation("P[Texto]{}", "P[Más]{}"),
            shape(check("Texto\n[v:43-3-17]\nMás"))
        )
    }

    @Test
    fun consecutiveTagsOnlyLinesAreOneRunAcrossLines() {
        assertEquals(
            explanation("Q{49-2-8+49-2-9+49-2-10}"),
            shape(check("[v:49-2-8]\n[v:49-2-9]\n[v:49-2-10]"))
        )
        assertEquals(
            explanation("Q{49-2-8+49-2-9}"),
            shape(check("- [v:49-2-8]\n> [v:49-2-9]"))
        )
    }

    @Test
    fun aDroppedOnlyLineBetweenTagsOnlyLinesDoesNotStopTheMerge() {
        val answer = check("[v:49-2-8]\n[v:99-1-1]\n[v:49-2-9]")

        assertEquals(explanation("Q{49-2-8+49-2-9}"), shape(answer))
        assertEquals(1, answer.dropped)
    }

    @Test
    fun aBlankLineBreaksTheTagsOnlyGroup() {
        assertEquals(
            explanation("Q{49-2-8}", "Q{49-2-9}"),
            shape(check("[v:49-2-8]\n\n[v:49-2-9]"))
        )
    }

    @Test
    fun tagsOnlyLinesThatDoNotFollowOnAreSeparateQuotes() {
        assertEquals(
            explanation("Q{49-2-9}", "Q{49-2-8}"),
            shape(check("[v:49-2-9]\n[v:49-2-8]"))
        )
        assertEquals(
            explanation("Q{49-2-8}", "Q{49-2-10}"),
            shape(check("[v:49-2-8]\n[v:49-2-10]"))
        )
    }

    // repeats

    @Test
    fun aVerseCitedTwiceInAParagraphIsOneChip() {
        assertEquals(
            explanation("P[Dice y luego.]{49-2-8}"),
            shape(check("Dice [v:49-2-8] y luego [v:49-2-8]."))
        )
        assertEquals(
            explanation("P[Uno\nDos]{49-2-8}"),
            shape(check("Uno [v:49-2-8]\nDos [v:49-2-8]"))
        )
    }

    @Test
    fun aRepeatedVerseIsNotCountedAsDropped() {
        assertEquals(0, check("A [v:49-2-8] B [v:49-2-8]").dropped)
    }

    @Test
    fun aCitationWithAShownVerseIsSplitAndMergedAgain() {
        val answer = check("X [v:49-2-9] Y [v:49-2-8][v:49-2-9][v:49-2-10]")

        assertEquals(explanation("P[X Y]{49-2-9,49-2-8,49-2-10}"), shape(answer))
    }

    @Test
    fun aCitationWithOnlyShownVersesIsLeftOut() {
        val answer = check("X [v:49-2-8][v:49-2-9] Y [v:49-2-8][v:49-2-9]")

        assertEquals(explanation("P[X Y]{49-2-8+49-2-9}"), shape(answer))
    }

    @Test
    fun theRepeatScopeStaysOpenOverTheTagsOnlyLinesAfterAParagraph() {
        assertEquals(
            explanation("P[Texto]{49-2-8}"),
            shape(check("Texto [v:49-2-8]\n[v:49-2-8]"))
        )
        assertEquals(
            explanation("P[Texto]{49-2-8}", "Q{49-2-9}"),
            shape(check("Texto [v:49-2-8]\n[v:49-2-8][v:49-2-9]"))
        )
    }

    @Test
    fun aVerseAlreadyQuotedInAGroupIsNotQuotedAgain() {
        assertEquals(
            explanation("Q{49-2-8}"),
            shape(check("[v:49-2-8]\n[v:49-2-8]"))
        )
    }

    @Test
    fun aBlankLineStartsAFreshScope() {
        assertEquals(
            explanation("P[A]{49-2-8}", "P[B]{49-2-8}"),
            shape(check("A [v:49-2-8]\n\nB [v:49-2-8]"))
        )
    }

    @Test
    fun aNewParagraphAfterAQuoteStartsAFreshScope() {
        assertEquals(
            explanation("P[A]{49-2-8}", "Q{49-2-9}", "P[B]{49-2-8}"),
            shape(check("A [v:49-2-8]\n[v:49-2-9]\nB [v:49-2-8]"))
        )
    }

    // dropped count

    @Test
    fun theSameDroppedTagRepeatedCountsOnce() {
        val answer = check("A [v:1-1-1] B [v:1-1-1]\n\nC [v:1-1-1]")

        assertEquals(1, answer.dropped)
    }

    @Test
    fun differentDroppedTagsCountOneEach() {
        val answer = check("A [v:1-1-1] [V:43-3-16] [v:1-1-2] [v:49-2 y B [v:1-1-1]")

        assertEquals(4, answer.dropped)
    }

    @Test
    fun theCountCoversTheWholeAnswerIncludingQuoteLines() {
        val answer = check("A [v:1-1-1]\n[v:1-1-2]\n\n## Tradiciones\nB [v:1-1-3] [v:1-1-1]")

        assertEquals(3, answer.dropped)
    }

    @Test
    fun malformedTagsAreCountedByTheirRawText() {
        val answer = check("[v: 43-3-16] x [v:43-3-16 ] x [v: 43-3-16]")

        assertEquals(2, answer.dropped)
    }

    // truncated

    @Test
    fun aTruncatedAnswerWithAnUnclosedTagLosesThatTailWithoutCountingIt() {
        for (tail in listOf(
            "[v:49-2",
            "[v:",
            "[v",
            "[",
            "[  V ",
            "[ v : ",
            "[v:49-2-8",
            "[v:49-2-8  \n\n"
        )) {
            val answer = check("Dice $tail", truncated = true)

            assertEquals(tail, explanation("P[Dice]{}"), shape(answer))
            assertEquals(tail, 0, answer.dropped)
            assertTrue(answer.truncated)
        }
    }

    @Test
    fun theSameTailIsCountedWhenTheAnswerIsNotTruncated() {
        val answer = check("Dice [v:49-2")

        assertEquals(explanation("P[Dice]{}"), shape(answer))
        assertEquals(1, answer.dropped)
        assertFalse(answer.truncated)
    }

    @Test
    fun aTruncatedAnswerKeepsAClosedTagAtItsEnd() {
        assertEquals(
            explanation("P[Dice]{49-2-8}"),
            shape(check("Dice [v:49-2-8]", truncated = true))
        )
    }

    @Test
    fun aTailStartMustBeOnTheLastLineWithNothingAfterIt() {
        val answer = check("Dice [v:49-2\nmás", truncated = true)

        assertEquals(explanation("P[Dice\nmás]{}"), shape(answer))
        assertEquals(1, answer.dropped)
        assertEquals(explanation("P[a [x]{}"), shape(check("a [x", truncated = true)))
    }

    @Test
    fun aTruncatedAnswerOfOnlyATailHasNoSections() {
        val answer = check("[v:49", truncated = true)

        assertTrue(answer.sections.isEmpty())
        assertEquals(0, answer.dropped)
        assertTrue(answer.truncated)
    }

    // never throws

    @Test(timeout = 30_000)
    fun veryLongInputsDoNotThrowOrHang() {
        for (truncated in listOf(false, true)) {
            check("[v:".repeat(100_000), truncated)
            check("9".repeat(100_000), truncated)
            check("[v:" + "9".repeat(100_000), truncated)
            check("> ".repeat(100_000) + "[v:49-2-8]", truncated)
            check("**".repeat(100_000), truncated)
            check("[a](".repeat(100_000), truncated)
            check("[v:49-2-8]\n".repeat(20_000), truncated)
            check("A [v:49-2-8]\n\n".repeat(20_000), truncated)
            check("[" + " ".repeat(100_000), truncated)
        }
    }

    // marks at the start of a line

    @Test
    fun aNumberThatIsNotAListMarkKeepsItsDigits() {
        assertEquals(explanation("P[3.5 años]{}"), shape(check("3.5 años")))
        assertEquals(explanation("P[En 2024.]{}"), shape(check("En 2024.")))
        assertEquals(explanation("P[1  Juan]{}"), shape(check("1  Juan")))
    }

    @Test
    fun aNumberMarkOfSeveralDigitsIsRemoved() {
        assertEquals(listOf("INTERPRETATION", "P[A]{}"), shape(check("10. Interpretación\nA")))
        assertEquals(listOf("TRADITIONS", "P[A]{}"), shape(check("12) Tradiciones\nA")))
    }

    @Test
    fun marksAfterIndentationAreRemoved() {
        assertEquals(listOf("INTERPRETATION", "P[A]{}"), shape(check("  - Interpretación\nA")))
        assertEquals(listOf("TRADITIONS", "P[A]{}"), shape(check("   1. Tradiciones\nA")))
        assertEquals(explanation("P[item]{}"), shape(check("  - item")))
    }

    @Test
    fun anAsteriskBulletBeforeAHeadingStartsThePart() {
        assertEquals(listOf("INTERPRETATION", "P[A]{}"), shape(check("* Interpretación\nA")))
        assertEquals(listOf("TRADITIONS", "P[A]{}"), shape(check("* Tradiciones\nA")))
    }

    @Test
    fun aLineOfOnlyTwoDashesIsNotARuleAndEndsTheParagraph() {
        assertEquals(explanation("P[A]{}", "P[B]{}"), shape(check("A\n--\nB")))
        assertEquals(explanation("P[A]{}", "P[B]{}"), shape(check("A\n-\nB")))
    }
}
