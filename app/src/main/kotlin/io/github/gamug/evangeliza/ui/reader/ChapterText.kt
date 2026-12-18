package io.github.gamug.evangeliza.ui.reader

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.em
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.annotations.ChapterAnnotations
import io.github.gamug.evangeliza.domain.annotations.TextSpan
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.ui.theme.EvangelizaColors
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.initialStyle
import io.github.gamug.evangeliza.ui.theme.readerBodyStyle
import io.github.gamug.evangeliza.ui.theme.verseNumberStyle
import kotlin.math.ceil
import kotlin.math.max

private val RING_WIDTH = Dp(value = 2f)
private val DOT_RADIUS = Dp(value = 3f)
private val DOT_OFFSET = Dp(value = -12f)
private const val RIBBON_SIZE_EM = 0.8f

// The room a bookmark ribbon takes in the line, as high and wide as 0.8 of the text size.
private val RIBBON_BOX = Placeholder(
    RIBBON_SIZE_EM.em,
    RIBBON_SIZE_EM.em,
    PlaceholderVerticalAlign.TextCenter
)

/** A measured block of the paragraph and where it goes. */
internal class TextBlock(val result: TextLayoutResult, val x: Float, val y: Float) {
    fun lineTop(offset: Int): Float = y + result.getLineTop(result.getLineForOffset(offset))
}

/** A block, with the paragraph offset where its text begins. */
internal class PlacedBlock(val block: TextBlock, val shift: Int) {
    val length: Int get() = block.result.layoutInput.text.length

    fun local(offset: Int): Int = (offset - shift).coerceIn(0, length)
}

/** Where the paragraph was split, and where each verse starts in it. */
internal class TextOffsets(
    val sideEnd: Int,
    val restStart: Int,
    val verseStarts: Map<Int, Int>,
    val spans: List<VerseSpan>
)

/** Where the initial, the lines beside it and the rest of the chapter were placed. */
internal class ChapterTextLayout(
    val geometry: DropCapGeometry?,
    val initial: TextBlock?,
    val side: TextBlock?,
    val rest: TextBlock?,
    val offsets: TextOffsets,
    val height: Float
) {
    /** The last highlight painted, so a still selection is not measured again on every frame. */
    var highlightCache: Pair<TextRange, SelectionHighlight>? = null

    /** The last tapped verses painted, for the same reason. */
    var versesCache: Pair<Set<Int>, List<SelectionHighlight>>? = null

    /** What each highlighted part of the paragraph paints, for the same reason. */
    val markCache = mutableMapOf<PaintRange, SelectionHighlight>()

    fun verseTop(verse: Int): Float? {
        val offset = offsets.verseStarts[verse] ?: return null
        return if (side != null && offset < offsets.sideEnd) {
            side.lineTop(offset)
        } else {
            rest?.lineTop((offset - offsets.restStart).coerceAtLeast(0))
        }
    }
}

/** The layout of a drawn chapter; null until it has been measured. */
class ChapterTextState {
    internal var layout by mutableStateOf<ChapterTextLayout?>(null)

    /** The free selection as paragraph offsets; its start may come after its end. */
    internal var selection by mutableStateOf<TextRange?>(null)

    /** The paragraph drawn now, to turn the selection into words. */
    internal var paragraph: ChapterParagraph? = null

    /** The words and verses of the free selection; null when nothing is selected. */
    internal fun selectedText(): SelectedText? =
        selection?.let { range -> paragraph?.selectedText(range) }

    /** The free selection as a span of [chapter]; null when nothing, or only numbers, is selected. */
    internal fun selectedSpan(chapter: Chapter): TextSpan? =
        selection?.let { range -> paragraph?.textSpanOf(range, chapter) }

    /** True while a finger is dragging the selection or one of its handles. */
    internal var dragging by mutableStateOf(false)

    /** Where the text sits in the box that holds it and the selection handles. */
    internal var origin by mutableStateOf(Offset.Zero)

    /** The centre of the character at [offset], in the coordinates of the drawn text. */
    internal fun positionOf(offset: Int): Offset? = layout?.centerOf(offset)

    /** The top of [verse] in pixels, from the top of the paragraph. */
    fun verseTop(verse: Int): Float? = layout?.verseTop(verse)
}

/**
 * What a chapter text does besides showing the words. With [selectable] false it takes no
 * touch. [selectedVerses] are drawn as the tapped selection, and a tap on a verse calls
 * [onTapVerse] unless a free selection is shown. A long press selects words only with
 * [longPress]. The highlights, ribbons and note dots of [marks] are drawn over the words, and
 * [flash] lights one verse for a moment.
 */
