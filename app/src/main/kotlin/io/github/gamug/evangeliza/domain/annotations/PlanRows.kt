package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId

/** The stored highlights of a chapter while a [HighlightPlanner] changes them. */
internal class PlanRows(private val input: PlanInput) {
    val rows: MutableList<StoredHighlight> = input.existing.toMutableList()

    /** The characters of [draft] in [version]; null when made elsewhere or its words changed. */
    fun runIn(draft: HighlightDraft, version: String): TextRun? {
        val exact = draft.exact?.takeIf { it.versionCode == version } ?: return null
        val unchanged = TextFingerprint.of(input.here, exact.start, exact.end) == exact.textHash
        return if (unchanged) canonical(TextRun(exact.start, exact.end), input.here) else null
    }

    /** As [runIn], for highlights that no note created. */
    fun ownRun(draft: HighlightDraft, version: String): TextRun? =
        if (draft.noteId == null) runIn(draft, version) else null

    /**
     * Whether a selection reaches the highlight [draft] of a note: by character where its words are
     * those of [version], by verse otherwise.
     */
    fun hitsNote(
        draft: HighlightDraft,
        version: String,
        target: TextRun,
        verses: VerseRange
    ): Boolean {
        val run = runIn(draft, version)
        return if (run != null) overlaps(run, target) else draft.verses.intersects(verses)
    }

    /** [draft] moved to [run] in [version]; null when the run holds no text. */
    fun redraft(draft: HighlightDraft, version: String, run: TextRun): HighlightDraft? {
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

    /** A new row has a temporary negative id until the changes are computed. */
    fun add(draft: HighlightDraft, stamps: Stamps) {
        val id = minOf(0L, rows.minOfOrNull { it.id } ?: 0L) - 1
        rows.add(StoredHighlight(id, draft, stamps))
    }

    /** Cuts the characters of [cut] out of the own highlights of [version]. */
    fun cutOwn(version: String, cut: TextRun) {
        rows.toList().forEach { highlight ->
            val run = ownRun(highlight.draft, version)?.takeIf { overlaps(it, cut) }
                ?: return@forEach
            val (left, right) = charRemainders(run, cut)
            replace(
                highlight,
                left?.let { redraft(highlight.draft, version, it) },
                right?.let { redraft(highlight.draft, version, it) }
            )
        }
    }

    /** Takes the verses [removed] out of [highlight]; [version] is the open one. */
    fun cutVerses(highlight: StoredHighlight, version: String, removed: IntRange) {
        val made = highlight.draft.exact?.versionCode
        val texts = if (made == version) input.here else input.others[made].orEmpty()
        val (left, right) = verseRemainders(highlight.draft, removed, texts)
        replace(highlight, left, right)
    }

    fun changes(): HighlightChanges {
        val kept = rows.associateBy { it.id }
        return HighlightChanges(
            deleteIds = input.existing.map { it.id }.filterNot { it in kept }.toSet(),
            updates = input.existing.mapNotNull { old -> kept[old.id]?.takeIf { it != old } },
            inserts = rows.filter { it.id < 0 }.map { it.copy(id = 0) }
        )
    }

    // The left side keeps the row; the right one is a new row with the same times.
    private fun replace(highlight: StoredHighlight, left: HighlightDraft?, right: HighlightDraft?) {
        if (left == null) {
            rows.remove(highlight)
        } else {
            rows[rows.indexOf(highlight)] = highlight.copy(draft = left)
        }
        right?.let { add(it, highlight.stamps) }
    }
}
