package io.github.gamug.evangeliza.ui.reader

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.annotations.ChapterAnnotations
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.reading.Verse

/** One highlight piece as a part of the paragraph, with its color. */
internal data class PaintedMark(val range: PaintRange, val color: HighlightColor)

/** Every highlight piece of [marks] as paragraph ranges, verse by verse, in paint order. */
internal fun ChapterParagraph.markPaints(marks: ChapterAnnotations?): List<PaintedMark> =
    if (marks == null) {
        emptyList()
    } else {
        verseSpans.flatMap { span ->
            marks.of(span.verse).highlights.mapNotNull { piece ->
                paintRangeOf(span.verse, piece.start, piece.end)?.let {
                    PaintedMark(it, piece.color)
                }
            }
        }
    }

/** What a change of highlights draws: [kept] stay, [added] fade in and [removed] fade out. */
internal data class FadePlan(
    val kept: List<PaintedMark>,
    val added: List<PaintedMark>,
    val removed: List<PaintedMark>
)

internal fun fadePlan(old: List<PaintedMark>, new: List<PaintedMark>): FadePlan {
    val before = old.toSet()
    val after = new.toSet()
    return FadePlan(
        kept = new.filter { it in before },
        added = new.filter { it !in before },
        removed = old.filter { it !in after }
    )
}

/** The first verse of each note present in the chapter, where the margin dot goes. */
internal fun noteDotVerses(marks: ChapterAnnotations?): Set<Int> =
    marks?.notes?.map { it.verses.first.verse }?.toSet().orEmpty()

/** The words TalkBack adds to a verse. */
internal class SpokenWords(
    val label: (Int) -> String,
    val highlighted: (HighlightColor) -> String,
    val bookmarked: String,
    val note: String,
    val selected: String
)

/**
 * What TalkBack reads: "<label> <text>" per verse, then, in this order, the color of the top
 * highlight piece, "bookmarked", "with a note" and "selected", each only when it applies.
 */
internal fun spokenChapter(
    verses: List<Verse>,
    marks: ChapterAnnotations?,
    selected: Set<Int>,
    words: SpokenWords
): String = verses.joinToString(" ") { verse ->
    val number = verse.id.verse
    val of = marks?.of(number)
    val extras = listOfNotNull(
        of?.highlights?.lastOrNull()?.let { words.highlighted(it.color) },
        words.bookmarked.takeIf { of?.bookmarked == true },
        words.note.takeIf { of?.noteIds?.isNotEmpty() == true },
        words.selected.takeIf { number in selected }
    )
    (listOf("${words.label(number)} ${verse.text}") + extras).joinToString(" ")
}

private const val FADE_MILLIS = 200

/** True unless the system turned animations off. */
@Composable
internal fun animationsOn(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
}

/** The highlights to draw now: [plan] says which fade in or out, and [progress] runs 0 to 1. */
internal class MarkFade(val plan: FadePlan, val progress: () -> Float)

/**
 * Follows [paints] with a fade of 200 ms, or at once when animations are off. A new [key], such
 * as another chapter, starts over without a fade.
 */
@Composable
internal fun rememberMarkFade(key: Any, paints: List<PaintedMark>): MarkFade {
    val animated = animationsOn()
    val progress = remember(key) { Animatable(1f) }
    var settled by remember(key) { mutableStateOf(paints) }
    var plan by remember(key) { mutableStateOf(FadePlan(paints, emptyList(), emptyList())) }
    LaunchedEffect(key, paints) {
        if (paints != settled) {
            plan = fadePlan(settled, paints)
            settled = paints
            if (animated) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(FADE_MILLIS))
            }
            plan = FadePlan(paints, emptyList(), emptyList())
        }
    }
    return remember(plan) { MarkFade(plan) { progress.value } }
}

/** What TalkBack reads for the chapter: plain until there are marks or a selection to tell. */
@Composable
internal fun spokenText(
    paragraph: ChapterParagraph,
    verses: List<Verse>,
    marks: ChapterAnnotations?,
    selected: Set<Int>
): String {
    val resources = LocalResources.current
    return remember(paragraph, verses, marks, selected, resources) {
        if (marks == null && selected.isEmpty()) {
            paragraph.accessibleText
        } else {
            spokenChapter(
                verses,
                marks,
                selected,
                SpokenWords(
                    label = { resources.getString(R.string.reader_verse_a11y, it) },
                    highlighted = { color ->
                        val name = resources.getString(color.inlineRes)
                        resources.getString(R.string.verse_a11y_highlighted, name)
                    },
                    bookmarked = resources.getString(R.string.verse_a11y_bookmarked),
                    note = resources.getString(R.string.verse_a11y_note),
                    selected = resources.getString(R.string.verse_a11y_selected)
                )
            )
        }
    }
}
