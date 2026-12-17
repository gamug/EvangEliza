package io.github.gamug.evangeliza.ui.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import io.github.gamug.evangeliza.R

/**
 * The toolbar buttons of a free selection, in order: Copiar, Compartir, and Buscar only when
 * [searchAvailable]. For now each one only clears the selection; copying and sharing come with
 * TASK-126 and searching with TASK-127.
 */
@Composable
internal fun toolbarActions(
    state: ChapterTextState,
    searchAvailable: Boolean
): List<ToolbarAction> {
    val copy = stringResource(R.string.reader_selection_copy)
    val share = stringResource(R.string.reader_selection_share)
    val search = stringResource(R.string.reader_selection_search)
    return remember(state, searchAvailable, copy, share, search) {
        val clear = { state.selection = null }
        listOfNotNull(
            ToolbarAction(copy, clear),
            ToolbarAction(share, clear),
            ToolbarAction(search, clear).takeIf { searchAvailable }
        )
    }
}
