package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.TextNormalizer
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.reading.Verse

private const val MIN_RULE_DASHES = 3

// A tail of a truncated answer that is the start of a tag: `[`, `[v`, `[v:` or an unclosed tag, on the last line.
private val TAIL = Regex("""\[[^\S\n]*(?:[vV][^\S\n]*(?::[^\S\n]*[0-9-]*)?)?\z""")
private val LINK = Regex("""\[([^\[\]\n]*)]\(([^()\n]*)\)""")

private val HEADINGS = mapOf(
    "interpretacion" to AnswerPart.INTERPRETATION,
    "tradiciones" to AnswerPart.TRADITIONS
)

/**
 * Domain layer: the structure layer of the citation check (WI-030, adr-008). It reads the answer line by line,
 * finds the parts, paragraphs and quotes, and keeps only the tags that were sent. The rules are in `.sdd/PLAN.md`
 * (WI-030, parsing rules). It never throws and does not log.
 */
object CheckCitations {
    operator fun invoke(answer: ChatAnswer, sent: SentVerses): CheckedAnswer {
        val text = answer.text.replace("\r\n", "\n")
        val reader = AnswerReader(CitationTags(sent))
        val kept = if (answer.truncated) withoutTail(text) else text
        kept.split('\n').forEach { reader.read(it) }
        return reader.finish(sent.versionCode, answer.truncated)
    }

    /** Rule 10: the unclosed tag, or the start of one, at the end of a truncated answer is removed, uncounted. */
    private fun withoutTail(text: String): String {
        val trimmed = text.trimEnd()
        val tail = TAIL.find(trimmed)
        return if (tail == null) text else trimmed.substring(0, tail.range.first)
    }
}

/** The state of one pass over the lines of an answer. */
private class AnswerReader(private val tags: CitationTags) {
    private val sections = mutableListOf<AnswerSection>()
    private val blocks = mutableListOf<AnswerBlock>()
    private var part = AnswerPart.EXPLANATION
    private val lines = mutableListOf<String>()
    private val chips = mutableListOf<Citation>()
    private val quoteLines = mutableListOf<List<Citation>>()
    private val shown = mutableSetOf<VerseId>()
    private val dropped = mutableSetOf<String>()

    fun read(line: String) {
        val heading = headingOf(line)
        val body = stripLeadingMarks(line)
        when {
            line.isBlank() -> endGroup()
            heading != null -> startPart(heading)
            isHorizontalRule(body) -> Unit
            else -> readLine(body)
        }
    }

    fun finish(versionCode: String, truncated: Boolean): CheckedAnswer {
        endGroup()
        closeSection()
        return CheckedAnswer(versionCode, sections.toList(), dropped.size, truncated)
    }

    private fun readLine(body: String) {
        val checked = tags.check(body)
        dropped.addAll(checked.dropped)
        val text = cleanMarks(checked.text).trim()
        if (text.any { it.isLetterOrDigit() }) {
            addText(text, checked.citations)
        } else {
            closeParagraph()
            if (checked.citations.isNotEmpty()) quoteLines.add(checked.citations)
        }
    }

    private fun addText(text: String, citations: List<Citation>) {
        if (lines.isEmpty()) {
            flushQuotes()
            shown.clear()
        }
        lines.add(text)
        chips.addAll(citations.flatMap { newVerses(it.verses) })
    }

    /** Rule 5: the verses of a citation that this scope has not shown yet, merged again. */
    private fun newVerses(verses: List<Verse>): List<Citation> =
        mergeConsecutive(verses.filter { shown.add(it.id) })

    private fun closeParagraph() {
        if (lines.isEmpty()) return
        blocks.add(AnswerBlock.Paragraph(lines.joinToString("\n"), chips.toList()))
        lines.clear()
        chips.clear()
    }

    /** The tags-only lines that follow each other are one run: neighbours merge across the lines. */
    private fun flushQuotes() {
        val chains = mutableListOf<MutableList<Verse>>()
        for (citations in quoteLines) {
            citations.forEachIndexed { index, citation ->
                val last = chains.lastOrNull()
                val joins = index == 0 && last != null &&
                    follows(last.last().id, citation.verses.first().id)
                if (joins) {
                    last?.addAll(
                        citation.verses
                    )
                } else {
                    chains.add(citation.verses.toMutableList())
                }
            }
        }
        quoteLines.clear()
        chains.flatMap { newVerses(it) }.forEach { blocks.add(AnswerBlock.Quote(it)) }
    }

    private fun endGroup() {
        closeParagraph()
        flushQuotes()
        shown.clear()
    }

    private fun closeSection() {
        if (blocks.isNotEmpty()) sections.add(AnswerSection(part, blocks.toList()))
        blocks.clear()
    }

    private fun startPart(next: AnswerPart) {
        endGroup()
        closeSection()
        part = next
    }
}

private fun isHorizontalRule(body: String): Boolean =
    body.length >= MIN_RULE_DASHES && body.all { it == '-' }

/** Rule 8, step (a0): the part that [line] starts, or null. Only a line with no tag candidate can be a heading. */
private fun headingOf(line: String): AnswerPart? {
    if (CitationTags.hasCandidate(line)) return null
    val word = stripLeadingMarks(line).replace("**", "").replace("__", "").trim()
        .removeSuffix(":").trim()
    val onlyLetters = word.isNotEmpty() && word.all { it.isLetter() }
    return if (onlyLetters) HEADINGS[TextNormalizer.normalize(word)] else null
}

/** Step (a): the leading `#`, `>`, bullet and number marks, repeated. */
private fun stripLeadingMarks(line: String): String {
    val start = skipSpaces(line, 0)
    return line.substring(marksEnd(line, start))
}

private tailrec fun marksEnd(line: String, index: Int): Int {
    val next = skipSpaces(line, oneMarkEnd(line, index))
    return if (next > index) marksEnd(line, next) else index
}

private fun oneMarkEnd(line: String, index: Int): Int {
    val char = line.getOrNull(index) ?: return index
    return when {
        char == '#' -> skipWhile(line, index) { it == '#' }
        char == '>' -> index + 1
        char in "-*•" && line.getOrNull(index + 1)?.isWhitespace() == true -> index + 1
        char.isDigit() -> numberMarkEnd(line, index)
        else -> index
    }
}

private fun numberMarkEnd(line: String, index: Int): Int {
    val digitsEnd = skipWhile(line, index) { it.isDigit() }
    val closes = line.getOrNull(digitsEnd).let { it == '.' || it == ')' }
    val spaced = line.getOrNull(digitsEnd + 1)?.isWhitespace() == true
    return if (closes && spaced) digitsEnd + 1 else index
}

private fun skipSpaces(line: String, from: Int): Int = skipWhile(line, from) { it.isWhitespace() }

private tailrec fun skipWhile(line: String, from: Int, matches: (Char) -> Boolean): Int =
    if (from < line.length && matches(line[from])) skipWhile(line, from + 1, matches) else from

/** Step (c): marks inside the line are removed and their words kept. */
private fun cleanMarks(text: String): String {
    val unlinked = LINK.replace(text) { it.groupValues[1] }
    val plain = unlinked.replace("**", "").replace("__", "").replace("`", "")
    return plain.filterIndexed { index, char ->
        (char != '*' && char != '_') ||
            (isWordChar(plain, index - 1) && isWordChar(plain, index + 1))
    }
}

private fun isWordChar(text: String, index: Int): Boolean =
    text.getOrNull(index)?.isLetterOrDigit() == true
