package io.github.gamug.evangeliza.ui.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.sourceSerif4
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

internal const val READER_TITLE_TAG = "reader_title"
internal const val READER_BODY_TAG = "reader_body"

// Sizes of the mockup (docs/design/reader.html).
private val TOP_BAR_HEIGHT = Dp(value = 56f)
private val TARGET = Dp(value = 48f)
private val BORDER = Dp(value = 1f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val PAD_X = Dp(value = 24f)
private val PAD_TOP = Dp(value = 20f)
private val PAD_BOTTOM = Dp(value = 28f)
private val HEADING_GAP = Dp(value = 14f)
private val NOTICE_RADIUS = Dp(value = 12f)

/** What the reader screen asks of its owner. */
class ReaderActions(
    val onPrevious: () -> Unit,
    val onNext: () -> Unit,
    val onRetry: () -> Unit,
    val navigation: ReaderNavigation,
    val progress: ReaderProgress,
    val text: ReaderTextActions
)

/**
 * Where the top bar buttons lead. [onOpenHistory] is null while there is no history to open: its
 * button is then not shown.
 */
class ReaderNavigation(
    val onOpenPicker: () -> Unit,
    val onOpenReadingSettings: () -> Unit,
    val onOpenHistory: (() -> Unit)? = null
)

/** What the reader reports about the chapter it shows. */
class ReaderProgress(
    val onScrolledToVerse: () -> Unit,
    val onChapterDrawn: (requestId: Long) -> Unit
)

/**
 * What the toolbar of a free selection asks of its owner. [onSearchText] is null while there is
 * nothing to search with: the Buscar button is then not shown.
 */
class ReaderTextActions(
    val onShareText: (String) -> Unit,
    val onSearchText: ((String) -> Unit)? = null
)

/**
 * S-02, the reader (docs/DESIGN.md). With [focusTitle] the title takes focus once; with
 * [onDismissTabsCard] the one-time S-03 card shows above the tab bar until it is called.
 */
@Composable
fun ReaderScreen(
    state: ReaderUiState,
    actions: ReaderActions,
    modifier: Modifier = Modifier,
    focusTitle: Boolean = false,
    onDismissTabsCard: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EvangelizaTheme.colors.bg)
    ) {
        // Opening the drawer drops a free selection, which the scrim would otherwise hide.
        var selectionReset by remember { mutableIntStateOf(0) }
        val openHistory = actions.navigation.onOpenHistory?.let { open ->
            {
                selectionReset++
                open()
            }
        }
        TopBar(state, focusTitle, actions.navigation, openHistory)
        // The card sits below the reading area, which shrinks to make room for it.
        val snackbar = remember { SnackbarHostState() }
        Box(modifier = Modifier.weight(1f)) {
            when (state) {
                is ReaderUiState.Loading -> LoadingBody(state.label)
                is ReaderUiState.Loaded -> ChapterBody(state, actions, snackbar, selectionReset)
                is ReaderUiState.Error -> ErrorBody(actions.onRetry)
            }
            CopiedNotice(snackbar, Modifier.align(Alignment.BottomCenter))
        }
        onDismissTabsCard?.let { TabsCard(onDismiss = it) }
    }
}

@Composable
private fun TopBar(
    state: ReaderUiState,
    focusTitle: Boolean,
    navigation: ReaderNavigation,
    onOpenHistory: (() -> Unit)?
) {
    val colors = EvangelizaTheme.colors
    val chapter = (state as? ReaderUiState.Loaded)?.chapter
    val title = when (state) {
        is ReaderUiState.Loading -> state.label
        is ReaderUiState.Loaded -> "${state.chapter.book.name} ${state.chapter.number}"
        is ReaderUiState.Error -> state.label
    }
    val requester = remember { FocusRequester() }
    var focused by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(focusTitle, chapter != null) {
        if (focusTitle && chapter != null && !focused) {
            requester.requestFocus()
            focused = true
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TOP_BAR_HEIGHT)
            .padding(horizontal = SPACE_XS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Without a history the empty room keeps the title centred.
        if (onOpenHistory == null) Spacer(Modifier.width(TARGET)) else MenuButton(onOpenHistory)
        TitleBlock(
            title = title,
            version = chapter?.version?.name,
            onOpenPicker = navigation.onOpenPicker,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = TARGET)
                .testTag(READER_TITLE_TAG)
                .focusRequester(requester)
                .focusable()
        )
        ReadingSettingsButton(navigation.onOpenReadingSettings)
    }
    HorizontalDivider(thickness = BORDER, color = colors.line)
}

/** Opens the drawer with the history (S-06). */
@Composable
private fun MenuButton(onClick: () -> Unit) {
    val label = stringResource(R.string.reader_menu_a11y)
    Box(
        modifier = Modifier
            .size(TARGET)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_menu),
            contentDescription = null,
            tint = EvangelizaTheme.colors.ink
        )
    }
}

