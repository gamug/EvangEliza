package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.domain.reading.Verse

/**
 * Domain layer: one line without its tags (WI-030). [text] is the line after removal, [citations] are verified and
 * merged within each run, [dropped] holds the raw text of every candidate that was not a sent verse, repeats included,
 * and [onlyTags] is true when no letter or digit is left in [text].
 */
internal data class CheckedLine(
    val text: String,
    val citations: List<Citation>,
    val dropped: List<String>,
    val onlyTags: Boolean
)

// A closed candidate, or, if it is not closed, only its digits and dashes: the prose after it stays.
private val CANDIDATE = Regex("""\[\s*[vV]\s*:[^\[\]\n]*\]|\[\s*[vV]\s*:\s*[0-9-]*""")

private class Candidate(val start: Int, val end: Int, val text: String, val verse: Verse?)

/**
 * Domain layer: the tag layer of the citation check. It knows nothing about headings or markdown. A candidate is
 * verified only when its text is exactly the tag of a sent verse; every other candidate is dropped (adr-008).
 * It never throws and does not log.
 */
internal class CitationTags(sent: SentVerses) {
    private val verseByTag: Map<String, Verse> = sent.verses.associateBy { VerseTag.of(it.id) }

    /** Checks one line (no line break), removing every tag candidate from its text. */
    fun check(line: String): CheckedLine {
        val candidates = CANDIDATE.findAll(line).map { match ->
            Candidate(match.range.first, match.range.last + 1, match.value, verseByTag[match.value])
        }.toList()
        val runs = splitRuns(line, candidates)
        val text = removeRuns(line, runs)
        return CheckedLine(
            text = text,
            citations = runs.flatMap { run -> mergeConsecutive(run.mapNotNull { it.verse }) },
            dropped = candidates.filter { it.verse == null }.map { it.text },
            onlyTags = text.none { it.isLetterOrDigit() }
        )
    }

    companion object {
        /** True when [line] holds at least one tag candidate, verified or not. */
        fun hasCandidate(line: String): Boolean = CANDIDATE.containsMatchIn(line)
    }
}

private fun splitRuns(line: String, candidates: List<Candidate>): List<List<Candidate>> {
    val runs = mutableListOf<MutableList<Candidate>>()
    for (candidate in candidates) {
        val previous = runs.lastOrNull()?.last()
        if (previous != null && isGap(line, previous.end, candidate.start)) {
            runs.last().add(candidate)
        } else {
            runs.add(mutableListOf(candidate))
        }
    }
    return runs
}

/** A gap holds only spaces, `,`, `;` and the word `y` with a space on both sides. */
private fun isGap(line: String, from: Int, to: Int): Boolean = (from until to).all { index ->
    val char = line[index]
    char.isWhitespace() || char == ',' || char == ';' || isSeparatorWord(line, from, to, index)
}

private fun isSeparatorWord(line: String, from: Int, to: Int, index: Int): Boolean =
    line[index] == 'y' && index > from && index + 1 < to &&
        line[index - 1].isWhitespace() && line[index + 1].isWhitespace()

private fun removeRuns(line: String, runs: List<List<Candidate>>): String {
    val out = StringBuilder(line.length)
    var cursor = 0
    var removed = false
    for (run in runs) {
        val range = removalRange(line, run.first().start, run.last().end)
        if (range.first > cursor) {
            appendKept(out, line.substring(cursor, range.first), removed)
        }
        removed = true
        cursor = maxOf(cursor, range.last + 1)
    }
    appendKept(out, line.substring(cursor), removed)
    return out.toString()
}

/** Appends [kept]; when a removal sits right before it and would join two letters or digits, one space stays. */
private fun appendKept(out: StringBuilder, kept: String, removedBefore: Boolean) {
    val joins = removedBefore && out.isNotEmpty() && kept.isNotEmpty() &&
        out.last().isLetterOrDigit() && kept.first().isLetterOrDigit()
    if (joins) out.append(' ')
    out.append(kept)
}

/** The run, the spaces and the one separator before it, and the parentheses that become empty. */
private fun removalRange(line: String, start: Int, end: Int): IntRange {
    val spacesFrom = skipSpacesBack(line, start)
    val from = skipSeparatorBack(line, spacesFrom, spaced = spacesFrom < start)
    return expandParentheses(line, from, end)
}

private tailrec fun skipSpacesBack(line: String, from: Int): Int =
    if (from > 0 && line[from - 1].isWhitespace()) skipSpacesBack(line, from - 1) else from

private tailrec fun skipSpacesForward(line: String, from: Int): Int =
    if (from < line.length && line[from].isWhitespace()) skipSpacesForward(line, from + 1) else from

private fun skipSeparatorBack(line: String, from: Int, spaced: Boolean): Int {
    val before = from - 1
    val char = line.getOrNull(before)
    val isSeparator = char == ',' || char == ';' ||
        (char == 'y' && spaced && (before == 0 || line[before - 1].isWhitespace()))
    return if (isSeparator) skipSpacesBack(line, before) else from
}

private tailrec fun expandParentheses(line: String, from: Int, end: Int): IntRange {
    val close = skipSpacesForward(line, end)
    val enclosed = from > 0 && line[from - 1] == '(' && close < line.length && line[close] == ')'
    return if (enclosed) {
        expandParentheses(line, skipSpacesBack(line, from - 1), close + 1)
    } else {
        from until end
    }
}
