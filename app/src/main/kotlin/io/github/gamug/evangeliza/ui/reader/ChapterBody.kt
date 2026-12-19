package io.github.gamug.evangeliza.ui.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.ui.reader.menu.MenuTarget
import io.github.gamug.evangeliza.ui.reader.menu.VerseMenuHost
import io.github.gamug.evangeliza.ui.reader.menu.VerseMenuState
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

private val PAD_X = Dp(value = 24f)
private val PAD_TOP = Dp(value = 20f)
private val PAD_BOTTOM = Dp(value = 28f)

// The room kept between the last selected verse and the top of the verse menu.
private val SHEET_GAP = Dp(value = 8f)

/**
 * The reading area of a loaded chapter: the text, the free selection and the verse menu (S-08).
 * [selectionReset] changes when the drawer opens, which drops the selection and the menu. The
 * [menu] is the state of the verse menu of this chapter. The text follows the finger only while
 * nothing is selected and the menu is closed.
 */
@Composable
internal fun ChapterBody(
    state: ReaderUiState.Loaded,
    actions: ReaderActions,
    snackbar: SnackbarHostState,
    selectionReset: Int,
    menu: VerseMenuState
) {
    val chapter = state.chapter
    val scroll = rememberScrollState()
    val textState = remember(state.requestId, selectionReset) { ChapterTextState() }
    var content by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var text by remember { mutableStateOf<LayoutCoordinates?>(null) }
    ScrollToSelection(state, actions, scroll, textState) { textTop(content, text) }
    ScrollAboveSheet(menu, scroll, textState) { text }
    val selecting = textState.selection != null
    ChapterLifecycle(state, actions, selectionReset, selecting, menu)
    val bodyActions = menuAwareActions(actions, menu)
    val swipe = rememberChapterSwipe(
        hasPrevious = chapter.hasPrevious,
        hasNext = chapter.hasNext,
        onPrevious = bodyActions.onPrevious,
        onNext = bodyActions.onNext
    )
    BackHandler(enabled = selecting) { textState.selection = null }
    val handlers = rememberSelectionHandlers(
        chapter,
        snackbar,
        onMore = { openMenuOnWords(textState, chapter, menu) },
        onSearchText = actions.text.onSearchText,
        onShareText = actions.text.onShareText
    )
    var viewport by remember { mutableStateOf<Rect?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag(READER_BODY_TAG)
            .onGloballyPositioned { viewport = it.boundsInWindow() }
            .chapterSwipe(swipe, enabled = !selecting && !menu.isOpen)
            .verticalScroll(scroll)
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = swipe.offset.value }
                .onGloballyPositioned { content = it }
                .padding(start = PAD_X, top = PAD_TOP, end = PAD_X, bottom = PAD_BOTTOM)
        ) {
            ReadingContent(state, bodyActions, textState, menu) { text = it }
            if (!menu.isOpen) {
                SelectionOverlay(
                    state = textState,
                    actions = toolbarActions(
                        textState,
                        actions.text.onSearchText != null,
                        handlers
                    ),
                    viewport = viewport,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
        SheetRoom(menu)
    }
    VerseMenuHost(state, menu, textState, snackbar, actions)
}

// Room under the last verse while the menu is open, so that it can be scrolled above the menu.
@Composable
private fun SheetRoom(menu: VerseMenuState) {
    if (menu.isOpen) {
        Spacer(Modifier.height(with(LocalDensity.current) { menu.sheetHeightPx.toDp() }))
    }
}

// The top of the text inside the scrolled content, once both are placed.
private fun textTop(content: LayoutCoordinates?, text: LayoutCoordinates?): Float? =
    if (content?.isAttached == true && text?.isAttached == true) {
        content.localPositionOf(text, Offset.Zero).y
    } else {
        null
    }

// Reports the drawn chapter; a new request or a drawer closes the menu, and so does a free
// selection that is cleared.
@Composable
private fun ChapterLifecycle(
    state: ReaderUiState.Loaded,
    actions: ReaderActions,
    reset: Int,
    selecting: Boolean,
    menu: VerseMenuState
) {
    LaunchedEffect(state.requestId) {
        withFrameNanos { }
        actions.progress.onChapterDrawn(state.requestId)
    }
    LaunchedEffect(state.requestId, reset) { menu.close() }
    LaunchedEffect(selecting) {
        if (!selecting && menu.target is MenuTarget.Words) menu.close()
    }
}

// The chapter buttons do nothing while the menu covers them.
@Composable
private fun menuAwareActions(actions: ReaderActions, menu: VerseMenuState): ReaderActions =
    remember(actions, menu) {
        ReaderActions(
            onPrevious = { if (!menu.isOpen) actions.onPrevious() },
            onNext = { if (!menu.isOpen) actions.onNext() },
            onRetry = actions.onRetry,
            navigation = actions.navigation,
            progress = actions.progress,
            text = actions.text
        )
    }

// Más: the menu acts on the exact words of the free selection, which stays shown.
private fun openMenuOnWords(textState: ChapterTextState, chapter: Chapter, menu: VerseMenuState) {
    val span = textState.selectedSpan(chapter) ?: return
    val picked = textState.selectedText() ?: return
    menu.openWords(span, picked)
}

@Composable
private fun ReadingContent(
    state: ReaderUiState.Loaded,
    actions: ReaderActions,
    textState: ChapterTextState,
    menu: VerseMenuState,
    onTextPlaced: (LayoutCoordinates) -> Unit
) {
    val chapter = state.chapter
    val tapped = (menu.target as? MenuTarget.Verses)?.numbers.orEmpty()
    Column {
        BookHeading(chapter)
        ChapterText(
            verses = chapter.verses,
            dropCap = chapter.number == 1,
            state = textState,
            modifier = Modifier.onGloballyPositioned(onTextPlaced),
            extras = ChapterTextExtras(
                longPress = !menu.isOpen,
                selectedVerses = tapped,
                onTapVerse = menu::tapVerse,
                marks = state.marks,
                flash = menu.flash.current()
            )
        )
        ChapterPills(chapter, actions)
    }
}

/** A new chapter starts at the top, or at the selected verse once its text is measured. */
@Composable
private fun ScrollToSelection(
    state: ReaderUiState.Loaded,
    actions: ReaderActions,
    scroll: ScrollState,
    textState: ChapterTextState,
    textTop: () -> Float?
) {
    // Saved so that coming back to the tab keeps the place in the chapter.
    var shown by rememberSaveable { mutableLongStateOf(0L) }
    LaunchedEffect(state.requestId) {
        if (shown != state.requestId) {
            scroll.scrollTo(0)
            shown = state.requestId
        }
        val verse = state.scrollToVerse ?: return@LaunchedEffect
        val target = snapshotFlow {
            val top = textTop()
            val line = textState.verseTop(verse)
            if (top != null && line != null) top + line else null
        }.filterNotNull().first()
        scroll.scrollTo(target.toInt())
        actions.progress.onScrolledToVerse()
    }
}

/** Scrolls so that the last selected verse sits above the top edge of the menu. */
@Composable
private fun ScrollAboveSheet(
    menu: VerseMenuState,
    scroll: ScrollState,
    textState: ChapterTextState,
    text: () -> LayoutCoordinates?
) {
    val gap = with(LocalDensity.current) { SHEET_GAP.toPx() }
    LaunchedEffect(menu.target, menu.sheetTopOnScreen) {
        val sheetTop = menu.sheetTopOnScreen
        val last = menu.target?.last
        val coordinates = text()
        val bottom = last?.let { textState.layout?.verseBottom(it) }
        if (sheetTop != null && bottom != null && coordinates?.isAttached == true) {
            val below = coordinates.positionOnScreen().y + bottom - (sheetTop - gap)
            if (below > 0f) scroll.animateScrollBy(below)
        }
    }
}
