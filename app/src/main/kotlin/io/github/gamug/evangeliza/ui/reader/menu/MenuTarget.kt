package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.annotations.TextPoint
import io.github.gamug.evangeliza.domain.annotations.TextSpan
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.passageReference
import io.github.gamug.evangeliza.ui.reader.SelectedText

/** What the verse menu acts on: tapped whole verses, or the exact words of a free selection. */
internal sealed interface MenuTarget {
    val first: Int
    val last: Int

    /** The verses touched, ascending. */
    val verses: List<Int>

    /** The contiguous runs of [verses], ascending. */
    val runs: List<IntRange>
    val isContiguous: Boolean get() = runs.size == 1

    /** Tapped verses; never empty. */
    data class Verses(val numbers: Set<Int>) : MenuTarget {
        override val verses: List<Int> = numbers.sorted()
        override val first: Int get() = verses.first()
        override val last: Int get() = verses.last()
        override val runs: List<IntRange> = runsOf(numbers)
    }

    /** The words [span] of a free selection; [picked] has the text to copy. */
    data class Words(val span: TextSpan, val picked: SelectedText) : MenuTarget {
        override val first: Int get() = picked.firstVerse
        override val last: Int get() = picked.lastVerse
        override val verses: List<Int> get() = (first..last).toList()
        override val runs: List<IntRange> get() = listOf(first..last)
    }
}

/** Groups [numbers] into ascending runs of consecutive verses. */
internal fun runsOf(numbers: Collection<Int>): List<IntRange> {
    val runs = mutableListOf<IntRange>()
    numbers.toSortedSet().forEach { number ->
        val previous = runs.lastOrNull()
        if (previous != null && previous.last + 1 == number) {
            runs[runs.lastIndex] = previous.first..number
        } else {
            runs += number..number
        }
    }
    return runs
}

/** The reference of the target, such as "Libro 2:1, 3-4". */
internal fun MenuTarget.reference(chapter: Chapter): String =
    passageReference(chapter.book.name, chapter.number, runs)

/** What Preguntar a la IA puts in the field of Charlar: "Juan 3:16 ", ready for the question. */
internal fun MenuTarget.askField(chapter: Chapter): String = "${reference(chapter)} "

/**
 * Whole-verse spans, one per run, from the start of its first verse to the end of its last one;
 * a Words target gives its own span. Verses with no text are left out.
 */
internal fun MenuTarget.spans(chapter: Chapter): List<TextSpan> = when (this) {
    is MenuTarget.Words -> listOf(span)

    is MenuTarget.Verses -> {
        val texts = chapter.verses.associate { it.id.verse to it.text }
        val ref = ChapterRef(chapter.book.number, chapter.number)
        runs.mapNotNull { run ->
            val filled = run.filter { !texts[it].isNullOrEmpty() }
            filled.firstOrNull()?.let { from ->
                val to = filled.last()
                TextSpan(
                    chapter.version.code,
                    ref,
                    TextPoint(from, 0),
                    TextPoint(to, texts.getValue(to).length)
                )
            }
        }
    }
}

/** The one span a note covers; null when the target is not contiguous. */
internal fun MenuTarget.noteSpan(chapter: Chapter): TextSpan? =
    if (isContiguous) spans(chapter).singleOrNull() else null

/** The ids of the verses of the target in [chapter], ascending. */
internal fun MenuTarget.verseIds(chapter: Chapter): List<VerseId> =
    verses.map { VerseId(chapter.book.number, chapter.number, it) }
