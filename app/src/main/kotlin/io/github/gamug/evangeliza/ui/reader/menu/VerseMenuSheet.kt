package io.github.gamug.evangeliza.ui.reader.menu

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.ui.reader.CopiedNotice
import io.github.gamug.evangeliza.ui.reader.animationsOn
import io.github.gamug.evangeliza.ui.reader.labelRes
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlin.time.Duration

internal const val VERSE_MENU_TAG = "verse_menu"
internal const val VERSE_MENU_CLOSE_TAG = "verse_menu_close"

private const val SHEET_MAX_SHARE = 0.9f
private const val SLIDE_MILLIS = 150
private val SHEET_RADIUS = Dp(value = 24f)
private val SHEET_SHADOW = Dp(value = 6f)
private val HANDLE_AREA = Dp(value = 24f)
private val HANDLE_WIDTH = Dp(value = 40f)
private val HANDLE_HEIGHT = Dp(value = 4f)
private val CLOSE_TARGET = Dp(value = 48f)
private val HEADER_PAD_START = Dp(value = 24f)
private val HEADER_PAD_END = Dp(value = 8f)
private val DISMISS_DRAG = Dp(value = 56f)

/** What the verse menu asks of its host. */
internal class VerseMenuActions(
    val onRow: (MenuRowId) -> Unit,
    val onDismiss: () -> Unit,
    val onShown: (Duration) -> Unit,
    val onColor: (HighlightColor?) -> Unit,
    val detailWired: Boolean = false
)

private object BottomPositioner : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset = IntOffset(0, windowSize.height - popupContentSize.height)
}

/**
 * S-08, the verse menu: a sheet at the bottom of the window with no scrim, so the reader above
 * it takes more taps. The popup is not focusable, so touches outside it reach the reader. The
 * [notices] show above the sheet.
 */
@Composable
internal fun VerseMenuPopup(
    chapter: Chapter,
    menu: VerseMenuState,
    applied: AppliedMarks,
    notices: SnackbarHostState,
    actions: VerseMenuActions
) {
    val target = menu.target ?: return
    // Read in the window of the reader: the popup window is only as tall as its sheet.
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val maxHeight = with(LocalDensity.current) { (windowHeight * SHEET_MAX_SHARE).toDp() }
    LaunchedEffect(menu.openedAt) {
        withFrameNanos { }
        menu.openedAt?.let { actions.onShown(it.elapsedNow()) }
    }
    Popup(
        popupPositionProvider = BottomPositioner,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            clippingEnabled = false
        )
    ) {
        val animated = animationsOn()
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CopiedNotice(notices)
            AnimatedVisibility(
                visibleState = shown,
                enter = if (animated) {
                    slideInVertically(tween(SLIDE_MILLIS)) {
                        it
                    }
                } else {
                    EnterTransition.None
                },
                exit = ExitTransition.None
            ) {
                Box(Modifier.heightIn(max = maxHeight)) {
                    Sheet(chapter, target, menu, applied, actions)
                }
            }
        }
    }
}

