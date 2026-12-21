package io.github.gamug.evangeliza.ui.picker

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.core.bible.Testament
import io.github.gamug.evangeliza.domain.reading.BookInfo
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

internal const val PICKER_GRID_TAG = "picker_grid"

// Sizes of the mockup (docs/design/picker.html).
private val TARGET = Dp(value = 48f)
private val BORDER = Dp(value = 1f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private val SPACE_XL = Dp(value = 24f)
private val BOOK_CELL = Dp(value = 96f)
private val NUMBER_CELL = Dp(value = 56f)

@Composable
internal fun BookGrid(state: PickerUiState, grid: LazyGridState, onBook: (BookInfo) -> Unit) {
    val byTestament = state.books.groupBy { it.testament }
    val note = stringResource(R.string.picker_nt_only, state.versionName)
    val old = stringResource(R.string.picker_ot)
    val new = stringResource(R.string.picker_nt)
    Grid(BOOK_CELL, grid) {
        if (state.ntOnlyNote) fullRow("note") { Note(note) }
        section(old, byTestament[Testament.OLD].orEmpty(), state.currentBook, onBook)
        section(new, byTestament[Testament.NEW].orEmpty(), state.currentBook, onBook)
    }
}

@Composable
internal fun ChapterGrid(book: BookInfo, chapterCount: Int, onChapter: (Int) -> Unit) {
    val count = pluralStringResource(
        R.plurals.picker_chapter_count,
        chapterCount,
        book.name,
        chapterCount
    )
    val name = stringResource(R.string.reader_chapters)
    val labels = (1..chapterCount).map { stringResource(R.string.picker_chapter_n, it) }
    Grid(NUMBER_CELL, rememberLazyGridState(), name) {
        fullRow("note") { Note(count) }
        numbers(labels, onChapter)
    }
}

@Composable
internal fun VerseGrid(step: PickerStep.Verses, onVerse: (Int?) -> Unit) {
    val whole = stringResource(R.string.picker_read_whole, "${step.book.name} ${step.chapter}")
    val optional = stringResource(R.string.picker_verse_optional)
    val name = stringResource(R.string.picker_verses)
    val labels = (1..step.verseCount).map { stringResource(R.string.picker_verse_n, it) }
    Grid(NUMBER_CELL, rememberLazyGridState(), name) {
        fullRow("whole") { WholeChapter(whole) { onVerse(null) } }
        fullRow("note") { Note(optional) }
        numbers(labels, onVerse)
    }
}

/** A grid whose cells grow with the system font size. */
@Composable
private fun Grid(
    cell: Dp,
    state: LazyGridState,
    name: String? = null,
    content: LazyGridScope.() -> Unit
) {
    val fontScale = LocalDensity.current.fontScale
    LazyVerticalGrid(
        columns = GridCells.Adaptive(cell * fontScale),
        state = state,
        modifier = Modifier
            .fillMaxSize()
            .testTag(PICKER_GRID_TAG)
            .semantics { if (name != null) contentDescription = name },
        contentPadding = PaddingValues(start = SPACE_LG, end = SPACE_LG, bottom = SPACE_XL),
        horizontalArrangement = Arrangement.spacedBy(SPACE_SM),
        verticalArrangement = Arrangement.spacedBy(SPACE_SM),
        content = content
    )
}

private fun LazyGridScope.fullRow(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

private fun LazyGridScope.section(
    title: String,
    books: List<BookInfo>,
    currentBook: Int,
    onBook: (BookInfo) -> Unit
) {
    if (books.isEmpty()) return
    fullRow(title) { SectionHeading(title) }
    items(books, key = { it.number }) { book ->
        BookPill(book.name, current = book.number == currentBook) { onBook(book) }
    }
}

/** One numbered pill per label, from 1. */
private fun LazyGridScope.numbers(labels: List<String>, onNumber: (Int) -> Unit) {
    items(labels.size, key = { it + 1 }) { index ->
        NumberPill(index + 1, labels[index]) { onNumber(index + 1) }
    }
}

@Composable
private fun SectionHeading(title: String) {
    Text(
        text = title,
        style = EvangelizaTheme.textStyles.subtitle,
        color = EvangelizaTheme.colors.ink,
        modifier = Modifier
            .padding(top = SPACE_LG)
            .semantics { heading() }
    )
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = EvangelizaTheme.textStyles.bodySm,
        color = EvangelizaTheme.colors.muted,
        modifier = Modifier.padding(top = SPACE_MD)
    )
}

@Composable
private fun WholeChapter(label: String, onClick: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(PILL_RADIUS)
    Box(
        modifier = Modifier
            .padding(top = SPACE_MD)
            .fillMaxWidth()
            .heightIn(min = TARGET)
            .clip(shape)
            .background(colors.surface)
            .border(BORDER, colors.muted, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = SPACE_LG, vertical = SPACE_SM),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = EvangelizaTheme.textStyles.body,
            color = colors.accent,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}
