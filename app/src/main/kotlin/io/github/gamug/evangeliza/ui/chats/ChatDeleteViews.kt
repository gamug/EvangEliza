package io.github.gamug.evangeliza.ui.chats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.settings.CancelFocusButton
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

const val DELETE_DIALOG_TAG = "chat_delete_dialog"
const val DELETE_CANCEL_TAG = "chat_delete_cancel"
const val DELETE_CONFIRM_TAG = "chat_delete_confirm"
const val DELETE_ALL_TAG = "chat_delete_all"
const val DELETE_SPOKEN_TAG = "chat_delete_spoken"

private val TARGET = Dp(value = 48f)
private val ROW_HEIGHT = Dp(value = 64f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private val ICON = Dp(value = 24f)
private val SPOKEN = Dp(value = 1f)

/**
 * The question before a deletion: which chat, or how many (answers 87 and 88). Cancelar has the focus, and Back and a
 * tap outside mean Cancelar. While the deletion runs ([deleting]) both buttons are off and the dialog stays
 * (answer 86).
 */
@Composable
internal fun ChatDeleteDialog(
    asking: DeleteTarget,
    count: Int,
    deleting: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    val all = asking == DeleteTarget.All
    val title = if (all) {
        R.string.saved_chats_delete_all_title
    } else {
        R.string.saved_chats_delete_title
    }
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = Modifier.testTag(DELETE_DIALOG_TAG),
        containerColor = colors.surface,
        title = {
            Text(
                text = stringResource(title),
                style = styles.subtitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = { Text(text = deleteBody(asking, count), style = styles.body, color = colors.ink) },
        dismissButton = {
            CancelFocusButton(
                text = stringResource(R.string.saved_chats_cancel),
                onClick = onCancel,
                modifier = Modifier.testTag(DELETE_CANCEL_TAG),
                enabled = !deleting
            )
        },
        confirmButton = { ConfirmDeleteButton(all, !deleting, onConfirm) }
    )
}

@Composable
private fun deleteBody(asking: DeleteTarget, count: Int): String = when (asking) {
    is DeleteTarget.One ->
        stringResource(R.string.saved_chats_delete_body, asking.title.cutForDialog())

    DeleteTarget.All -> pluralStringResource(R.plurals.saved_chats_delete_all_body, count, count)
}

// The button of the page: filled with the error colour.
@Composable
private fun ConfirmDeleteButton(all: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = EvangelizaTheme.colors
    Button(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = TARGET)
            .testTag(DELETE_CONFIRM_TAG),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.error,
            contentColor = colors.onError,
            disabledContainerColor = colors.line,
            disabledContentColor = colors.muted
        )
    ) {
        Text(
            text = stringResource(
                if (all) R.string.saved_chats_delete_all else R.string.saved_chats_delete
            ),
            style = EvangelizaTheme.textStyles.body,
            fontWeight = FontWeight.Bold
        )
    }
}

/** "Borrar todo": the last row of the footer, in the error colour; [enabled] only when the list is loaded. */
@Composable
internal fun DeleteAllRow(enabled: Boolean, actions: SavedChatsActions) {
    val colors = EvangelizaTheme.colors
    val requester = remember { FocusRequester() }
    DisposableEffect(Unit) {
        actions.opener.register(OpenerFocus.ALL, requester)
        onDispose { actions.opener.unregister(OpenerFocus.ALL) }
    }
    val tint = if (enabled) colors.error else colors.muted
    val armed = actions.opener.armed == OpenerFocus.ALL
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .focusProperties { canFocus = armed }
            .focusRequester(requester)
            .clickable(enabled = enabled, role = Role.Button) {
                actions.opener.opened(OpenerFocus.ALL)
                actions.onDelete(DeleteTarget.All)
            }
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD)
            .testTag(DELETE_ALL_TAG),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_trash),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(ICON)
        )
        Text(
            text = stringResource(R.string.saved_chats_delete_all),
            style = EvangelizaTheme.textStyles.subtitle,
            color = tint,
            modifier = Modifier.padding(start = SPACE_MD)
        )
    }
}

/**
 * What a screen reader says when a deletion ended (answer 89): a node that cannot be seen, which is read when it
 * shows. No notice is drawn, because the change is seen.
 */
@Composable
internal fun DeleteSpoken(announcement: DeleteAnnouncement?) {
    if (announcement == null) return
    val said = stringResource(
        if (announcement.all) {
            R.string.saved_chats_deleted_all_a11y
        } else {
            R.string.saved_chats_deleted_a11y
        }
    )
    Box(
        modifier = Modifier
            .size(SPOKEN)
            .testTag(DELETE_SPOKEN_TAG)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = said
            }
    )
}
