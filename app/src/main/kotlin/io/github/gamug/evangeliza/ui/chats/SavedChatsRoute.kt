package io.github.gamug.evangeliza.ui.chats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.gamug.evangeliza.AppContainer
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.charlar.CharlarViewModel
import io.github.gamug.evangeliza.ui.charlar.ChatFailure
import io.github.gamug.evangeliza.ui.charlar.ChatFailureNotice
import io.github.gamug.evangeliza.ui.charlar.FailureNotice
import io.github.gamug.evangeliza.ui.charlar.NoticeActions
import io.github.gamug.evangeliza.ui.charlar.charlarViewModel

/**
 * The drawer of the saved chats over the view model of the chat, which [owner] holds for both. [open] is true while
 * the drawer is open or opening: the list is followed only then. Closing the drawer, or taking it away with a change
 * of tab, removes the notice of the switch and the notice of a chat that did not open (answer 80); an opening that
 * runs is not cancelled (answer 81) and the drawer closes when the screen of the chat gets the event of the opening.
 */
@Composable
internal fun SavedChatsRoute(
    owner: ViewModelStoreOwner,
    container: AppContainer,
    open: Boolean,
    onClose: () -> Unit
) {
    val charlar = charlarViewModel(owner, container)
    val model = viewModel(owner) {
        SavedChatsViewModel(container.chats, container.savedChats, container.historySetting)
    }
    val state by model.state.collectAsStateWithLifecycle()
    val chat by charlar.state.collectAsStateWithLifecycle()
    LaunchedEffect(open) { if (open) model.follow() }
    DisposableEffect(open) {
        onDispose {
            if (open) leaveDrawer(model, charlar)
        }
    }
    val actions = remember(model, charlar, onClose) {
        SavedChatsActions(
            onNew = {
                // No keyboard comes: the field was not focused when the drawer opened.
                charlar.chat.newChat()
                onClose()
            },
            onOpen = charlar.chat::open,
            onRetry = model::refresh,
            onSaving = model::setSaving,
            onClose = onClose
        )
    }
    SavedChatsPanel(state, chat.conversationId, actions) {
        if (open) DrawerNotice(chat.failure, state, model, charlar)
    }
}

// One notice at a time: the failure of the chat first, then the one of the switch.
@Composable
private fun DrawerNotice(
    failure: ChatFailure?,
    state: SavedChatsUiState,
    model: SavedChatsViewModel,
    charlar: CharlarViewModel
) {
    if (failure != null) {
        ChatFailureNotice(
            failure,
            NoticeActions(
                onRetryFailure = charlar.chat::retryFailure,
                onDismissFailure = charlar.chat::dismissFailure
            )
        )
    } else {
        FailureNotice(
            key = state.failure,
            message = stringResource(R.string.charlar_save_failed),
            onRetry = model::retrySaving,
            onDismiss = model::dismissFailure
        )
    }
}

private fun leaveDrawer(model: SavedChatsViewModel, charlar: CharlarViewModel) {
    model.dismissFailure()
    if (charlar.state.value.failure is ChatFailure.Open) charlar.chat.dismissFailure()
}