class ChapterTextExtras(
    val selectable: Boolean = true,
    val longPress: Boolean = true,
    val selectedVerses: Set<Int> = emptySet(),
    val onTapVerse: ((Int) -> Unit)? = null,
    val marks: ChapterAnnotations? = null,
    val flash: VerseFlash? = null
)

/** The verses as one paragraph, with the decorative initial when [dropCap] is true. */
@Composable
fun ChapterText(
    verses: List<Verse>,
    dropCap: Boolean,
    modifier: Modifier = Modifier,
    state: ChapterTextState = remember { ChapterTextState() },
    extras: ChapterTextExtras = ChapterTextExtras()
) {
    val colors = EvangelizaTheme.colors
    val size = EvangelizaTheme.reader.size
    val lineHeight = EvangelizaTheme.reader.lineHeight
    val paragraph = rememberParagraph(verses, dropCap, extras.marks)
    SideEffect { state.paragraph = paragraph }
    val decor = rememberDecor(verses, paragraph, extras)
    val spoken = spokenText(paragraph, verses, extras.marks, extras.selectedVerses)
    val bodyStyle = readerBodyStyle(size, lineHeight)
        .copy(color = colors.ink, localeList = LocaleList("es"))
        .withCssLineBox()
    // Measured at its natural height; DropCapGeometry places it in the CSS line box.
    val capStyle = initialStyle(size).copy(
        color = colors.accent,
        lineHeight = TextUnit.Unspecified,
        platformStyle = PlatformTextStyle(includeFontPadding = false)
    )
    val measurer = rememberTextMeasurer()
    val bodyFontPx = with(LocalDensity.current) { size.fontSize.toPx() }
    val initialFontPx = with(LocalDensity.current) { capStyle.fontSize.toPx() }
    val composer = remember(measurer, bodyStyle, capStyle) {
        ParagraphComposer(measurer, bodyStyle, capStyle)
    }

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .onPlaced { state.origin = it.positionInParent() }
            .drawBehind {
                state.layout?.let { drawChapter(it, state.selection, decor, colors) }
            }
            .then(
                if (extras.selectable) {
                    Modifier.selectionGestures(state, extras.longPress, extras.onTapVerse)
                } else {
                    Modifier
                }
            )
            .clearAndSetSemantics { text = AnnotatedString(spoken) }
    ) { _, constraints ->
        val width = constraints.maxWidth
        val initial = paragraph.initial?.let { composer.measureInitial(it) }
        val geometry = initial?.let {
            dropCapGeometry(
                initialWidthPx = it.size.width.toFloat(),
                initialFontPx = initialFontPx,
                bodyFontPx = bodyFontPx,
                lineHeightMultiplier = lineHeight.multiplier,
                maxWidthPx = width.toFloat()
            )
        }
        val result = composer.compose(paragraph, initial, geometry, width)
        state.layout = result
        layout(width, constraints.constrainHeight(ceil(result.height).toInt())) {}
    }
}

/** Measures the blocks of a paragraph the way CSS flows text around a floated initial. */
private class ParagraphComposer(
    private val measurer: TextMeasurer,
    private val bodyStyle: TextStyle,
    private val capStyle: TextStyle
) {
    fun measureInitial(initial: String): TextLayoutResult = measurer.measure(initial, capStyle)

    fun compose(
        paragraph: ChapterParagraph,
        initial: TextLayoutResult?,
        geometry: DropCapGeometry?,
        width: Int
    ): ChapterTextLayout {
        val text = paragraph.text
        var side: TextBlock? = null
        var split = 0
        if (geometry != null && geometry.wrapLines > 0) {
            val sideWidth = (width - geometry.floatW).toInt()
            val narrow = bodyStyle.copy(hyphens = Hyphens.None)
            val whole = measure(text, narrow, sideWidth, ribbonsIn(paragraph, 0, text.length))
            split = whole.getLineEnd(minOf(geometry.wrapLines, whole.lineCount) - 1)
            val beside =
                measure(
                    text.subSequence(0, split),
                    narrow,
                    sideWidth,
                    ribbonsIn(paragraph, 0, split)
                )
            side = TextBlock(beside, geometry.floatW, 0f)
        }
        var restStart = split
        while (restStart < text.length && text[restStart] == ' ') restStart++
        val restTop = max(side?.result?.size?.height?.toFloat() ?: 0f, geometry?.floatH ?: 0f)
        val rest = if (restStart < text.length) {
            val tail = text.subSequence(restStart, text.length)
            val result =
                measure(tail, bodyStyle, width, ribbonsIn(paragraph, restStart, text.length))
            TextBlock(result, 0f, restTop)
        } else {
            null
        }
        return ChapterTextLayout(
            geometry = geometry,
            initial = initial?.let {
                TextBlock(it, 0f, geometry?.initialTop(it.size.height.toFloat()) ?: 0f)
            },
            side = side,
            rest = rest,
            offsets = TextOffsets(split, restStart, paragraph.verseStarts, paragraph.verseSpans),
            height = restTop + (rest?.result?.size?.height ?: 0)
        )
    }

    private fun measure(
        text: AnnotatedString,
        style: TextStyle,
        width: Int,
        placeholders: List<AnnotatedString.Range<Placeholder>>
    ): TextLayoutResult = measurer.measure(
        text,
        style,
        placeholders = placeholders,
        constraints = Constraints(maxWidth = width)
    )

    // The ribbon marks between [from] and [until], at their offsets in that part of the text.
    private fun ribbonsIn(
        paragraph: ChapterParagraph,
        from: Int,
        until: Int
    ): List<AnnotatedString.Range<Placeholder>> = paragraph.ribbons
        .filter { it >= from && it < until }
        .map { AnnotatedString.Range(RIBBON_BOX, it - from, it - from + 1) }
}

