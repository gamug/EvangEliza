@file:Suppress("MatchingDeclarationName") // the file holds the copy functions as well

package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.domain.reading.formatPassageCopy

/** Domain layer: the words of the copied text that the screen supplies in Spanish. */
data class AnswerCopyWords(val interpretation: String, val traditions: String, val ending: String)

/**
 * Domain layer (C-15, S-24): the blocks of the copied answer, without the ending: the question as shown, then every
 * section in the order of the model. A repeated section repeats its heading. [dropped][CheckedAnswer.dropped] and
 * [truncated][CheckedAnswer.truncated] never change the copy.
 */
fun answerCopyBlocks(
    question: String,
    answer: CheckedAnswer,
    books: Map<Int, String>,
    shortVersion: String,
    words: AnswerCopyWords
): List<String> {
    val blocks = mutableListOf(question)
    for (section in answer.sections) {
        val own = section.blocks.map { it.copy(books, shortVersion) }
        when (section.part) {
            AnswerPart.EXPLANATION -> blocks += own

            AnswerPart.INTERPRETATION -> {
                blocks += own.mapIndexed { index, text ->
                    if (index == 0) words.interpretation + "\n" + text else text
                }
            }

            AnswerPart.TRADITIONS -> {
                val inline = section.blocks.map { it.inline(books, shortVersion) }
                blocks += words.traditions + ": " + inline.joinToString(" ")
            }
        }
    }
    return blocks
}

/** Domain layer: the whole copied text: [answerCopyBlocks] and the ending, separated by a blank line. */
fun formatAnswerCopy(
    question: String,
    answer: CheckedAnswer,
    books: Map<Int, String>,
    shortVersion: String,
    words: AnswerCopyWords
): String = (answerCopyBlocks(question, answer, books, shortVersion, words) + words.ending)
    .joinToString("\n\n")

private fun Citation.text(): String = verses.joinToString(" ") { it.text }

private fun AnswerBlock.copy(books: Map<Int, String>, shortVersion: String): String = when (this) {
    is AnswerBlock.Paragraph -> paragraphText(books, shortVersion)

    is AnswerBlock.Quote ->
        formatPassageCopy(citation.text(), citation.reference(books), shortVersion)
}

private fun AnswerBlock.inline(books: Map<Int, String>, shortVersion: String): String =
    when (this) {
        is AnswerBlock.Paragraph -> paragraphText(books, shortVersion)
        is AnswerBlock.Quote -> "${citation.text()} (${citation.reference(books)}, $shortVersion)"
    }

private fun AnswerBlock.Paragraph.paragraphText(
    books: Map<Int, String>,
    shortVersion: String
): String = if (citations.isEmpty()) {
    text
} else {
    "$text (${citations.joinToString("; ") { it.reference(books) }}, $shortVersion)"
}
