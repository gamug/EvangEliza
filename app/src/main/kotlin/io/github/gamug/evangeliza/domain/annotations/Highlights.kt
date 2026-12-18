package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ReadingRepository

private const val APPLY = "apply_highlight"
private const val REMOVE = "remove_highlight"

/** Domain layer: the highlight actions (FR-011). */
class Highlights(
    private val repository: HighlightRepository,
    private val reading: ReadingRepository,
    private val writes: AnnotationWrites
) {
    /**
     * Highlights the words of each of [spans], selected in [chapter], with [color]. An invalid span
     * rejects the whole action; all changes are stored, or none.
     */
    suspend fun apply(
        chapter: Chapter,
        spans: List<TextSpan>,
        color: HighlightColor
    ): SaveResult<Unit> {
        if (!isSelectionOf(chapter, spans)) return writes.rejected(APPLY)
        return writes.save(APPLY, fields(chapter, spans)) { at ->
            val input = PlanInput(
                here = chapter.textsByNumber(),
                others = emptyMap(),
                existing = repository.inChapter(chapter.ref),
                now = at
            )
            repository.apply(HighlightPlanner(input).apply(spans, color))
        }
    }

    /**
     * Removes the highlight from the words of each of [spans], selected in [chapter]. A highlight of
     * a note goes whole and the note stays; one of another version loses the selected verses.
     */
    suspend fun remove(chapter: Chapter, spans: List<TextSpan>): SaveResult<Unit> {
        if (!isSelectionOf(chapter, spans)) return writes.rejected(REMOVE)
        return writes.save(REMOVE, fields(chapter, spans)) { at ->
            val existing = repository.inChapter(chapter.ref)
            val input = PlanInput(
                here = chapter.textsByNumber(),
                others = otherTexts(chapter, existing),
                existing = existing,
                now = at
            )
            repository.apply(HighlightPlanner(input).remove(spans))
        }
    }

    private fun isSelectionOf(chapter: Chapter, spans: List<TextSpan>): Boolean =
        spans.isNotEmpty() && spans.all { chapter.fingerprintOf(it) != null }

    private fun fields(chapter: Chapter, spans: List<TextSpan>) = mapOf(
        "spans" to spans.size,
        "verses" to spans.sumOf { it.verseCount },
        "version" to chapter.version.code
    )

    /** The texts, by version and verse number, of the highlights made in other versions. */
    private suspend fun otherTexts(
        chapter: Chapter,
        existing: List<StoredHighlight>
    ): Map<String, Map<Int, String>> = existing
        .filter { it.draft.noteId == null }
        .mapNotNull { highlight ->
            highlight.draft.exact?.versionCode
                ?.takeIf { it != chapter.version.code }
                ?.let { it to highlight.draft.verses }
        }
        .groupBy({ it.first }, { it.second })
        .mapValues { (version, ranges) ->
            val ids = ranges.flatMap { range ->
                range.numbers.map { VerseId(range.first.book, range.first.chapter, it) }
            }.distinct()
            reading.verseTexts(version, ids).mapKeys { it.key.verse }
        }
}
