package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Verse
import org.junit.Assert.assertEquals
import org.junit.Test

private val WORDS =
    AnswerCopyWords("Interpretación", "Tradiciones", "Análisis bíblico · Evangeliza")
private val BOOKS = mapOf(45 to "Romanos", 49 to "Efesios", 59 to "Santiago")
private const val SHORT = "RV 1909"

private fun citation(book: Int, chapter: Int, vararg verses: Int) =
    Citation(verses.map { Verse(VerseId(book, chapter, it), "texto $it") })

private fun paragraph(text: String, vararg citations: Citation) =
    AnswerBlock.Paragraph(text, citations.toList())

private fun answer(vararg sections: AnswerSection, dropped: Int = 0, truncated: Boolean = false) =
    CheckedAnswer("rv_1909", sections.toList(), dropped, truncated)

private fun section(part: AnswerPart, vararg blocks: AnswerBlock) =
    AnswerSection(part, blocks.toList())

private fun blocks(answer: CheckedAnswer, question: String = "¿Pregunta?") =
    answerCopyBlocks(question, answer, BOOKS, SHORT, WORDS)

class AnswerCopyTest {
    private fun sampleAnswer(): CheckedAnswer {
        val efesios8 = Citation(
            listOf(
                Verse(
                    VerseId(49, 2, 8),
                    "Porque por gracia sois salvos por la fe; y esto no de vosotros, pues es don de Dios:"
                )
            )
        )
        val santiago = Citation(
            listOf(
                Verse(
                    VerseId(59, 2, 17),
                    "Así también la fe, si no tuviere obras, es muerta en sí misma."
                )
            )
        )
        return answer(
            section(
                AnswerPart.EXPLANATION,
                paragraph(
                    "La Biblia enseña que la salvación es un regalo de Dios " +
                        "que se recibe por la fe, y que las obras son el fruto de esa fe, no su precio."
                ),
                AnswerBlock.Quote(efesios8),
                paragraph(
                    "Pablo añade que nadie puede presumir de haber ganado " +
                        "la salvación, y que los creyentes fueron creados para hacer el bien.",
                    citation(49, 2, 9, 10)
                ),
                AnswerBlock.Quote(santiago),
                paragraph(
                    "Santiago habla de una fe que solo se dice y no se ve " +
                        "en la vida. Romanos, por su parte, insiste en que la justificación viene por la fe.",
                    citation(45, 3, 28)
                )
            ),
            section(
                AnswerPart.INTERPRETATION,
                paragraph(
                    "Muchos lectores entienden que Pablo explica cómo se " +
                        "recibe la salvación y que " +
                        "Santiago muestra cómo se reconoce una fe viva. Así, los dos textos se " +
                        "complementan."
                )
            ),
            section(
                AnswerPart.TRADITIONS,
                paragraph(
                    "Las tradiciones cristianas no coinciden en cómo se " +
                        "relacionan la fe y las obras en la justificación. Esta " +
                        "respuesta no presenta ninguna de esas posturas " +
                        "como enseñanza universal de la Biblia."
                )
            )
        )
    }

    @Test
    fun theSampleAnswerIsCopiedAsApproved() {
        val text = formatAnswerCopy(
            "¿Qué enseña la Biblia sobre la fe y las obras?",
            sampleAnswer(),
            BOOKS,
            SHORT,
            WORDS
        )

        assertEquals(
            """
            ¿Qué enseña la Biblia sobre la fe y las obras?

            La Biblia enseña que la salvación es un regalo de Dios que se recibe por la fe, y que las obras son el fruto de esa fe, no su precio.

            Porque por gracia sois salvos por la fe; y esto no de vosotros, pues es don de Dios:
            Efesios 2:8 (RV 1909)

            Pablo añade que nadie puede presumir de haber ganado la salvación, y que los creyentes fueron creados para hacer el bien. (Efesios 2:9-10, RV 1909)

            Así también la fe, si no tuviere obras, es muerta en sí misma.
            Santiago 2:17 (RV 1909)

            Santiago habla de una fe que solo se dice y no se ve en la vida. Romanos, por su parte, insiste en que la justificación viene por la fe. (Romanos 3:28, RV 1909)

            Interpretación
            Muchos lectores entienden que Pablo explica cómo se recibe la salvación y que Santiago muestra cómo se reconoce una fe viva. Así, los dos textos se complementan.

            Tradiciones: Las tradiciones cristianas no coinciden en cómo se relacionan la fe y las obras en la justificación. Esta respuesta no presenta ninguna de esas posturas como enseñanza universal de la Biblia.

            Análisis bíblico · Evangeliza
            """.trimIndent(),
            text
        )
    }

