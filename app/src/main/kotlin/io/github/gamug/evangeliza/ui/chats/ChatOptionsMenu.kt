package io.github.gamug.evangeliza.ui.chats

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private val TARGET = Dp(value = 48f)
private val ICON = Dp(value = 24f)

/**
 * The buttons that can open the dialog of a deletion, by key (a chat id, or [ALL] for Borrar todo). The focus returns
 * to the one that opened the dialog after Cancelar (answer 90). Only that button, the [armed] one, can take the
 * focus, and only until the drawer closes: a button that always could would take the focus when the field of the
 * chat loses it, and would give it back to the field when the drawer closes. A button that left the screen is
 * forgotten.
 */
internal class OpenerFocus {
    private val requesters = mutableMapOf<Any, FocusRequester>()

    /** The key of the button that can take the focus, if any. */
    var armed: Any? by mutableStateOf(null)
        private set

    fun register(key: Any, requester: FocusRequester) {
        requesters[key] = requester
    }

    fun unregister(key: Any) {
        requesters.remove(key)
    }

    /** What opened the dialog, from the state of the view model; null when the drawer closed. */
    fun arm(opener: DeleteTarget?) {
        armed = when (opener) {
            is DeleteTarget.One -> opener.id
            DeleteTarget.All -> ALL
            null -> null
        }
    }

    /** Puts the focus on the button that opened the dialog, when it is still on the screen. */
    fun restore() {
        armed?.let { requesters[it] }?.requestFocus()
    }

    companion object {
        const val ALL = "all"
    }
}

/**
 * The button "Opciones de <título>" at the end of a chat row, outside the merged row, and its menu. The menu has
 * Cambiar nombre, then Borrar.
 */
@Composable
internal fun ChatOptions(chat: SavedConversation, actions: SavedChatsActions) {
    val colors = EvangelizaTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val requester = remember(chat.id) { FocusRequester() }
    val armed = actions.opener.armed == chat.id
    DisposableEffect(chat.id) {
        actions.opener.register(chat.id, requester)
        onDispose { actions.opener.unregister(chat.id) }
    }
    val label = stringResource(R.string.saved_chats_options_a11y, chat.title)
    val menuLabel = stringResource(R.string.saved_chats_options_menu_a11y)
    Box(
        modifier = Modifier
            .size(TARGET)
            // A button takes focus in touch mode only when it is told to, and only the one that asked.
            .focusProperties { canFocus = armed }
            .focusRequester(requester)
            .clickable(role = Role.Button) { expanded = true }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_more),
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(ICON)
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.semantics { contentDescription = menuLabel },
            containerColor = colors.surface
        ) {
            OptionItem(R.string.saved_chats_rename, R.drawable.ic_edit) {
                expanded = false
                actions.rows.onRename(chat)
            }
            OptionItem(R.string.saved_chats_delete, R.drawable.ic_trash) {
                expanded = false
                actions.rows.onDelete(DeleteTarget.One(chat.id, chat.title))
            }
        }
    }
}

@Composable
private fun OptionItem(@StringRes text: Int, @DrawableRes icon: Int, onClick: () -> Unit) {
    val colors = EvangelizaTheme.colors
    DropdownMenuItem(
        text = {
            Text(
                text = stringResource(text),
                style = EvangelizaTheme.textStyles.body,
                color = colors.ink
            )
        },
        leadingIcon = {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = colors.ink,
                modifier = Modifier.size(ICON)
            )
        },
        onClick = onClick
    )
}
