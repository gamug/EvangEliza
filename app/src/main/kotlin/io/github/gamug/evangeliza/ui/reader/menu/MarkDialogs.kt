package io.github.gamug.evangeliza.ui.reader.menu

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.reader.inlineRes
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

internal const val REMOVE_DIALOG_TAG = "remove_mark_dialog"
internal const val DISCARD_DIALOG_TAG = "discard_note_dialog"

/**
 * S-10: asks to confirm the removal of a bookmark, a highlight or a note. Focus starts on
 * Cancelar, and back or a tap outside means Cancelar.
 */
@Composable
internal fun RemoveMarkDialog(removal: Removal, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = Modifier.testTag(REMOVE_DIALOG_TAG),
        title = { Text(stringResource(removalTitle(removal))) },
        text = { Text(removalBody(removal)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = colors.onError
                )
            ) { Text(stringResource(R.string.remove_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onCancel, modifier = Modifier.focusRequester(focus)) {
                Text(stringResource(R.string.remove_cancel))
            }
        },
        containerColor = colors.surface
    )
}

/** Asks whether to throw away a note that was changed. Back or a tap outside keeps editing. */
@Composable
internal fun DiscardNoteDialog(onKeep: () -> Unit, onDiscard: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        modifier = Modifier.testTag(DISCARD_DIALOG_TAG),
        title = { Text(stringResource(R.string.note_discard_title)) },
        text = { Text(stringResource(R.string.note_discard_body)) },
        confirmButton = {
            TextButton(onClick = onDiscard) { Text(stringResource(R.string.note_discard)) }
        },
        dismissButton = {
            TextButton(onClick = onKeep) { Text(stringResource(R.string.note_keep_editing)) }
        },
        containerColor = EvangelizaTheme.colors.surface
    )
}

private fun removalTitle(removal: Removal): Int = when (removal) {
    is Removal.Bookmark -> R.string.remove_bookmark_title
    is Removal.Highlight -> R.string.remove_highlight_title
    is Removal.Note -> R.string.remove_note_title
}

@Composable
private fun removalBody(removal: Removal): String = when (removal) {
    is Removal.Bookmark -> stringResource(R.string.remove_bookmark_body, removal.reference)

    is Removal.Highlight -> removal.color?.let {
        stringResource(
            R.string.remove_highlight_body_color,
            removal.reference,
            stringResource(it.inlineRes)
        )
    } ?: stringResource(R.string.remove_highlight_body, removal.reference)

    is Removal.Note -> stringResource(R.string.remove_note_body, removal.reference)
}
