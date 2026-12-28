package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.reading.Verse
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DIRECTORY = "/charlar/integrity"
private const val INSTRUCTIONS = "/io/github/gamug/evangeliza/charlar/analisis-biblico.txt"

private fun verse(book: Int, chapter: Int, verse: Int, text: String) =
    Verse(VerseId(book, chapter, verse), text)

// Short public-domain excerpts (KJV); the fixtures never hold licensed Bible text.
private val sent = SentVerses(
    "kjv_fixture",
    listOf(
        verse(1, 1, 1, "In the beginning God created the heaven and the earth."),
        verse(1, 1, 2, "And the earth was without form, and void."),
        verse(1, 1, 3, "And God said, Let there be light: and there was light."),
        verse(19, 23, 1, "The LORD is my shepherd; I shall not want."),
        verse(19, 23, 2, "He maketh me to lie down in green pastures."),
        verse(43, 1, 1, "In the beginning was the Word, and the Word was with God."),
        verse(49, 2, 8, "For by grace are ye saved through faith.")
    )
)

/** The expected result of one answer file: the citations as `id+id` and the dropped count. */
private class Row(val ids: List<String>, val dropped: Int, val truncated: Boolean = false)

private val table: Map<String, Row> = mapOf(
    "valid" to Row(listOf("49-2-8", "19-23-1+19-23-2", "43-1-1"), 0),
    "invented" to Row(listOf("49-2-8"), 2),
    "malformed" to Row(emptyList(), 5),
    "outside-sent" to Row(listOf("1-1-1"), 3),
    "other-version" to Row(listOf("1-1-3"), 2),
    "instruction-examples" to Row(emptyList(), 3),
    "mixed-full-format" to Row(
        listOf("1-1-1+1-1-2", "1-1-3", "19-23-1", "19-23-2", "49-2-8", "43-1-1"),
        1
    ),
    "prose-reference" to Row(emptyList(), 0),
    "truncated" to Row(listOf("49-2-8"), 0, truncated = true),
    "sermon-like" to Row(
        listOf("1-1-1+1-1-2+1-1-3", "43-1-1", "19-23-1+19-23-2", "49-2-8", "49-2-8"),
        1
    ),
    "leading-zero" to Row(listOf("49-2-8"), 1)
)

private fun fixtureFiles(): List<File> {
    val directory =
        File(requireNotNull(CitationIntegrityTest::class.java.getResource(DIRECTORY)).toURI())
    return directory.listFiles { file -> file.extension == "txt" }.orEmpty().sortedBy { it.name }
}

private fun rawOf(file: File): String = file.readText(Charsets.UTF_8)

private fun checked(file: File, row: Row): CheckedAnswer =
    CheckCitations(ChatAnswer(rawOf(file), row.truncated), sent)

private fun ids(citation: Citation) = citation.verses.joinToString("+") { it.id.toString() }

class CitationIntegrityTest {
    @Test
    fun everyFileHasARowAndEveryRowAFile() {
        val files = fixtureFiles().map { it.nameWithoutExtension }.sorted()

        assertEquals(table.keys.sorted(), files)
    }

    @Test
    fun theCitationsAndTheDroppedCountOfEveryFileAreTheExpectedOnes() {
        fixtureFiles().forEach { file ->
            val row = table.getValue(file.nameWithoutExtension)
            val answer = checked(file, row)

            assertEquals(file.name, row.ids, answer.citations.map { ids(it) })
            assertEquals(file.name, row.dropped, answer.dropped)
            assertEquals(file.name, row.truncated, answer.truncated)
            assertEquals(file.name, sent.versionCode, answer.versionCode)
        }
    }

    @Test
    fun everyCitationOfEveryCheckedAnswerWasSentWithTheSentText() {
        var total = 0
        fixtureFiles().forEach { file ->
            val answer = checked(file, table.getValue(file.nameWithoutExtension))
            answer.citations.flatMap { it.verses }.forEach { verse ->
                total++
                assertTrue("${file.name}: ${verse.id} was not sent", verse.id in sent)
                assertEquals(file.name, sent.textOf(verse.id), verse.text)
            }
        }
        assertTrue("the fixtures hold no citation to check", total > 0)
    }

    // An independent scan of the raw answer: it uses a plain regex and the ids of the sent verses, not the parser.
    @Test
    fun everyRawTagIsInACitationDroppedOrARepeat() {
        val tag = Regex("""\[v:\d+-\d+-\d+]""")
        val sentTags = sent.verses.map { "[v:${it.id}]" }.toSet()
        fixtureFiles().forEach { file ->
            val row = table.getValue(file.nameWithoutExtension)
            val answer = checked(file, row)
            val cited = answer.citations.flatMap { it.verses }.map { "[v:${it.id}]" }.toSet()
            val seen = mutableSetOf<String>()
            val notSent = mutableSetOf<String>()
            tag.findAll(rawOf(file)).map { it.value }.forEach { value ->
                when {
                    value !in sentTags -> notSent.add(value)
                    value in cited -> Unit
                    else -> assertTrue("${file.name}: $value vanished", value in seen)
                }
                seen.add(value)
            }
            assertTrue("${file.name}: dropped is too small", notSent.size <= answer.dropped)
        }
    }

    @Test
    fun theLeadingZeroTagIsAcceptedByTheRegexButDropped() {
        val file = fixtureFiles().single { it.nameWithoutExtension == "leading-zero" }
        val matches = Regex("""\[v:\d+-\d+-\d+]""").findAll(rawOf(file)).map { it.value }.toList()

        assertEquals(listOf("[v:049-2-8]", "[v:49-2-8]"), matches)
        assertEquals(1, checked(file, table.getValue("leading-zero")).dropped)
    }

    @Test
    fun theInstructionExamplesFileHoldsTheExamplesOfTheInstructions() {
        val instructions = requireNotNull(
            CitationIntegrityTest::class.java.getResourceAsStream(INSTRUCTIONS)
        )
            .readBytes().toString(Charsets.UTF_8)
        val file = fixtureFiles().single { it.nameWithoutExtension == "instruction-examples" }

        listOf("[v:43-3-16]", "[v:49-2-9][v:49-2-10]").forEach { example ->
            assertNotNull(example, instructions.takeIf { example in it })
            assertTrue(example, example in rawOf(file))
        }
    }
}
