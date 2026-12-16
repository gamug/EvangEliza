package io.github.gamug.evangeliza.core.tokenizer.parity

import io.github.gamug.evangeliza.core.tokenizer.FixtureData
import io.github.gamug.evangeliza.core.tokenizer.JsonNumber
import io.github.gamug.evangeliza.core.tokenizer.readJsonDocument
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val HEADER = "Verse ID,Book Name,Book Number,Chapter,Verse,Text"
private const val PATH = "t.csv"

private fun parse(text: String, prefix: ByteArray = ByteArray(0)): List<Verse> =
    BibleCsv.parse(prefix + text.toByteArray(Charsets.UTF_8), PATH)

private fun message(text: String): String =
    assertThrows(ParityInputException::class.java) { parse(text) }.message.orEmpty()

class BibleCsvTest {
    @Test
    fun readsVersesAfterAPreambleWithEmptyAndOneFieldRows() {
        val verses = parse("\"Title\"\n\n$HEADER\n1,Gen,1,2,3,hola\n2,Gen,1,2,4,mundo\n")
        assertEquals(listOf(1, 2), verses.map { it.id })
        assertEquals(Verse(1, "Gen", "2", "3", "hola"), verses[0])
    }

    @Test
    fun stripsOneLeadingByteOrderMark() {
        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        assertEquals(1, parse("$HEADER\n1,a,1,1,1,x\n", bom).size)
    }

    @Test
    fun readsQuotedFields() {
        val verses = parse(
            "$HEADER\n1,a,1,1,1,\"con coma, dentro\"\n2,a,1,1,2,\"dice \"\"hola\"\"\"\n3,a,1,1,3,\"dos\nlineas\"\n"
        )
        assertEquals(
            listOf("con coma, dentro", "dice \"hola\"", "dos\nlineas"),
            verses.map { it.text }
        )
    }

    @Test
    fun acceptsCrLfAndNoFinalLineFeed() {
        val verses = parse("$HEADER\r\n1,a,1,1,1,uno\r\n2,a,1,1,2,dos")
        assertEquals(listOf("uno", "dos"), verses.map { it.text })
    }

    @Test
    fun keepsACrLfInsideQuotes() {
        assertEquals("a\r\nb", parse("$HEADER\r\n1,a,1,1,1,\"a\r\nb\"\r\n")[0].text)
    }

    @Test
    fun leadingZerosOfTheVerseIdAreDropped() {
        assertEquals(7, parse("$HEADER\n007,a,1,1,1,x\n")[0].id)
    }

    @Test
    fun anEmptyLineAfterTheHeaderHasZeroFields() {
        assertEquals(
            "FAILED: t.csv:2: expected 6 fields, found 0",
            message("$HEADER\n\n1,a,1,1,1,x\n")
        )
    }

    @Test
    fun rejectsInvalidUtf8() {
        val error = assertThrows(ParityInputException::class.java) {
            BibleCsv.parse(byteArrayOf(0x41, 0xC3.toByte(), 0x28), PATH)
        }
        assertTrue(error.message.orEmpty().startsWith("FAILED: t.csv is not valid UTF-8: "))
    }

    @Test
    fun rejectsDataBeforeTheHeader() {
        assertEquals(
            "FAILED: t.csv:1: expected the header row before verses",
            message("a,b\n$HEADER\n")
        )
    }

    @Test
    fun rejectsAMissingHeader() {
        assertEquals(
            "FAILED: t.csv: the header row ['Verse ID', 'Book Name', 'Book Number', " +
                "'Chapter', 'Verse', " +
                "'Text'] was not found",
            message("\"only one field\"\n")
        )
    }

    @Test
    fun namesTheLineAfterAMultiLineField() {
        assertEquals(
            "FAILED: t.csv:4: expected 6 fields, found 2",
            message("$HEADER\n1,a,1,1,1,\"dos\nlineas\"\n1,2\n")
        )
    }

    @Test
    fun rejectsNonDigitAndHugeVerseIds() {
        assertEquals(
            "FAILED: t.csv:2: Verse ID '1a' is not digits only",
            message("$HEADER\n1a,a,1,1,1,x\n")
        )
        assertEquals(
            "FAILED: t.csv:2: Verse ID '99999999999' is above 2147483647",
            message("$HEADER\n99999999999,a,1,1,1,x\n")
        )
    }

    @Test
    fun rejectsADuplicateVerseIdEvenWithLeadingZeros() {
        assertEquals(
            "FAILED: t.csv:3: duplicate Verse ID 1",
            message("$HEADER\n1,a,1,1,1,x\n001,a,1,1,2,y\n")
        )
    }

    @Test
    fun rejectsAnEmptyText() {
        assertEquals("FAILED: t.csv:2: empty Text", message("$HEADER\n1,a,1,1,1,\n"))
    }

    @Test
    fun rejectsAQuoteInsideAnUnquotedField() {
        assertEquals(
            "FAILED: t.csv:2: a quote inside an unquoted field",
            message("$HEADER\n1,a,1,1,1,ab\"c\n")
        )
    }

    @Test
    fun rejectsTextAfterAClosingQuote() {
        assertEquals(
            "FAILED: t.csv:2: text after a closing quote",
            message("$HEADER\n1,a,1,1,1,\"ab\"c\n")
        )
    }

    @Test
    fun rejectsTheEndOfTheFileInsideQuotes() {
        assertEquals(
            "FAILED: t.csv:3: the end of the file inside a quoted field",
            message("$HEADER\n1,a,1,1,1,\"ab\nc")
        )
    }

    @Test
    fun csvCasesGoldenFileGivesTheSameVersesAsThePythonOracle() {
        val verses = BibleCsv.parse(FixtureData.bytes("csv-cases.csv"), "csv-cases.csv")
        val expected = String(FixtureData.bytes("csv-cases-expected.jsonl"), Charsets.UTF_8)
            .removeSuffix("\n").split("\n").map { line ->
                val json = readJsonDocument(StringReader(line)) as Map<*, *>
                (json["verse_id"] as JsonNumber).literal.toInt() to json["text"] as String
            }
        assertEquals(expected, verses.map { it.id to it.text })
    }
}
