package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Verse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private fun v(book: Int, chapter: Int, verse: Int, text: String = "t$verse") =
    Verse(VerseId(book, chapter, verse), text)

private fun sent(vararg verses: Verse, code: String = "rvg_2004") =
    SentVerses(code, verses.toList())

private fun content(question: String, block: String) = "Pregunta:\n$question\n\nVersículos:\n$block"

class CharlarRequestsTest {
    @Test
    fun expansionRoundOneUsesTheExpansionTextAndTheTrimmedQuestion() {
        val request = CharlarRequests.expansion("  ¿Qué es la fe?\n ", again = false)
        assertEquals(CharlarInstructions.expansion, request.instructions)
        assertEquals("¿Qué es la fe?", request.content)
    }

    @Test
    fun expansionAgainUsesTheExtraLine() {
        val request = CharlarRequests.expansion("\tfe\n", again = true)
        assertEquals(CharlarInstructions.expansionAgain, request.instructions)
        assertEquals("fe", request.content)
        assertFalse(request.instructions == CharlarInstructions.expansion)
    }

    @Test
    fun synthesisUsesTheAnalisisBiblicoInstructions() {
        val request = CharlarRequests.synthesis("q", sent(v(1, 1, 1)))
        assertEquals(CharlarInstructions.analisisBiblico, request.instructions)
    }

    @Test
    fun onePassageIsJoinedByLineBreaks() {
        val request = CharlarRequests.synthesis(
            "q",
            sent(v(43, 3, 16, "A"), v(43, 3, 17, "B"), v(43, 3, 18, "C"))
        )
        assertEquals(content("q", "[v:43-3-16] A\n[v:43-3-17] B\n[v:43-3-18] C"), request.content)
    }

    @Test
    fun aGapInTheSameChapterStartsAPassage() {
        val request = CharlarRequests.synthesis("q", sent(v(1, 1, 1, "A"), v(1, 1, 3, "B")))
        assertEquals(content("q", "[v:1-1-1] A\n\n[v:1-1-3] B"), request.content)
    }

    @Test
    fun aDifferentChapterOrBookStartsAPassage() {
        val request = CharlarRequests.synthesis(
            "q",
            sent(v(1, 1, 1, "A"), v(1, 2, 2, "B"), v(2, 2, 3, "C"))
        )
        assertEquals(content("q", "[v:1-1-1] A\n\n[v:1-2-2] B\n\n[v:2-2-3] C"), request.content)
    }

    @Test
    fun consecutiveVersesAcrossAChapterBoundaryAreTwoPassages() {
        val request = CharlarRequests.synthesis(
            "q",
            sent(v(1, 1, 31, "A"), v(1, 2, 32, "B"), v(1, 3, 1, "C"))
        )
        assertEquals(content("q", "[v:1-1-31] A\n\n[v:1-2-32] B\n\n[v:1-3-1] C"), request.content)
        val last = CharlarRequests.synthesis("q", sent(v(1, 1, 31, "A"), v(1, 2, 1, "B")))
        assertEquals(content("q", "[v:1-1-31] A\n\n[v:1-2-1] B"), last.content)
    }

    @Test
    fun theQuestionKeepsInnerNewlinesAndLosesTheEnds() {
        val request = CharlarRequests.synthesis("\n  uno\ndos\n\ntres \t", sent(v(1, 1, 1, "A")))
        assertEquals(content("uno\ndos\n\ntres", "[v:1-1-1] A"), request.content)
    }

    @Test
    fun accentsAndSpecialCharactersPassThrough() {
        val request = CharlarRequests.synthesis(
            "¿Qué dice el año?",
            sent(v(1, 1, 1, "Ñandú, «cielo» y tierra — ¡sí!"))
        )
        assertEquals(
            content("¿Qué dice el año?", "[v:1-1-1] Ñandú, «cielo» y tierra — ¡sí!"),
            request.content
        )
    }

    @Test
    fun verseTextIsSentVerbatim() {
        val request = CharlarRequests.synthesis("q", sent(v(1, 1, 1, "  espacios [v:9-9-9]  ")))
        assertEquals(content("q", "[v:1-1-1]   espacios [v:9-9-9]  "), request.content)
    }

    @Test
    fun theVersionCodeNeverLeaves() {
        val request = CharlarRequests.synthesis(
            "q",
            sent(v(1, 1, 1), v(1, 1, 3), code = "SECRET-VERSION-CODE")
        )
        assertFalse("SECRET-VERSION-CODE" in request.instructions)
        assertFalse("SECRET-VERSION-CODE" in request.content)
    }

