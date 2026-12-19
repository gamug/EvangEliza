package io.github.gamug.evangeliza.ui.reader

import android.os.Build
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.reading.Chapter
import kotlinx.coroutines.launch

/**
 * The toolbar buttons of a free selection, in order: Copiar, Compartir, Buscar only when
 * [searchAvailable], and Más only when [handlers] has an `onMore`. Copiar, Compartir and Buscar
 * pass the selected words to [handlers] and then clear the selection; without handlers they only
 * clear it. Más opens the verse menu and keeps the selection.
 */
@Composable
internal fun toolbarActions(
    state: ChapterTextState,
    searchAvailable: Boolean,
    handlers: SelectionHandlers? = null
): List<ToolbarAction> {
    val copy = stringResource(R.string.reader_selection_copy)
    val share = stringResource(R.string.reader_selection_share)
    val search = stringResource(R.string.reader_selection_search)
    val more = stringResource(R.string.reader_selection_more)
    return remember(state, searchAvailable, handlers, copy, share, search, more) {
        listOfNotNull(
            ToolbarAction(copy) { state.finish(handlers?.onCopy) },
            ToolbarAction(share) { state.finish(handlers?.onShare) },
            ToolbarAction(search) { state.finish(handlers?.onSearch) }.takeIf { searchAvailable },
            handlers?.onMore?.let { onMore -> ToolbarAction(more, onMore) }
        )
    }
}

private fun ChapterTextState.finish(handler: ((SelectedText) -> Unit)?) {
    val picked = selectedText()
    selection = null
    if (picked != null) handler?.invoke(picked)
}

/**
 * Copiar puts the passage text of [chapter] on the clipboard and, before Android 13, says so in
 * [snackbar]; Compartir hands it to [onShareText]. With [onMore] the toolbar gets a Más button.
 */
@Composable
internal fun rememberSelectionHandlers(
    chapter: Chapter,
    snackbar: SnackbarHostState,
    onMore: (() -> Unit)? = null,
    onSearchText: ((String) -> Unit)? = null,
    onShareText: (String) -> Unit
): SelectionHandlers {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val one = stringResource(R.string.reader_copied_one)
    val many = stringResource(R.string.reader_copied_many)
    val share by rememberUpdatedState(onShareText)
    val more by rememberUpdatedState(onMore)
    val search by rememberUpdatedState(onSearchText)
    return remember(
        chapter,
        clipboard,
        scope,
        snackbar,
        one,
        many,
        onMore != null,
        onSearchText != null
    ) {
        SelectionHandlers(
            onCopy = { picked ->
                val text = passageText(chapter, picked)
                scope.launch {
                    clipboard.copyPassage(text)
                    if (showsCopiedNotice(Build.VERSION.SDK_INT)) {
                        snackbar.currentSnackbarData?.dismiss()
                        snackbar.showSnackbar(if (picked.isOneVerse) one else many)
                    }
                }
            },
            onShare = { share(passageText(chapter, it)) },
            onMore = if (onMore != null) ({ more?.invoke() }) else null,
            onSearch = if (onSearchText != null) ({ search?.invoke(it.text) }) else null
        )
    }
}