// The paragraph of [verses]; a bookmarked verse of [marks] has a ribbon mark after its number.
@Composable
private fun rememberParagraph(
    verses: List<Verse>,
    dropCap: Boolean,
    marks: ChapterAnnotations?
): ChapterParagraph {
    val labels = verses.map { stringResource(R.string.reader_verse_a11y, it.id.verse) }
    val accent = EvangelizaTheme.colors.accent
    val size = EvangelizaTheme.reader.size
    val numberStyle = verseNumberStyle(size).toSpanStyle().copy(color = accent)
    val bookmarked = remember(marks) {
        marks?.verses?.filterValues { it.bookmarked }?.keys.orEmpty()
    }
    return remember(verses, dropCap, numberStyle, labels, bookmarked) {
        val byNumber = verses.map { it.id.verse }.zip(labels).toMap()
        buildChapterParagraph(verses, dropCap, numberStyle, bookmarked) { byNumber.getValue(it) }
    }
}

/** What a chapter draws besides its words and the free selection. */
private class Decor(
    val selected: Set<Int>,
    val marked: Set<Int>,
    val fade: MarkFade,
    val noteDots: Set<Int>,
    val ribbon: Painter,
    val flash: VerseFlash?
)

@Composable
private fun rememberDecor(
    verses: List<Verse>,
    paragraph: ChapterParagraph,
    extras: ChapterTextExtras
): Decor {
    val marks = extras.marks
    val paints = remember(paragraph, marks) { paragraph.markPaints(marks) }
    val fade = rememberMarkFade(verses, paints)
    val marked = remember(marks) {
        marks?.verses?.filterValues { it.highlights.isNotEmpty() }?.keys.orEmpty()
    }
    val dots = remember(marks) { noteDotVerses(marks) }
    val ribbon = painterResource(R.drawable.ic_bookmark_filled)
    return Decor(extras.selectedVerses, marked, fade, dots, ribbon, extras.flash)
}

// Highlights go under the selection and the words; ribbons and note dots go over the words.
private fun DrawScope.drawChapter(
    layout: ChapterTextLayout,
    selection: TextRange?,
    decor: Decor,
    colors: EvangelizaColors
) {
    drawMarks(layout, decor.fade, colors)
    if (selection != null && !selection.collapsed) {
        drawHighlight(layout.highlight(selection), colors.selection)
    }
    if (decor.selected.isNotEmpty()) {
        val paint = VerseSelectionPaint(colors.selection, colors.accent, RING_WIDTH.toPx())
        drawVerseSelection(layout, decor.selected, paint, decor.marked)
    }
    decor.flash?.let { drawFlash(layout, it, colors) }
    listOfNotNull(layout.initial, layout.side, layout.rest).forEach {
        drawText(it.result, topLeft = Offset(it.x, it.y))
    }
    drawRibbons(layout, decor.ribbon, colors.accent)
    drawNoteDots(layout, decor.noteDots, colors.accent, DOT_RADIUS.toPx(), DOT_OFFSET.toPx())
}

// The CSS line box: half the leading above and below every line, including the first and last.
private fun TextStyle.withCssLineBox(): TextStyle = copy(
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None
    ),
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)
