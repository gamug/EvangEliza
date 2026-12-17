package io.github.gamug.evangeliza.ui.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gamug.evangeliza.AppContainer
import io.github.gamug.evangeliza.ui.navigation.LeerActions
import io.github.gamug.evangeliza.ui.navigation.LeerScreens
import io.github.gamug.evangeliza.ui.picker.PickerRoute

/** The Leer screens over [container]; [focusTitle] is true right after the first import. */
@Composable
fun rememberReaderScreens(container: AppContainer, focusTitle: Boolean): LeerScreens =
    remember(container, focusTitle) {
        object : LeerScreens {
            @Composable
            override fun Reader(owner: ViewModelStoreOwner, actions: LeerActions) {
                ReaderRoute(readerViewModel(owner, container), actions, focusTitle)
            }

            @Composable
            override fun Picker(owner: ViewModelStoreOwner, actions: LeerActions) {
                PickerRoute(readerViewModel(owner, container), container, actions)
            }
        }
    }

@Composable
private fun readerViewModel(owner: ViewModelStoreOwner, container: AppContainer): ReaderViewModel =
    viewModel(owner) {
        ReaderViewModel(
            useCases = ReaderUseCases(container.readingRepository),
            timing = ReaderTiming(container.debugDiagnostics, container.logger),
            savedState = createSavedStateHandle(),
            tabsCard = container.tabsCard
        )
    }

@Composable
private fun ReaderRoute(viewModel: ReaderViewModel, leer: LeerActions, focusTitle: Boolean) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tabsCardVisible by viewModel.tabsCardVisible.collectAsStateWithLifecycle()
    val navigation by rememberUpdatedState(leer)
    LaunchedEffect(viewModel) {
        viewModel.openPicker.collect { navigation.openPicker() }
    }
    val actions = remember(viewModel) {
        ReaderActions(
            onPrevious = viewModel::previous,
            onNext = viewModel::next,
            onRetry = viewModel::retry,
            onOpenPicker = { navigation.openPicker() },
            progress = ReaderProgress(
                onScrolledToVerse = viewModel::onScrolledToVerse,
                onChapterDrawn = viewModel::onChapterDrawn
            ),
            // Sharing comes with TASK-126; the Buscar button stays hidden until WI-024.
            text = ReaderTextActions(onShareText = {})
        )
    }
    ReaderScreen(
        state = state,
        actions = actions,
        focusTitle = focusTitle,
        onDismissTabsCard = viewModel.dismissTabsCard.takeIf { tabsCardVisible }
    )
}
