package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.reading.Chapter

private const val APPLY = "apply_highlight"

/** Domain layer: the highlight actions (FR-011). */
class Highlights(
    private val repository: HighlightRepository,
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
        if (spans.isEmpty() || spans.any { chapter.fingerprintOf(it) == null }) {
            return writes.rejected(APPLY)
        }
        val fields = mapOf(
            "spans" to spans.size,
            "verses" to spans.sumOf { it.verseCount },
            "version" to chapter.version.code
        )
        return writes.save(APPLY, fields) { at ->
            val input = PlanInput(
                here = chapter.textsByNumber(),
                others = emptyMap(),
                existing = repository.inChapter(chapter.ref),
                now = at
            )
            repository.apply(HighlightPlanner(input).apply(spans, color))
        }
    }
}