@Composable
private fun Sheet(
    chapter: Chapter,
    target: MenuTarget,
    menu: VerseMenuState,
    applied: AppliedMarks,
    actions: VerseMenuActions
) {
    val colors = EvangelizaTheme.colors
    val reference = target.reference(chapter)
    val pane = stringResource(R.string.verse_menu_pane, reference)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(VERSE_MENU_TAG)
            .semantics { paneTitle = pane }
            .onGloballyPositioned {
                menu.sheetTopOnScreen = it.positionOnScreen().y
                menu.sheetHeightPx = it.size.height
            },
        shape = RoundedCornerShape(topStart = SHEET_RADIUS, topEnd = SHEET_RADIUS),
        color = colors.surface,
        shadowElevation = SHEET_SHADOW
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            GrabHandle(actions.onDismiss)
            SheetHeader(reference, captionOf(chapter, target), actions.onDismiss)
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
            ) {
                menuRowSpecs(
                    target,
                    applied,
                    askWired = actions.detailWired,
                    relatedWired = actions.detailWired
                ).forEach { spec ->
                    MenuRow(
                        spec = spec,
                        label = stringResource(labelOf(spec.id)),
                        subtitle = subtitleOf(spec, applied),
                        icon = iconOf(spec),
                        onClick = { actions.onRow(spec.id) }
                    )
                    if (spec.id == MenuRowId.HIGHLIGHT && menu.stripOpen) {
                        HighlightStrip(applied, actions.onColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun captionOf(chapter: Chapter, target: MenuTarget): String = if (target.verses.size > 1) {
    stringResource(R.string.verse_menu_caption_many, chapter.version.name, target.verses.size)
} else {
    chapter.version.name
}

// The 40 x 4 dp handle; a swipe down on its area closes the menu.
@Composable
private fun GrabHandle(onDismiss: () -> Unit) {
    val threshold = with(LocalDensity.current) { DISMISS_DRAG.toPx() }
    var dragged by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(HANDLE_AREA)
            .draggable(
                state = rememberDraggableState { dragged += it },
                orientation = Orientation.Vertical,
                onDragStarted = { dragged = 0f },
                onDragStopped = { if (dragged > threshold) onDismiss() }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(width = HANDLE_WIDTH, height = HANDLE_HEIGHT)
                .background(EvangelizaTheme.colors.line, RoundedCornerShape(HANDLE_HEIGHT / 2))
        )
    }
}

@Composable
private fun SheetHeader(reference: String, caption: String, onClose: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    val closeLabel = stringResource(R.string.verse_menu_close)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = HEADER_PAD_START, end = HEADER_PAD_END),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = reference, style = styles.subtitle, color = colors.ink)
            Text(text = caption, style = styles.caption, color = colors.muted)
        }
        Box(
            modifier = Modifier
                .size(CLOSE_TARGET)
                .testTag(VERSE_MENU_CLOSE_TAG)
                .clickable(role = Role.Button, onClick = onClose)
                .semantics { contentDescription = closeLabel },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = null,
                tint = colors.ink
            )
        }
    }
}

@StringRes
private fun labelOf(id: MenuRowId): Int = when (id) {
    MenuRowId.COPY -> R.string.verse_menu_copy
    MenuRowId.BOOKMARK -> R.string.verse_menu_bookmark
    MenuRowId.HIGHLIGHT -> R.string.verse_menu_highlight
    MenuRowId.NOTE -> R.string.verse_menu_note
    MenuRowId.ASK -> R.string.verse_menu_ask
    MenuRowId.RELATED -> R.string.verse_menu_related
    MenuRowId.SERMON -> R.string.verse_menu_sermon
    MenuRowId.SHARE -> R.string.reader_selection_share
}

@DrawableRes
private fun iconOf(spec: MenuRowSpec): Int = when (spec.id) {
    MenuRowId.COPY -> R.drawable.ic_copy

    MenuRowId.BOOKMARK ->
        if (spec.applied) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark

    MenuRowId.HIGHLIGHT -> R.drawable.ic_highlight

    MenuRowId.NOTE -> R.drawable.ic_note

    MenuRowId.ASK -> R.drawable.ic_sparkle

    MenuRowId.RELATED -> R.drawable.ic_tab_search

    MenuRowId.SERMON -> R.drawable.ic_plus

    MenuRowId.SHARE -> R.drawable.ic_share
}

@Composable
private fun subtitleOf(spec: MenuRowSpec, applied: AppliedMarks): String? = when (spec.subtitle) {
    RowSubtitle.NONE -> null
    RowSubtitle.BOOKMARKED -> stringResource(R.string.verse_menu_bookmarked)
    RowSubtitle.COLOR -> applied.color?.let { stringResource(it.labelRes) }
    RowSubtitle.HAS_NOTE -> stringResource(R.string.verse_menu_has_note)
    RowSubtitle.NOTE_NEEDS_RUN -> stringResource(R.string.verse_menu_note_needs_run)
    RowSubtitle.LATER -> stringResource(R.string.verse_menu_later)
}
