package io.github.gamug.evangeliza.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gamug.evangeliza.AppContainer
import io.github.gamug.evangeliza.domain.reading.GetReadingHistory
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.ui.reader.ReaderViewModel

/**
 * The history panel over the reader's view model. The history is read again each time the drawer
 * opens ([open] turns true); a tapped entry closes the drawer and asks the reader for its passage.
 */
@Composable
internal fun HistoryRoute(
    reader: ReaderViewModel,
    container: AppContainer,
    owner: ViewModelStoreOwner,
    open: Boolean,
    onClose: () -> Unit
) {
    val viewModel = viewModel(owner) {
        val repository = container.readingRepository
        HistoryViewModel(
            resolveVersion = ResolveReadingVersion(repository, container.activeVersion),
            getHistory = GetReadingHistory(repository, container.readingProgress)
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val close by rememberUpdatedState(onClose)
    LaunchedEffect(open) { if (open) viewModel.refresh() }
    HistoryDrawer(
        state = state,
        actions = HistoryActions(
            onClose = { close() },
            onSelect = { entry ->
                close()
                reader.request(entry.ref.book, entry.ref.chapter, entry.verse)
            },
            onRetry = viewModel::refresh
        )
    )
}
