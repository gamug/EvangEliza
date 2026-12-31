package io.github.gamug.evangeliza.ui.chats

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
 * of tab, removes the notice of the switch and the notice of a chat that did not open (answer 80) and closes the
 * dialog of a deletion; a turn of the screen does none of that, so the dialog stays. An opening that runs is not
 * cancelled (answer 81) and the drawer closes when the screen of the chat gets the event of the opening.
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
    val activity = LocalActivity.current
    var cancelled by remember { mutableIntStateOf(0) }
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
            onClose = onClose,
            onDelete = model.deletion::ask
        )
    }
    LaunchedEffect(open) { if (open) model.follow() }
    DisposableEffect(open) {
        onDispose {
            if (open && activity?.isChangingConfigurations != true) {
                leaveDrawer(model, charlar, actions.opener)
            }
        }
    }
    // After Cancelar the focus returns to the button that opened the dialog, once the dialog is gone.
    LaunchedEffect(cancelled) {
        if (cancelled > 0) {
            withFrameNanos { }
            actions.opener.restore()
        }
    }
    SavedChatsPanel(state, chat.conversationId, actions) {
        if (open) {
            DeleteSpoken(state.announcement)
            DrawerNotice(chat.failure, state, model, charlar)
        }
    }
    state.asking?.let { target ->
        ChatDeleteDialog(
            asking = target,
            count = state.list.chatCount(),
            deleting = state.deleting,
            onConfirm = model.deletion::confirm,
            onCancel = {
                model.deletion.cancel()
                cancelled++
            }
        )
    }
}

// One notice at a time: the failure of a deletion first (answer 91), then the one of the chat, then the one of the
// switch. A notice that is replaced comes back when the one in front of it closes.
@Composable
private fun DrawerNotice(
    failure: ChatFailure?,
    state: SavedChatsUiState,
    model: SavedChatsViewModel,
    charlar: CharlarViewModel
) {
    if (state.failure is DeleteFailure) {
        FailureNotice(
            key = state.failure,
            message = stringResource(R.string.saved_chats_delete_failed),
            onRetry = model::retry,
            onDismiss = model::dismissFailure
        )
    } else if (failure != null) {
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
            onRetry = model::retry,
            onDismiss = model::dismissFailure
        )
    }
}

private fun leaveDrawer(
    model: SavedChatsViewModel,
    charlar: CharlarViewModel,
    opener: OpenerFocus
) {
    model.dismissFailure()
    model.deletion.leave()
    opener.leave()
    if (charlar.state.value.failure is ChatFailure.Open) charlar.chat.dismissFailure()
}
