package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import io.github.gamug.evangeliza.domain.reading.Verse

// A narrow no-break space separates a verse number from its word and keeps them on one line.
internal const val NUMBER_GAP = '\u202F'

// A bookmarked verse holds this mark after its number; a placeholder in its place draws the ribbon.
internal const val RIBBON_MARK = '\uFFFC'

// Opening marks stay with the first letter, as CSS ::first-letter does.
private const val OPENING_MARKS = "¡¿«“‘\"'("

/** A chapter as one paragraph. */
data class ChapterParagraph(
    /** The first letter of the chapter, drawn apart from [text]; null without a drop cap. */
    val initial: String?,
    val text: AnnotatedString,
    /** Verse number to the offset of its number in [text]. */
    val verseStarts: Map<Int, Int>,
    /** Where each verse sits in [text], in verse order. */
    val verseSpans: List<VerseSpan>,
    /** What TalkBack reads: every verse with its number and its whole first word. */
    val accessibleText: String,
    /** The offsets in [text] of the ribbon marks, one per bookmarked verse, in verse order. */
    val ribbons: List<Int> = emptyList()
)

/**
 * Offsets of one verse in the paragraph text: its number starts at [numberStart], its words at
 * [textStart], and [end] is where the words stop, before the space that separates verses.
 */
data class VerseSpan(val verse: Int, val numberStart: Int, val textStart: Int, val end: Int)

/**
 * Joins [verses] into one paragraph; with [dropCap] the first letter is cut out of verse 1. A verse
 * in [bookmarked] gets a ribbon mark after its number; every other offset stays relative to the
 * [VerseSpan] of its verse.
 */
fun buildChapterParagraph(
    verses: List<Verse>,
    dropCap: Boolean,
    numberStyle: SpanStyle,
    bookmarked: Set<Int> = emptySet(),
    verseLabel: (Int) -> String
): ChapterParagraph {
    val initial = if (dropCap) verses.firstOrNull()?.let { dropCapOf(it.text) } else null
    val starts = mutableMapOf<Int, Int>()
    val spans = mutableListOf<VerseSpan>()
    val ribbons = mutableListOf<Int>()
    val text = buildAnnotatedString {
        verses.forEachIndexed { index, verse ->
            val numberStart = length
            starts[verse.id.verse] = numberStart
            withStyle(numberStyle) { append(verse.id.verse.toString()) }
            if (verse.id.verse in bookmarked) {
                ribbons += length
                append(RIBBON_MARK)
            }
            append(NUMBER_GAP)
            val textStart = length
            val cut = if (index == 0) initial?.length ?: 0 else 0
            append(verse.text.drop(cut))
            spans += VerseSpan(verse.id.verse, numberStart, textStart, length)
            append(' ')
        }
    }
    val accessibleText = verses.joinToString(" ") { "${verseLabel(it.id.verse)} ${it.text}" }
    return ChapterParagraph(initial, text, starts, spans, accessibleText, ribbons)
}

// Null when the verse does not open with a word, such as a title marked with "<".
private fun dropCapOf(text: String): String? {
    val letter = text.indexOfFirst { it !in OPENING_MARKS }
    return if (letter >= 0 && text[letter].isLetter()) text.substring(0, letter + 1) else null
}
