package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId

/**
 * Domain layer: turns a highlight action into writes (adr-017). A highlight is "own" when it was
 * made in the open version, its words are unchanged and no note created it; own highlights never
 * overlap each other. A highlight of a note is never cut, only recolored or removed whole. A new
 * color leaves highlights of other versions as they are.
 */
class HighlightPlanner(private val input: PlanInput) {
    /** Highlights each of [spans], in order, with [color]. */
    fun apply(spans: List<TextSpan>, color: HighlightColor): HighlightChanges {
        val plan = PlanRows(input)
        spans.forEach { paint(plan, it, color) }
        return plan.changes()
    }

    /**
     * Removes the highlight from each of [spans], in order. Own highlights are cut at the words; a
     * highlight of a note goes whole; any other one loses the selected verses.
     */
    fun remove(spans: List<TextSpan>): HighlightChanges {
        val plan = PlanRows(input)
        spans.forEach { erase(plan, it) }
        return plan.changes()
    }

    private fun paint(plan: PlanRows, span: TextSpan, color: HighlightColor) {
        val target = canonical(TextRun(span.start, span.end), input.here)
        val draft = HighlightDraft(span.verses, exact = null, color = color, noteId = null)
        val wanted = plan.redraft(draft, span.versionCode, target) ?: return
        recolorNotes(plan, span.versionCode, wanted)
        val merged = takeSameColor(plan, span.versionCode, target, color)
        plan.cutOwn(span.versionCode, merged)
        val stamps = Stamps(input.now, input.now)
        plan.redraft(draft, span.versionCode, merged)?.let { plan.add(it, stamps) }
    }

    private fun erase(plan: PlanRows, span: TextSpan) {
        val version = span.versionCode
        val target = canonical(TextRun(span.start, span.end), input.here)
        if (target.isEmpty) return
        val last = asStoredEnd(target.end, input.here).verse
        val verses = VerseRange(
            VerseId(span.ref.book, span.ref.chapter, target.start.verse),
            VerseId(span.ref.book, span.ref.chapter, last)
        )
        plan.rows.toList().forEach { highlight ->
            val draft = highlight.draft
            if (draft.noteId != null) {
                if (plan.hitsNote(draft, version, target, verses)) plan.rows.remove(highlight)
            } else if (plan.ownRun(draft, version) == null && draft.verses.intersects(verses)) {
                plan.cutVerses(highlight, version, verses.numbers)
            }
        }
        plan.cutOwn(version, target)
    }

    /** [wanted] is the draft of the selection itself. */
    private fun recolorNotes(plan: PlanRows, version: String, wanted: HighlightDraft) {
        val target = plan.runIn(wanted, version) ?: return
        plan.rows.replaceAll { highlight ->
            val draft = highlight.draft
            if (draft.noteId != null && plan.hitsNote(draft, version, target, wanted.verses)) {
                highlight.copy(
                    draft = draft.copy(color = wanted.color),
                    stamps = highlight.stamps.copy(updatedAt = input.now)
                )
            } else {
                highlight
            }
        }
    }

    /** Removes the own highlights of [color] that join [target] and returns the joined run. */
    private fun takeSameColor(
        plan: PlanRows,
        version: String,
        target: TextRun,
        color: HighlightColor
    ): TextRun {
        var merged = target
        do {
            val joined = plan.rows.firstOrNull { highlight ->
                highlight.draft.color == color &&
                    plan.ownRun(highlight.draft, version)?.let { touches(it, merged) } == true
            }
            if (joined != null) {
                plan.ownRun(joined.draft, version)?.let { merged = union(merged, it) }
                plan.rows.remove(joined)
            }
        } while (joined != null)
        return merged
    }
}
