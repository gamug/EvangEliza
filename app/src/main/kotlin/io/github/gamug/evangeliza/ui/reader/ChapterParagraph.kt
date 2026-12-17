package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import io.github.gamug.evangeliza.domain.reading.Verse

// A narrow no-break space separates a verse number from its word and keeps them on one line.
internal const val NUMBER_GAP = '\u202F'

/** A chapter as one paragraph. */
data class ChapterParagraph(
    /** The first letter of the chapter, drawn apart from [text]; null without a drop cap. */
    val initial: String?,
    val text: AnnotatedString,
    /** Verse number to the offset of its number in [text]. */
    val verseStarts: Map<Int, Int>,
    /** What TalkBack reads: every verse with its number and its whole first word. */
    val accessibleText: String
)

/** Joins [verses] into one paragraph; with [dropCap] the first letter is cut out of verse 1. */
fun buildChapterParagraph(
    verses: List<Verse>,
    dropCap: Boolean,
    numberStyle: SpanStyle,
    verseLabel: (Int) -> String
): ChapterParagraph {
    val initial = if (dropCap) verses.firstOrNull()?.text?.take(1)?.ifEmpty { null } else null
    val starts = mutableMapOf<Int, Int>()
    val text = buildAnnotatedString {
        verses.forEachIndexed { index, verse ->
            starts[verse.id.verse] = length
            withStyle(numberStyle) { append(verse.id.verse.toString()) }
            append(NUMBER_GAP)
            append(if (index == 0 && initial != null) verse.text.drop(1) else verse.text)
            append(' ')
        }
    }
    val accessibleText = verses.joinToString(" ") { "${verseLabel(it.id.verse)} ${it.text}" }
    return ChapterParagraph(initial, text, starts, accessibleText)
}
