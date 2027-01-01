package io.github.gamug.evangeliza.ui.chats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import io.github.gamug.evangeliza.ui.drawer.DrawerHead
import io.github.gamug.evangeliza.ui.history.GroupHeader
import io.github.gamug.evangeliza.ui.settings.isLargeText
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

const val SAVED_CHATS_LIST_TAG = "saved_chats_list"
const val SAVED_CHATS_PANEL_TAG = "saved_chats_panel"

private val BORDER = Dp(value = 1f)
private val ROW_HEIGHT = Dp(value = 64f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private val ICON = Dp(value = 24f)

// Under this height the footer scrolls with the list (answer 85); at large text it does too.
private val LOW_PANEL = Dp(value = 480f)

/** What the rows ask: to delete, to start a new name, to save it and to give it up. */
class RowActions(
    val onDelete: (DeleteTarget) -> Unit,
    val onRename: (SavedConversation) -> Unit,
    val onSave: () -> Unit,
    val onCancel: () -> Unit
)

/** What the panel asks of its owner. [opener] remembers which button opened the dialog of a deletion. */
class SavedChatsActions(
    val onNew: () -> Unit,
    val onOpen: (Long) -> Unit,
    val onRetry: () -> Unit,
    val onSaving: (Boolean) -> Unit,
    val onClose: () -> Unit,
    val rows: RowActions
) {
    internal val opener = OpenerFocus()
}

/**
 * S-16: the drawer of Charlar. Its head, "Nuevo chat", the list or the block of the state, the [notice] slot between
 * the list and the footer in every layout (answers 84 and 92) and the footer: "Guardar historial" and "Borrar todo".
 * The footer is fixed, and becomes the last item of the list at large text or when the panel is low (answer 85); the
 * notice never scrolls. [openChat] is the id of the chat that is open, if saved. After a deletion the focus goes to
 * the title (answer 90).
 */
@Composable
fun SavedChatsPanel(
    state: SavedChatsUiState,
    openChat: Long?,
    actions: SavedChatsActions,
    modifier: Modifier = Modifier,
    notice: @Composable () -> Unit = {}
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val scrolls = isLargeText() || maxHeight < LOW_PANEL
        val title = remember { FocusRequester() }
        SideEffect { actions.opener.arm(state.opener) }
        LaunchedEffect(state.announcement) {
            if (state.announcement != null) {
                withFrameNanos { }
                title.requestFocus()
            }
        }
        val footer: @Composable () -> Unit = {
            HorizontalDivider(thickness = BORDER, color = EvangelizaTheme.colors.line)
            SaveHistoryRow(state.saving, actions.onSaving)
            DeleteAllRow(enabled = state.list is SavedChatsList.Loaded, actions = actions)
        }
        Column(modifier = Modifier.fillMaxSize().imePadding().testTag(SAVED_CHATS_PANEL_TAG)) {
            DrawerHead(
                stringResource(R.string.saved_chats_title),
                actions.onClose,
                titleFocus = title,
                titleCanFocus = state.announcement != null
            )
            HorizontalDivider(thickness = BORDER, color = EvangelizaTheme.colors.line)
            NewChatRow(actions.onNew)
            LazyColumn(modifier = Modifier.weight(1f).testTag(SAVED_CHATS_LIST_TAG)) {
                chatItems(state, openChat, actions)
                if (scrolls) item(key = "footer") { Column { footer() } }
            }
            notice()
            if (!scrolls) Column { footer() }
        }
    }
}

@Composable
private fun NewChatRow(onNew: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .clickable(role = Role.Button, onClick = onNew)
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_plus),
            contentDescription = null,
            tint = EvangelizaTheme.colors.accent,
            modifier = Modifier.size(ICON)
        )
        Text(
            text = stringResource(R.string.saved_chats_new),
            style = EvangelizaTheme.textStyles.subtitle,
            color = EvangelizaTheme.colors.ink,
            modifier = Modifier.padding(start = SPACE_MD)
        )
    }
}

private fun LazyListScope.chatItems(
    state: SavedChatsUiState,
    openChat: Long?,
    actions: SavedChatsActions
) {
    when (val list = state.list) {
        SavedChatsList.Waiting -> Unit

        SavedChatsList.Loading -> item(key = "loading") { SavedChatsPlaceholders() }

        SavedChatsList.Empty -> item(key = "empty") { SavedChatsEmpty(state.saving) }

        SavedChatsList.Error -> item(key = "error") { SavedChatsError(actions.onRetry) }

        is SavedChatsList.Loaded -> list.sections.forEach { section ->
            item(key = "group-${section.group}") { GroupHeader(section.group) }
            items(section.entries, key = { it.id }) { chat ->
                val editing = state.renaming?.takeIf { it.id == chat.id }
                if (editing != null) {
                    ChatRenameRow(editing, actions.rows)
                } else {
                    SavedChatRow(chat, section.group, list.zone, chat.id == openChat, actions)
                }
            }
        }
    }
}
