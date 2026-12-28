package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.domain.provider.ChatRequest
import io.github.gamug.evangeliza.domain.reading.Verse

/**
 * Domain layer (WI-029): the only place that builds a [ChatRequest] for Charlar, so it is the one place that decides
 * what leaves the device. A request holds the approved instructions, the question and the tagged verses, and nothing
 * else: no version name or code, no earlier message, no setting, no identifier, no device data and no key.
 */
object CharlarRequests {
    private const val PASSAGE_BREAK = "\n\n"

    /**
     * The query-expansion request: [CharlarInstructions.expansion] for round 1, or [CharlarInstructions.expansionAgain]
     * when [again]; the content is the [question] without leading and trailing whitespace.
     *
     * The caller must check that the question is not blank first; the require is a last-resort invariant (an
     * IllegalArgumentException must never reach the Reader). The question length is not limited here (WI-031 and
     * WI-043 own the limit). An inner `\r\n` of the question is kept as it is, with no normalisation.
     *
     * @throws IllegalArgumentException when [question] is blank.
     */
    fun expansion(question: String, again: Boolean): ChatRequest {
        requireQuestion(question)
        return ChatRequest(
            instructions = if (again) {
                CharlarInstructions.expansionAgain
            } else {
                CharlarInstructions.expansion
            },
            content = question.trim()
        )
    }

    /**
     * The synthesis request: [CharlarInstructions.analisisBiblico] and the content
     * `Pregunta:\n<question>\n\nVersículos:\n<block>`. The block has one line per verse, `VerseTag.of(id) + " " +
     * text` with the text verbatim, in the Bible order of [sent]. Lines of one passage are joined by a line break and
     * passages by a blank line, with no trailing line break. A new passage starts wherever a verse is not the
     * immediate next verse of the previous one: same book, same chapter and verse number plus one (so consecutive
     * verses across a chapter boundary are two passages). The block is the length counted by [PassageSizing.lineLength]
     * minus the last line break, plus one character for each blank line between passages.
     *
     * A passage is defined by the contiguity of the verses in [sent], not by the windows [BuildPassages] took: a
     * numbering gap inside one window gives a blank line, and two touching windows merge into one passage.
     *
     * The caller must check that the question is not blank first; the require is a last-resort invariant (an
     * IllegalArgumentException must never reach the Reader). The question length is not limited here (WI-031 and
     * WI-043 own the limit). An inner `\r\n` of the question is kept as it is, with no normalisation.
     *
     * @throws IllegalArgumentException when [question] is blank, when [sent] holds no verse (with no verses there
     * is no synthesis request), or when its verses are not strictly increasing by id (Bible order, no duplicates).
     */
    fun synthesis(question: String, sent: SentVerses): ChatRequest {
        requireQuestion(question)
        require(sent.verses.isNotEmpty()) { "A synthesis request needs at least one verse" }
        require(sent.verses.zipWithNext().all { (a, b) -> a.id < b.id }) {
            "The verses of a synthesis request must be in Bible order, without duplicates"
        }
        return ChatRequest(
            instructions = CharlarInstructions.analisisBiblico,
            content = "Pregunta:\n" + question.trim() + "\n\nVersículos:\n" + block(sent.verses)
        )
    }

    private fun requireQuestion(question: String) =
        require(question.isNotBlank()) { "The question of a Charlar request must not be blank" }

    private fun block(verses: List<Verse>): String =
        passages(verses).joinToString(PASSAGE_BREAK) { passage ->
            passage.joinToString("\n") { VerseTag.of(it.id) + " " + it.text }
        }

    private fun passages(verses: List<Verse>): List<List<Verse>> {
        val result = mutableListOf<MutableList<Verse>>()
        for (verse in verses) {
            val last = result.lastOrNull()?.last()
            if (last != null && follows(last, verse)) {
                result.last().add(verse)
            } else {
                result.add(mutableListOf(verse))
            }
        }
        return result
    }

    private fun follows(previous: Verse, next: Verse): Boolean = next.id.book == previous.id.book &&
        next.id.chapter == previous.id.chapter &&
        next.id.verse == previous.id.verse + 1
}
