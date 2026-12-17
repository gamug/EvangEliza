package io.github.gamug.evangeliza.ui.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gamug.evangeliza.AppContainer
import io.github.gamug.evangeliza.domain.reading.GetBooks
import io.github.gamug.evangeliza.domain.reading.GetChapter
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.ui.navigation.LeerScreens

/** The Leer screens over [container]; [focusTitle] is true right after the first import. */
@Composable
fun rememberReaderScreens(container: AppContainer, focusTitle: Boolean): LeerScreens =
    remember(container, focusTitle) {
        LeerScreens { owner, _ -> ReaderRoute(owner, container, focusTitle) }
    }

@Composable
private fun ReaderRoute(owner: ViewModelStoreOwner, container: AppContainer, focusTitle: Boolean) {
    val viewModel = viewModel(owner) {
        val repository = container.readingRepository
        ReaderViewModel(
            resolveVersion = ResolveReadingVersion(repository),
            getBooks = GetBooks(repository),
            getChapter = GetChapter(repository),
            timing = ReaderTiming(container.debugDiagnostics, container.logger),
            savedState = createSavedStateHandle()
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel) {
        ReaderActions(
            onPrevious = viewModel::previous,
            onNext = viewModel::next,
            onRetry = viewModel::retry,
            onScrolledToVerse = viewModel::onScrolledToVerse,
            onChapterDrawn = viewModel::onChapterDrawn
        )
    }
    ReaderScreen(state = state, actions = actions, focusTitle = focusTitle)
}