    @Test
    fun aParagraphWithSeveralChipsEndsWithAllOfThem() {
        val copy = blocks(
            answer(
                section(
                    AnswerPart.EXPLANATION,
                    paragraph("Texto.", citation(49, 2, 8), citation(45, 3, 28))
                )
            )
        )

        assertEquals(
            listOf("¿Pregunta?", "Texto. (Efesios 2:8; Romanos 3:28, RV 1909)"),
            copy
        )
    }

    @Test
    fun aParagraphWithoutCitationsHasNoEnding() {
        val copy = blocks(answer(section(AnswerPart.EXPLANATION, paragraph("Solo texto."))))

        assertEquals("Solo texto.", copy.last())
    }

    @Test
    fun aRangeQuoteJoinsItsVersesWithoutNumbers() {
        val copy = blocks(
            answer(section(AnswerPart.EXPLANATION, AnswerBlock.Quote(citation(49, 2, 9, 10))))
        )

        assertEquals("texto 9 texto 10\nEfesios 2:9-10 (RV 1909)", copy.last())
    }

    @Test
    fun repeatedSectionsKeepTheOrderOfTheModel() {
        val copy = blocks(
            answer(
                section(AnswerPart.INTERPRETATION, paragraph("Uno.")),
                section(AnswerPart.EXPLANATION, paragraph("Dos.")),
                section(AnswerPart.INTERPRETATION, paragraph("Tres."))
            )
        )

        assertEquals(
            listOf("¿Pregunta?", "Interpretación\nUno.", "Dos.", "Interpretación\nTres."),
            copy
        )
    }

    @Test
    fun aSecondInterpretationParagraphIsItsOwnBlock() {
        val copy = blocks(
            answer(section(AnswerPart.INTERPRETATION, paragraph("Uno."), paragraph("Dos.")))
        )

        assertEquals(listOf("¿Pregunta?", "Interpretación\nUno.", "Dos."), copy)
    }

    @Test
    fun severalTraditionsParagraphsAreJoinedByASpace() {
        val copy = blocks(
            answer(section(AnswerPart.TRADITIONS, paragraph("Uno."), paragraph("Dos.")))
        )

        assertEquals(listOf("¿Pregunta?", "Tradiciones: Uno. Dos."), copy)
    }

    @Test
    fun aQuoteInTraditionsStaysInline() {
        val copy = blocks(
            answer(
                section(
                    AnswerPart.TRADITIONS,
                    paragraph("Unos leen así.", citation(45, 3, 28)),
                    AnswerBlock.Quote(citation(49, 2, 8)),
                    paragraph("Otros no.")
                )
            )
        )

        assertEquals(
            listOf(
                "¿Pregunta?",
                "Tradiciones: Unos leen así. (Romanos 3:28, RV 1909) " +
                    "texto 8 (Efesios 2:8, RV 1909) Otros no."
            ),
            copy
        )
    }

    @Test
    fun droppedAndTruncatedNeverChangeTheCopy() {
        val sections = arrayOf(section(AnswerPart.EXPLANATION, paragraph("Texto.")))

        assertEquals(
            blocks(answer(*sections)),
            blocks(answer(*sections, dropped = 3, truncated = true))
        )
    }

    @Test
    fun lineBreaksOfTheQuestionStay() {
        val copy = blocks(
            answer(section(AnswerPart.EXPLANATION, paragraph("A\nB"))),
            question = "Uno\ndos"
        )

        assertEquals(listOf("Uno\ndos", "A\nB"), copy)
    }

    @Test
    fun theBlocksHaveNoEnding() {
        val copy = blocks(answer(section(AnswerPart.EXPLANATION, paragraph("Texto."))))

        assertEquals(listOf("¿Pregunta?", "Texto."), copy)
        assertEquals(
            "¿Pregunta?\n\nTexto.\n\n${WORDS.ending}",
            formatAnswerCopy(
                "¿Pregunta?",
                answer(section(AnswerPart.EXPLANATION, paragraph("Texto."))),
                BOOKS,
                SHORT,
                WORDS
            )
        )
    }
}