/** The "Aa" shortcut to the reading settings (S-19). */
@Composable
private fun ReadingSettingsButton(onClick: () -> Unit) {
    val label = stringResource(R.string.reader_reading_settings_a11y)
    Box(
        modifier = Modifier
            .size(TARGET)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.reading_aa),
            style = EvangelizaTheme.textStyles.title.copy(fontFamily = sourceSerif4),
            color = EvangelizaTheme.colors.ink,
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

/** The title and version; only a shown chapter, with a [version], opens the picker. */
@Composable
private fun TitleBlock(
    title: String,
    version: String?,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    val button = if (version == null) {
        Modifier.semantics(mergeDescendants = true) {}
    } else {
        val description = stringResource(R.string.reader_title_a11y, title, version)
        Modifier
            // The title is already one focus stop; the click must not add a second.
            .focusProperties { canFocus = false }
            .clickable(role = Role.Button, onClick = onOpenPicker)
            .semantics { contentDescription = description }
    }
    Column(
        modifier = modifier
            .then(button)
            .padding(vertical = SPACE_XS, horizontal = SPACE_SM),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = styles.title,
                color = colors.ink,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (version != null) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_down),
                    contentDescription = null,
                    tint = colors.ink
                )
            }
        }
        if (version != null) {
            Text(text = version, style = styles.label, color = colors.muted)
        }
    }
}

@Composable
private fun ChapterBody(
    state: ReaderUiState.Loaded,
    actions: ReaderActions,
    snackbar: SnackbarHostState,
    selectionReset: Int
) {
    val scroll = rememberScrollState()
    val textState = remember(state.requestId, selectionReset) { ChapterTextState() }
    var content by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var text by remember { mutableStateOf<LayoutCoordinates?>(null) }
    ScrollToSelection(state, actions, scroll, textState) {
        val from = content
        val to = text
        if (from?.isAttached == true && to?.isAttached == true) {
            from.localPositionOf(to, Offset.Zero).y
        } else {
            null
        }
    }
    LaunchedEffect(state.requestId) {
        withFrameNanos { }
        actions.progress.onChapterDrawn(state.requestId)
    }
    val swipe = rememberChapterSwipe(
        hasPrevious = state.chapter.hasPrevious,
        hasNext = state.chapter.hasNext,
        onPrevious = actions.onPrevious,
        onNext = actions.onNext
    )
    val selecting = textState.selection != null
    BackHandler(enabled = selecting) { textState.selection = null }
    val handlers = rememberSelectionHandlers(state.chapter, snackbar, actions.text.onShareText)
    var viewport by remember { mutableStateOf<Rect?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag(READER_BODY_TAG)
            .onGloballyPositioned { viewport = it.boundsInWindow() }
            // The text follows the finger only while nothing is selected.
            .chapterSwipe(swipe, enabled = !selecting)
            .verticalScroll(scroll)
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer { translationX = swipe.offset.value }
                .onGloballyPositioned { content = it }
                .padding(start = PAD_X, top = PAD_TOP, end = PAD_X, bottom = PAD_BOTTOM)
        ) {
            ReadingContent(state.chapter, actions, textState) { text = it }
            SelectionOverlay(
                state = textState,
                actions = toolbarActions(
                    textState,
                    searchAvailable = actions.text.onSearchText != null,
                    handlers = handlers
                ),
                viewport = viewport,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

/** The short message that says a passage was copied (inverse colours, 12 dp radius). */
@Composable
internal fun CopiedNotice(snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    SnackbarHost(hostState = snackbar, modifier = modifier) { data ->
        Snackbar(
            snackbarData = data,
            shape = RoundedCornerShape(NOTICE_RADIUS),
            containerColor = colors.inverseSurface,
            contentColor = colors.onInverse
        )
    }
}

@Composable
private fun ReadingContent(
    chapter: Chapter,
    actions: ReaderActions,
    textState: ChapterTextState,
    onTextPlaced: (LayoutCoordinates) -> Unit
) {
    Column {
        BookHeading(chapter)
        ChapterText(
            verses = chapter.verses,
            dropCap = chapter.number == 1,
            state = textState,
            modifier = Modifier.onGloballyPositioned(onTextPlaced)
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

@Composable
private fun BookHeading(chapter: Chapter) {
    val styles = EvangelizaTheme.textStyles
    val colors = EvangelizaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = SPACE_XS, bottom = HEADING_GAP),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = chapter.book.name,
            style = styles.readTitle,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(R.string.reader_chapter_heading, chapter.number),
            style = styles.bodySm,
            color = colors.muted
        )
    }
}
