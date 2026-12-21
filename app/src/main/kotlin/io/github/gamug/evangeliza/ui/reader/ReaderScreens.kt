package io.github.gamug.evangeliza.ui.reader

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gamug.evangeliza.AppContainer
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.ui.drawer.DrawerLinks
import io.github.gamug.evangeliza.ui.drawer.LeerDrawerRoute
import io.github.gamug.evangeliza.ui.navigation.LeerActions
import io.github.gamug.evangeliza.ui.navigation.LeerLinks
import io.github.gamug.evangeliza.ui.navigation.LeerScreens
import io.github.gamug.evangeliza.ui.picker.PickerRoute
import io.github.gamug.evangeliza.ui.reader.menu.ChapterMarksViewModel
import io.github.gamug.evangeliza.ui.reader.menu.ListRequest
import io.github.gamug.evangeliza.ui.reader.menu.VerseMenuTiming

/** The Leer screens over [container]; [focusTitle] is true right after the first import. */
@Composable
fun rememberReaderScreens(container: AppContainer, focusTitle: Boolean): LeerScreens =
    remember(container, focusTitle) {
        object : LeerScreens {
            @Composable
            override fun Reader(owner: ViewModelStoreOwner, actions: LeerActions) {
                ReaderRoute(
                    readerViewModel(owner, container),
                    marksViewModel(owner, container),
                    container,
                    actions,
                    focusTitle
                )
            }

            @Composable
            override fun Picker(owner: ViewModelStoreOwner, actions: LeerActions) {
                PickerRoute(readerViewModel(owner, container), container, actions)
            }

            @Composable
            override fun Drawer(owner: ViewModelStoreOwner, open: Boolean, onClose: () -> Unit) {
                val links = DrawerLinks(
                    readerViewModel(owner, container),
                    marksViewModel(owner, container),
                    onClose
                )
                LeerDrawerRoute(links, container, owner, open)
            }
        }
    }

@Composable
private fun readerViewModel(owner: ViewModelStoreOwner, container: AppContainer): ReaderViewModel =
    viewModel(owner) {
        ReaderViewModel(
            useCases = ReaderUseCases(
                container.readingRepository,
                container.readingProgress,
                container.activeVersion
            ),
            timing = ReaderTiming(container.debugDiagnostics, container.logger),
            savedState = createSavedStateHandle(),
            tabsCard = container.tabsCard
        )
    }

@Composable
private fun marksViewModel(
    owner: ViewModelStoreOwner,
    container: AppContainer
): ChapterMarksViewModel = viewModel(owner) { ChapterMarksViewModel(container.annotations) }

// Opens what another tab asked for; a verse that came from a search fades in the selection color.
@Composable
private fun PassageLinks(
    viewModel: ReaderViewModel,
    marks: ChapterMarksViewModel,
    links: LeerLinks
) {
    val current by rememberUpdatedState(links)
    LaunchedEffect(viewModel, marks) {
        current.passages.collect { link ->
            if (link != null) {
                current.onPassageHandled()
                val target = link.target
                viewModel.request(target.book, target.chapter, target.verse)
                if (link.flash && target.verse != null) {
                    marks.requestFromList(
                        ListRequest.Flash(ChapterRef(target.book, target.chapter), target.verse)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderRoute(
    viewModel: ReaderViewModel,
    marks: ChapterMarksViewModel,
    container: AppContainer,
    leer: LeerActions,
    focusTitle: Boolean
) {
    val context = LocalContext.current
    val loaded by viewModel.state.collectAsStateWithLifecycle()
    val shown by marks.marks.collectAsStateWithLifecycle()
    val state = loaded.withMarks(shown)
    val chapter = (loaded as? ReaderUiState.Loaded)?.chapter
    LaunchedEffect(chapter) { chapter?.let(marks::show) }
    val tabsCardVisible by viewModel.tabsCardVisible.collectAsStateWithLifecycle()
    val navigation by rememberUpdatedState(leer)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onLeave() }
    LaunchedEffect(viewModel) {
        viewModel.openPicker.collect { navigation.openPicker() }
    }
    PassageLinks(viewModel, marks, navigation.links)
    // Before ReaderScreen: the selection, the verse menu and the drawer register later and take back first.
    BackHandler(enabled = navigation.links.hasOrigin()) { navigation.links.backToOrigin() }
    val actions = remember(viewModel, marks, context, container) {
        ReaderActions(
            onPrevious = viewModel::previous,
            onNext = viewModel::next,
            onRetry = viewModel::retry,
            navigation = ReaderNavigation(
                onOpenPicker = { navigation.openPicker() },
                onOpenReadingSettings = { navigation.openReadingSettings() },
                onOpenHistory = { navigation.openHistory() }
            ),
            progress = ReaderProgress(
                onScrolledToVerse = viewModel::onScrolledToVerse,
                onChapterDrawn = viewModel::onChapterDrawn,
                onMenuShown = VerseMenuTiming(container.debugDiagnostics, container.logger)::report
            ),
            text = ReaderTextActions(
                onShareText = { context.sharePassage(it, container.logger) },
                onSearchText = navigation.links.searchInCharlar,
                onRelated = navigation.links.relatedInCharlar,
                marks = MarkActions(
                    onWrite = marks::write,
                    onRetry = marks::retry,
                    outcomes = marks.outcomes,
                    loadNote = marks::note,
                    listRequests = marks.listRequest,
                    onListRequestHandled = marks::consumeListRequest
                )
            )
        )
    }
    ReaderScreen(
        state = state,
        actions = actions,
        focusTitle = focusTitle,
        onDismissTabsCard = viewModel.dismissTabsCard.takeIf { tabsCardVisible }
    )
}
