package io.github.gamug.evangeliza.ui.picker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gamug.evangeliza.AppContainer
import io.github.gamug.evangeliza.domain.reading.GetBooks
import io.github.gamug.evangeliza.domain.reading.GetChapterCount
import io.github.gamug.evangeliza.domain.reading.GetVerseCount
import io.github.gamug.evangeliza.ui.navigation.LeerActions
import io.github.gamug.evangeliza.ui.reader.ReaderViewModel

/** The picker over the reader's view model; each opening has its own steps. */
@Composable
internal fun PickerRoute(reader: ReaderViewModel, container: AppContainer, actions: LeerActions) {
    val readerState by reader.state.collectAsStateWithLifecycle()
    val entry = remember(readerState) { reader.pickerEntry }
    val close = {
        reader.closePicker()
        actions.closePicker()
    }
    if (entry == null) {
        // After process death the reader may still be loading the place the picker needs.
        PickerScreen(PickerUiState(), PickerActions(onLeave = close))
        return
    }
    val viewModel = viewModel {
        val repository = container.readingRepository
        PickerViewModel(
            getBooks = GetBooks(repository),
            getChapterCount = GetChapterCount(repository),
            getVerseCount = GetVerseCount(repository),
            entry = entry
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    PickerScreen(
        state = state,
        actions = PickerActions(
            onLeave = { if (viewModel.back() == PickerBack.Close) close() },
            onBook = viewModel::selectBook,
            onChapter = viewModel::selectChapter,
            onVerse = { verse ->
                viewModel.choose(verse)?.let {
                    reader.open(it.ref, it.verse)
                    close()
                }
            },
            onRetry = viewModel::retry
        )
    )
}
