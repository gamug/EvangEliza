package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId

/**
 * Domain layer: turns a highlight action into writes (adr-017). A highlight is "own" when it was
 * made in the open version, its words are unchanged and no note created it; own highlights never
 * overlap each other. A highlight of a note is never cut, only recolored. Highlights of other
 * versions are left as they are.
 */
class HighlightPlanner(private val input: PlanInput) {
    /** Highlights each of [spans], in order, with [color]. */
    fun apply(spans: List<TextSpan>, color: HighlightColor): HighlightChanges {
        val working = input.existing.toMutableList()
        spans.forEach { paint(working, it, color) }
        return changes(working)
    }

    private fun paint(
        working: MutableList<StoredHighlight>,
        span: TextSpan,
        color: HighlightColor
    ) {
        val target = canonical(TextRun(span.start, span.end), input.here)
        val draft = HighlightDraft(span.verses, exact = null, color = color, noteId = null)
        val wanted = redraft(draft, span.versionCode, target) ?: return
        recolorNotes(working, span.versionCode, wanted)
        val merged = takeSameColor(working, span.versionCode, target, color)
        cutOtherColors(working, span.versionCode, merged)
        val stamps = Stamps(input.now, input.now)
        redraft(draft, span.versionCode, merged)?.let { add(working, it, stamps) }
    }

    /** [wanted] is the draft of the selection itself. */
    private fun recolorNotes(
        working: MutableList<StoredHighlight>,
        version: String,
        wanted: HighlightDraft
    ) {
        val target = runIn(wanted, version)
        working.replaceAll { highlight ->
            val run = runIn(highlight.draft, version)
            val hit = highlight.draft.noteId != null &&
                if (run != null && target != null) {
                    overlaps(run, target)
                } else {
                    highlight.draft.verses.intersects(wanted.verses)
                }
            if (hit) {
                highlight.copy(
                    draft = highlight.draft.copy(color = wanted.color),
                    stamps = highlight.stamps.copy(updatedAt = input.now)
                )
            } else {
                highlight
            }
        }
    }

    /** Removes the own highlights of [color] that join [target] and returns the joined run. */
    private fun takeSameColor(
        working: MutableList<StoredHighlight>,
        version: String,
        target: TextRun,
        color: HighlightColor
    ): TextRun {
        var merged = target
        do {
            val joined = working.firstOrNull { highlight ->
                highlight.draft.color == color &&
                    ownRun(highlight.draft, version)?.let { touches(it, merged) } == true
            }
            if (joined != null) {
                ownRun(joined.draft, version)?.let { merged = union(merged, it) }
                working.remove(joined)
            }
        } while (joined != null)
        return merged
    }

    private fun cutOtherColors(
        working: MutableList<StoredHighlight>,
        version: String,
        cut: TextRun
    ) {
        working.toList().forEach { highlight ->
            val run = ownRun(highlight.draft, version)?.takeIf { overlaps(it, cut) }
                ?: return@forEach
            val (left, right) = charRemainders(run, cut)
            val kept = left?.let { redraft(highlight.draft, version, it) }
            if (kept == null) {
                working.remove(highlight)
            } else {
                working[working.indexOf(highlight)] = highlight.copy(draft = kept)
            }
            right?.let { redraft(highlight.draft, version, it) }
                ?.let { add(working, it, highlight.stamps) }
        }
    }

    /** The characters of [draft] in [version]; null when made elsewhere or its words changed. */
    private fun runIn(draft: HighlightDraft, version: String): TextRun? {
        val exact = draft.exact?.takeIf { it.versionCode == version } ?: return null
        val unchanged = TextFingerprint.of(input.here, exact.start, exact.end) == exact.textHash
        return if (unchanged) canonical(TextRun(exact.start, exact.end), input.here) else null
    }

    private fun ownRun(draft: HighlightDraft, version: String): TextRun? =
        if (draft.noteId == null) runIn(draft, version) else null

    /** [draft] moved to [run] in [version]; null when the run holds no text. */
    private fun redraft(draft: HighlightDraft, version: String, run: TextRun): HighlightDraft? {
        if (run.isEmpty) return null
        val end = asStoredEnd(run.end, input.here)
        return TextFingerprint.of(input.here, run.start, end)?.let { hash ->
            val chapter = draft.verses.first
            draft.copy(
                verses = VerseRange(
                    VerseId(chapter.book, chapter.chapter, run.start.verse),
                    VerseId(chapter.book, chapter.chapter, end.verse)
                ),
                exact = ExactWords(version, run.start, end, hash)
            )
        }
    }

    // A new row has a temporary negative id until the changes are computed.
    private fun add(working: MutableList<StoredHighlight>, draft: HighlightDraft, stamps: Stamps) {
        val id = minOf(0L, working.minOfOrNull { it.id } ?: 0L) - 1
        working.add(StoredHighlight(id, draft, stamps))
    }

    private fun changes(working: List<StoredHighlight>): HighlightChanges {
        val kept = working.associateBy { it.id }
        return HighlightChanges(
            deleteIds = input.existing.map { it.id }.filterNot { it in kept }.toSet(),
            updates = input.existing.mapNotNull { old -> kept[old.id]?.takeIf { it != old } },
            inserts = working.filter { it.id < 0 }.map { it.copy(id = 0) }
        )
    }
}
