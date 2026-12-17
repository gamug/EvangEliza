package io.github.gamug.evangeliza.ui.reader

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.constrainHeight
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.ReaderFontSize
import io.github.gamug.evangeliza.ui.theme.ReaderLineHeight
import io.github.gamug.evangeliza.ui.theme.initialStyle
import io.github.gamug.evangeliza.ui.theme.readerBodyStyle
import io.github.gamug.evangeliza.ui.theme.verseNumberStyle
import kotlin.math.ceil
import kotlin.math.max

/** A measured block of the paragraph and where it goes. */
internal class TextBlock(val result: TextLayoutResult, val x: Float, val y: Float) {
    fun lineTop(offset: Int): Float = y + result.getLineTop(result.getLineForOffset(offset))
}

/** Where the paragraph was split, and where each verse starts in it. */
internal class TextOffsets(val sideEnd: Int, val restStart: Int, val verseStarts: Map<Int, Int>)

/** Where the initial, the lines beside it and the rest of the chapter were placed. */
internal class ChapterTextLayout(
    val geometry: DropCapGeometry?,
    val initial: TextBlock?,
    val side: TextBlock?,
    val rest: TextBlock?,
    private val offsets: TextOffsets,
    val height: Float
) {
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

    /** The top of [verse] in pixels, from the top of the paragraph. */
    fun verseTop(verse: Int): Float? = layout?.verseTop(verse)
}

/** The verses as one paragraph, with the decorative initial when [dropCap] is true. */
@Composable
fun ChapterText(
    verses: List<Verse>,
    dropCap: Boolean,
    modifier: Modifier = Modifier,
    state: ChapterTextState = remember { ChapterTextState() }
) {
    val colors = EvangelizaTheme.colors
    val size = ReaderFontSize.Default
    val lineHeight = ReaderLineHeight.Default
    val labels = verses.map { stringResource(R.string.reader_verse_a11y, it.id.verse) }
    val numberStyle = verseNumberStyle(size).toSpanStyle().copy(color = colors.accent)
    val paragraph = remember(verses, dropCap, numberStyle, labels) {
        val byNumber = verses.map { it.id.verse }.zip(labels).toMap()
        buildChapterParagraph(verses, dropCap, numberStyle) { byNumber.getValue(it) }
    }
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
    val composer = ParagraphComposer(measurer, bodyStyle, capStyle)

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { state.layout?.let { drawChapter(it) } }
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
            offsets = TextOffsets(split, restStart, paragraph.verseStarts),
            height = restTop + (rest?.result?.size?.height ?: 0)
        )
    }

    private fun measure(text: AnnotatedString, style: TextStyle, width: Int): TextLayoutResult =
        measurer.measure(text, style, constraints = Constraints(maxWidth = width))
}

private fun DrawScope.drawChapter(layout: ChapterTextLayout) {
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