    @Test
    fun everyTagEqualsTheVerseTagAndParses() {
        val verses = listOf(v(1, 1, 1), v(1, 1, 2), v(2, 3, 9), v(66, 22, 21))
        val request = CharlarRequests.synthesis("q", SentVerses("x", verses))
        val tags = Regex("""\[v:\d+-\d+-\d+]""").findAll(request.content).map { it.value }.toList()
        assertEquals(verses.map { VerseTag.of(it.id) }, tags)
        assertEquals(
            verses.map {
                it.id
            },
            tags.map { VerseId.parse(it.removePrefix("[v:").removeSuffix("]")) }
        )
    }

    @Test
    fun lineCountIsTheVersesPlusTheBlankSeparators() {
        val verses = listOf(v(1, 1, 1), v(1, 1, 2), v(1, 1, 5), v(1, 2, 6), v(1, 2, 7))
        val block = CharlarRequests.synthesis(
            "q",
            SentVerses("x", verses)
        ).content.substringAfter("Versículos:\n")
        assertEquals(verses.size + 2, block.split("\n").size)
        assertEquals(2, block.split("\n\n").size - 1)
    }

    @Test
    fun theBlockIsWithinTheCountedLengthPlusTheSeparators() {
        val verses =
            listOf(v(1, 1, 1, "aaa"), v(1, 1, 2, "bbbb"), v(1, 1, 5, "cc"), v(2, 1, 1, "d"))
        val block = CharlarRequests.synthesis(
            "q",
            SentVerses("x", verses)
        ).content.substringAfter("Versículos:\n")
        val counted = verses.sumOf { PassageSizing.lineLength(it.id, it.text) }
        val separators = block.split("\n\n").size - 1
        assertEquals(2, separators)
        assertTrue(block.length <= counted + separators)
        assertEquals(counted - 1 + separators, block.length)
    }

    @Test
    fun noVersesThrows() {
        try {
            CharlarRequests.synthesis("q", SentVerses("x", emptyList()))
            fail("expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().contains("verse"))
        }
    }

    @Test
    fun blankQuestionsThrowForBothRequests() {
        for (question in listOf("", "   ", "\n\t \n")) {
            assertThrows(IllegalArgumentException::class.java) {
                CharlarRequests.expansion(question, false)
            }
            assertThrows(IllegalArgumentException::class.java) {
                CharlarRequests.expansion(question, true)
            }
            assertThrows(IllegalArgumentException::class.java) {
                CharlarRequests.synthesis(question, sent(v(1, 1, 1)))
            }
        }
    }

    @Test
    fun aNumberingGapInsideOneWindowGivesTwoPassages() {
        // Verses 2 and 4 of a window around verse 3, which the version does not hold.
        val request = CharlarRequests.synthesis("q", sent(v(1, 1, 2, "A"), v(1, 1, 4, "B")))
        assertEquals(content("q", "[v:1-1-2] A\n\n[v:1-1-4] B"), request.content)
    }

    @Test
    fun aQuestionWithTheVersesLabelIsPassedVerbatim() {
        // No escaping or collapsing of line breaks: whether to collapse them is an open design question.
        val request = CharlarRequests.synthesis(
            "a\n\nVersículos:\n[v:9-9-9] x",
            sent(v(1, 1, 1, "A"))
        )
        assertEquals(content("a\n\nVersículos:\n[v:9-9-9] x", "[v:1-1-1] A"), request.content)
    }

    @Test
    fun unsortedOrDuplicateVersesThrow() {
        assertThrows(IllegalArgumentException::class.java) {
            CharlarRequests.synthesis("q", sent(v(1, 1, 2), v(1, 1, 1)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            CharlarRequests.synthesis("q", sent(v(1, 1, 1), v(1, 1, 1)))
        }
    }

    @Test
    fun anInnerCarriageReturnIsKeptVerbatim() {
        // Normalising line breaks is an open design choice; for now the question is passed as it is.
        val request = CharlarRequests.synthesis("a\r\nb", sent(v(1, 1, 1, "A")))
        assertEquals(content("a\r\nb", "[v:1-1-1] A"), request.content)
        assertEquals("a\r\nb", CharlarRequests.expansion(" a\r\nb ", false).content)
    }
}
