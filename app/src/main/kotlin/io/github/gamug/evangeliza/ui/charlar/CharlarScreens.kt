package io.github.gamug.evangeliza.ui.charlar

import android.content.Context
import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gamug.evangeliza.AppContainer
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.chats.ChatStore
import io.github.gamug.evangeliza.domain.chats.OpenSavedChat
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.ui.chats.SavedChatsRoute
import io.github.gamug.evangeliza.ui.navigation.CharlarNavigation
import io.github.gamug.evangeliza.ui.navigation.CharlarScreens
import io.github.gamug.evangeliza.ui.reader.sharePassage

/** The Charlar screen over [container]; the chat belongs to the navigation entry, so it survives a change of tab. */
@Composable
fun rememberCharlarScreens(container: AppContainer): CharlarScreens = remember(container) {
    object : CharlarScreens {
        @Composable
        override fun Chat(navigation: CharlarNavigation) {
            CharlarRoute(container, navigation)
        }

        @Composable
        override fun Drawer(owner: ViewModelStoreOwner, open: Boolean, onClose: () -> Unit) {
            SavedChatsRoute(owner, container, open, onClose)
        }
    }
}

@Composable
private fun CharlarRoute(container: AppContainer, navigation: CharlarNavigation) {
    val viewModel = charlarViewModel(checkNotNull(LocalViewModelStoreOwner.current), container)
    val state by viewModel.state.collectAsStateWithLifecycle()
    val arrival by navigation.arrivals.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    var announcement by remember { mutableStateOf("") }
    val shell by rememberUpdatedState(navigation)
    val resources = LocalResources.current
    val keyboard = LocalSoftwareKeyboardController.current
    // Only this route takes the events: a second collector would take events away from it.
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is CharlarEvent.OpenPassage -> shell.openPassage(event.link)

                is CharlarEvent.FocusField -> {
                    focus.requestFocus()
                    keyboard?.show()
                }

                is CharlarEvent.ChatOpened -> {
                    shell.drawer.close()
                    announcement = ""
                }

                else -> announcement = event.announcementText(resources)
            }
        }
    }
    LaunchedEffect(arrival) {
        arrival?.let {
            viewModel.arrive(it)
            shell.onArrivalHandled()
        }
    }
    val actions = rememberActions(viewModel, navigation, container.logger)
    // A failure shows in the drawer while it is open, and over the field when it is not, never in both.
    // The field stays out of the focus until the sheet is gone: a focus that the sheet gives up goes to the field.
    val shown = when {
        navigation.drawer.isOpen() -> state.copy(failure = null, drawerOpen = true)
        navigation.drawer.isShowing() -> state.copy(drawerOpen = true)
        else -> state
    }
    CharlarScreen(shown, actions, announcement = announcement, fieldFocus = focus)
}

/** The view model of the chat; the drawer asks for the same one through the entry that owns the chat. */
@Composable
internal fun charlarViewModel(
    owner: ViewModelStoreOwner,
    container: AppContainer
): CharlarViewModel = viewModel(owner) {
    CharlarViewModel(
        router = container.effortRouting,
        version = CurrentVersion(
            ResolveReadingVersion(container.readingRepository, container.activeVersion),
            container.activeVersion
        ),
        vectorDownloads = container.vectorDownloads,
        aiNotice = container.aiNotice,
        store = ChatStore(
            container.savedChats,
            OpenSavedChat(
                container.chats,
                container.readingRepository,
                container.logger,
                container.dispatchers.io
            )
        ),
        display = BuscarDisplay(
            timing = BuscarTiming(container.debugDiagnostics, container.logger)
        )
    )
}

/** What a screen reader hears for an event; an answer that is awaited clears what was said before. */
private fun CharlarEvent.announcementText(resources: Resources): String = when (this) {
    is CharlarEvent.ModeAnnounced -> resources.getString(
        R.string.charlar_mode_announce,
        resources.getString(mode.labelRes)
    )

    is CharlarEvent.DownloadAnnounced -> announcement.text(resources)

    is CharlarEvent.AnswerReady -> resources.getString(R.string.charlar_answer_ready)

    else -> ""
}

@Composable
private fun rememberActions(
    viewModel: CharlarViewModel,
    navigation: CharlarNavigation,
    logger: AppLogger
): CharlarActions {
    val context = LocalContext.current
    return remember(viewModel, navigation, context, logger) {
        charlarActions(viewModel, navigation, context, logger)
    }
}

private fun charlarActions(
    viewModel: CharlarViewModel,
    navigation: CharlarNavigation,
    context: Context,
    logger: AppLogger
): CharlarActions = CharlarActions(
    onDraftChange = viewModel::onDraftChange,
    onSubmit = viewModel::submit,
    onSelectMode = viewModel::selectMode,
    onOpenPassage = { item, block -> viewModel.openPassage(item.id, block) },
    banner = BannerActions(
        viewModel::useBuscar,
        viewModel::retry,
        DownloadActions(
            viewModel.download::download,
            viewModel.download::pause,
            viewModel.download::cancel,
            viewModel.download::dismiss
        ),
        onOpenCitation = viewModel.sheet::preview,
        notice = NoticeActions(
            viewModel::acknowledgeNotice,
            viewModel.chat::retryFailure,
            viewModel.chat::dismissFailure
        ),
        sheet = SheetActions(
            viewModel.sheet::answer,
            viewModel::openPassage,
            { context.sharePassage(it, logger) },
            viewModel.sheet::close
        )
    ),
    settings = SettingsActions(
        onOpenSearch = navigation.openSearchSettings,
        onOpenAi = { navigation.openAiSettings(true) },
        onOpenDrawer = navigation.drawer.open
    )
)
