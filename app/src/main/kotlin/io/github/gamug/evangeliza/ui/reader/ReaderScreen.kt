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
import io.github.gamug.evangeliza.domain.annotations.StoredNote
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.ui.reader.menu.ListRequest
import io.github.gamug.evangeliza.ui.reader.menu.MarkNoticeVisuals
import io.github.gamug.evangeliza.ui.reader.menu.MarkSnackbar
import io.github.gamug.evangeliza.ui.reader.menu.MarkWrite
import io.github.gamug.evangeliza.ui.reader.menu.WriteOutcome
import io.github.gamug.evangeliza.ui.reader.menu.rememberVerseMenuState
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.sourceSerif4
import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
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
    val onChapterDrawn: (requestId: Long) -> Unit,
    val onMenuShown: (Duration) -> Unit = {}
)

/**
 * What the toolbar of a free selection asks of its owner. [onSearchText] is null while there is
 * nothing to search with: the Buscar button is then not shown. Without [marks] the Guardar,
 * Resaltar and Añadir nota rows of the verse menu do nothing. [onDetail] is null while nothing
 * can open Buscar en detalle: the rows Preguntar a la IA and Buscar pasajes relacionados stay
 * disabled. It takes the whole text of the field, such as "Juan 3:16 ".
 */
class ReaderTextActions(
    val onShareText: (String) -> Unit,
    val onSearchText: ((String) -> Unit)? = null,
    val marks: MarkActions? = null,
    val onDetail: ((String) -> Unit)? = null
)

/**
 * How the verse menu changes bookmarks, highlights and notes: [onWrite] sends a change,
 * [outcomes] says how each one ended, [onRetry] repeats the last one that failed, and [loadNote]
 * reads a whole note, or null when it cannot be read. [listRequests] holds what the list of
 * bookmarks and notes asked of this chapter, and [onListRequestHandled] says it was done.
 */
class MarkActions(
    val onWrite: (MarkWrite) -> Unit,
    val onRetry: () -> Unit,
    val outcomes: Flow<WriteOutcome>,
    val loadNote: suspend (Long) -> StoredNote?,
    val listRequests: Flow<ListRequest?> = emptyFlow(),
    val onListRequestHandled: () -> Unit = {}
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
        val chapter = (state as? ReaderUiState.Loaded)?.chapter
        // The menu belongs to the chapter on screen; while it is open it shows the notices itself.
        val menu = rememberVerseMenuState(
            chapter?.let { Triple(it.version.code, it.book.number, it.number) }
        )
        Box(modifier = Modifier.weight(1f)) {
            when (state) {
                is ReaderUiState.Loading -> LoadingBody(state.label)

                is ReaderUiState.Loaded ->
                    ChapterBody(state, actions, snackbar, selectionReset, menu)

                is ReaderUiState.Error -> ErrorBody(actions.onRetry)
            }
            if (!menu.isOpen) CopiedNotice(snackbar, Modifier.align(Alignment.BottomCenter))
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
        if (onOpenHistory == null) {
            Spacer(Modifier.width(TARGET))
        } else {
            MenuButton(stringResource(R.string.reader_menu_a11y), onOpenHistory)
        }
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

/** The menu button of a top bar, which opens a drawer: the history of the reader (S-06) or the chats of Charlar. */
@Composable
internal fun MenuButton(label: String, onClick: () -> Unit) {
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

/** The short message that says a passage was copied (inverse colours, 12 dp radius). */
@Composable
internal fun CopiedNotice(snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    SnackbarHost(hostState = snackbar, modifier = modifier) { data ->
        if (data.visuals is MarkNoticeVisuals) {
            MarkSnackbar(data)
        } else {
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(NOTICE_RADIUS),
                containerColor = colors.inverseSurface,
                contentColor = colors.onInverse
            )
        }
    }
}

@Composable
internal fun BookHeading(chapter: Chapter) {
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
