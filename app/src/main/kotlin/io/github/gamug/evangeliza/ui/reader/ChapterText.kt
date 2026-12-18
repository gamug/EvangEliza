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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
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
import io.github.gamug.evangeliza.R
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

/** A measured block of the paragraph and where it goes. */
internal class TextBlock(val result: TextLayoutResult, val x: Float, val y: Float) {
    fun lineTop(offset: Int): Float = y + result.getLineTop(result.getLineForOffset(offset))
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
 * [longPress].
 */
class ChapterTextExtras(
    val selectable: Boolean = true,
    val longPress: Boolean = true,
    val selectedVerses: Set<Int> = emptySet(),
    val onTapVerse: ((Int) -> Unit)? = null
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
    val labels = verses.map { stringResource(R.string.reader_verse_a11y, it.id.verse) }
    val numberStyle = verseNumberStyle(size).toSpanStyle().copy(color = colors.accent)
    val paragraph = remember(verses, dropCap, numberStyle, labels) {
        val byNumber = verses.map { it.id.verse }.zip(labels).toMap()
        buildChapterParagraph(verses, dropCap, numberStyle) { byNumber.getValue(it) }
    }
    SideEffect { state.paragraph = paragraph }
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
                state.layout?.let {
                    drawChapter(it, state.selection, extras.selectedVerses, colors)
                }
            }
            .then(
                if (extras.selectable) {
                    Modifier.selectionGestures(state, extras.longPress, extras.onTapVerse)
                } else {
                    Modifier
                }
            )
            .clearAndSetSemantics { text = AnnotatedString(paragraph.accessibleText) }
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
            val whole = measure(text, narrow, sideWidth)
            split = whole.getLineEnd(minOf(geometry.wrapLines, whole.lineCount) - 1)
            val beside = measure(text.subSequence(0, split), narrow, sideWidth)
            side = TextBlock(beside, geometry.floatW, 0f)
        }
        var restStart = split
        while (restStart < text.length && text[restStart] == ' ') restStart++
        val restTop = max(side?.result?.size?.height?.toFloat() ?: 0f, geometry?.floatH ?: 0f)
        val rest = if (restStart < text.length) {
            val result = measure(text.subSequence(restStart, text.length), bodyStyle, width)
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

    private fun measure(text: AnnotatedString, style: TextStyle, width: Int): TextLayoutResult =
        measurer.measure(text, style, constraints = Constraints(maxWidth = width))
}

private fun DrawScope.drawChapter(
    layout: ChapterTextLayout,
    selection: TextRange?,
    selectedVerses: Set<Int>,
    colors: EvangelizaColors
) {
    if (selection != null && !selection.collapsed) {
        drawHighlight(layout.highlight(selection), colors.selection)
    }
    if (selectedVerses.isNotEmpty()) {
        drawVerseSelection(
            layout.verseHighlights(selectedVerses),
            fill = colors.selection,
            ring = colors.accent,
            ringWidth = RING_WIDTH.toPx()
        )
    }
    listOfNotNull(layout.initial, layout.side, layout.rest).forEach {
        drawText(it.result, topLeft = Offset(it.x, it.y))
    }
}

// The CSS line box: half the leading above and below every line, including the first and last.
private fun TextStyle.withCssLineBox(): TextStyle = copy(
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.None
    ),
    platformStyle = PlatformTextStyle(includeFontPadding = false)
)
