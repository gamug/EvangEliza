package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.BibleCsvRow
import io.github.gamug.evangeliza.core.text.TextNormalizer
import io.github.gamug.evangeliza.core.tokenizer.passageInput
import io.github.gamug.evangeliza.core.tokenizer.queryInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VariantTextsTest {
    private fun row(book: Int, chapter: Int, verse: Int, text: String) =
        BibleCsvRow(1, "Libro", vid(book, chapter, verse), text)

    private val rows =
        listOf(
            row(1, 1, 1, "uno"),
            row(1, 1, 2, "dos tres"),
            row(1, 1, 3, "cuatro"),
            row(1, 2, 1, "cinco"),
            row(2, 1, 1, "seis")
        )

    private fun inputs(format: PassageFormat) = VariantTexts.passageInputs(format, rows)

    @Test
    fun rawIsThePassageInputOfTheText() {
        assertEquals(rows.map { passageInput(it.text) }, inputs(PassageFormat.RAW))
    }

    @Test
    fun queryPrefixedStartsWithTheQueryPrefix() {
        assertTrue(inputs(PassageFormat.QUERY_PREFIXED).all { it.startsWith("query: ") })
        assertEquals("query: uno", inputs(PassageFormat.QUERY_PREFIXED).first())
    }

    @Test
    fun referenceHoldsBookChapterAndVerse() {
        val source = listOf(row(1, 1, 2, "uno dos"))
        val one = VariantTexts.passageInputs(PassageFormat.REFERENCE, source)
        assertEquals(listOf("passage: Libro 1:2. uno dos"), one)
    }

    @Test
    fun normalizedFoldsCaseAndAccents() {
        val source = listOf(row(1, 1, 1, "Él   DIJO, Árbol"))
        val result = VariantTexts.passageInputs(PassageFormat.NORMALIZED, source).single()
        assertEquals(passageInput(TextNormalizer.normalize("Él   DIJO, Árbol")), result)
        assertEquals(result, result.lowercase())
        assertTrue(!result.contains('É') && !result.contains('Á') && !result.contains('é'))
        val again = VariantTexts.passageInputs(
            PassageFormat.NORMALIZED,
            listOf(row(1, 1, 1, result.removePrefix("passage: ")))
        )
        assertEquals(listOf(result), again)
    }

    @Test
    fun contextOneJoinsNeighboursOfTheSameChapter() {
        assertEquals(
            listOf(
                "passage: uno dos tres",
                "passage: uno dos tres cuatro",
                "passage: dos tres cuatro",
                "passage: cinco",
                "passage: seis"
            ),
            inputs(PassageFormat.CONTEXT_1)
        )
    }

    @Test
    fun contextTwoStopsAtTheChapterAndBookBoundary() {
        val single = listOf(row(1, 1, 1, "a"), row(1, 1, 2, "b"), row(1, 1, 3, "c"))
        val wide = single + row(1, 1, 4, "d") + row(1, 1, 5, "e") + row(1, 2, 1, "f")
        assertEquals(
            listOf(
                "passage: a b c",
                "passage: a b c d",
                "passage: a b c d e",
                "passage: b c d e",
                "passage: c d e",
                "passage: f"
            ),
            VariantTexts.passageInputs(PassageFormat.CONTEXT_2, wide)
        )
        assertEquals("passage: seis", inputs(PassageFormat.CONTEXT_2).last())
    }

    @Test
    fun contextSeparatorIsASingleSpace() {
        val result = inputs(PassageFormat.CONTEXT_1)[1]
        assertTrue(!result.contains("  "))
    }

    @Test
    fun queriesAreTrimmedFirst() {
        assertEquals("query: hola", VariantTexts.queryInput(QueryFormat.QUERY_PREFIX, "  hola  "))
        assertEquals(
            "passage: hola",
            VariantTexts.queryInput(QueryFormat.PASSAGE_PREFIX, "  hola  ")
        )
        assertEquals("query: hola", VariantTexts.queryInput(QueryFormat.NORMALIZED, "  Hola  "))
    }

    @Test
    fun queryPrefixIsTheCoreQueryInput() {
        assertEquals(queryInput("hola"), VariantTexts.queryInput(QueryFormat.QUERY_PREFIX, "hola"))
    }
}
