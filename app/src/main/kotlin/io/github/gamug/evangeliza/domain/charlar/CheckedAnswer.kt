package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.reading.passageReference

/**
 * Domain layer (adr-008): one verified citation. [verses] is one verse, or consecutive verses of one chapter, and
 * every verse is one of the verses that were sent (its text is the text of the sent version).
 */
data class Citation(val verses: List<Verse>)

/** Domain layer: the part of an answer that a section belongs to. The model marks the part; the screen words it. */
enum class AnswerPart { EXPLANATION, INTERPRETATION, TRADITIONS }

/** Domain layer: a block of an answer. */
sealed interface AnswerBlock {
    /** Text of the model with its marks removed; [citations] are shown as chips under it, in order. */
    data class Paragraph(val text: String, val citations: List<Citation>) : AnswerBlock

    /** A line that held only tags: the verses are shown as a quotation. */
    data class Quote(val citation: Citation) : AnswerBlock
}

/** Domain layer: the blocks of one [part], in the order of the answer. */
data class AnswerSection(val part: AnswerPart, val blocks: List<AnswerBlock>)

/**
 * Domain layer: an answer whose citations were checked against the verses that were sent (WI-030).
 *
 * [dropped] is the number of different tags that were removed because they were not a sent verse, malformed tags
 * included. [truncated] is passed on from the provider.
 */
data class CheckedAnswer(
    val versionCode: String,
    val sections: List<AnswerSection>,
    val dropped: Int,
    val truncated: Boolean
) {
    /** Every citation of the answer, in order. Every verse in them was sent. */
    val citations: List<Citation>
        get() = sections.flatMap { section ->
            section.blocks.flatMap { block ->
                when (block) {
                    is AnswerBlock.Paragraph -> block.citations
                    is AnswerBlock.Quote -> listOf(block.citation)
                }
            }
        }
}

/** Domain layer: the reference of the citation, such as "Efesios 2:9-10", with the book names of the version. */
fun Citation.reference(books: Map<Int, String>): String {
    val first = verses.first().id
    return passageReference(
        books[first.book].orEmpty(),
        first.chapter,
        listOf(first.verse..verses.last().id.verse)
    )
}

/** True when [next] is the verse after [previous] in the same chapter. */
internal fun follows(previous: VerseId, next: VerseId): Boolean =
    previous.book == next.book && previous.chapter == next.chapter &&
        next.verse == previous.verse + 1

/** Merges neighbours that follow each other (C-9) into one citation each. */
internal fun mergeConsecutive(verses: List<Verse>): List<Citation> {
    val chains = mutableListOf<MutableList<Verse>>()
    for (verse in verses) {
        val chain = chains.lastOrNull()
        if (chain != null && follows(chain.last().id, verse.id)) {
            chain.add(verse)
        } else {
            chains.add(mutableListOf(verse))
        }
    }
    return chains.map { Citation(it) }
}
