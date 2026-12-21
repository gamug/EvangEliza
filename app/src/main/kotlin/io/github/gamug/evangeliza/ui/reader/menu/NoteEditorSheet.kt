package io.github.gamug.evangeliza.ui.reader.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.reader.CopiedNotice
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.sourceSerif4
import kotlinx.coroutines.delay

internal const val NOTE_EDITOR_TAG = "note_editor"
internal const val NOTE_FIELD_TAG = "note_field"
internal const val NOTE_SAVE_TAG = "note_save"
internal const val NOTE_REMOVE_TAG = "note_remove"

private const val SAVING_DELAY_MILLIS = 300L
private const val QUOTE_LINES = 2
private const val FIELD_LINES = 3
private const val QUOTE_SIZE = 14
private val SHEET_PAD_X = Dp(value = 24f)
private val QUOTE_INDENT = Dp(value = 16f)
private val QUOTE_RULE = Dp(value = 2f)
private val GAP = Dp(value = 12f)
private val SHEET_RADIUS = Dp(value = 24f)
private val ICON_GAP = Dp(value = 8f)
private val ICON_SIZE = Dp(value = 20f)

/** What the note editor asks of its host. */
internal class NoteEditorActions(
    val onSave: (String) -> Unit,
    val onRemove: () -> Unit,
    val onClosed: () -> Unit
)

/**
 * S-09: writes or edits a note on [target]. Guardar needs a changed, not blank text and no save
 * pending; "Guardando…" shows only after 300 ms. Back, the scrim and a swipe ask to discard a
 * changed text. A failed save leaves the text as it was typed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteEditorSheet(
    target: NoteEditorTarget,
    saving: Boolean,
    actions: NoteEditorActions,
    notices: SnackbarHostState
) {
    var text by remember(target) { mutableStateOf(target.body) }
    var askDiscard by remember { mutableStateOf(false) }
    val dirty = text != target.body
    val dirtyNow = rememberUpdatedState(dirty)
    val confirm = remember {
        { value: SheetValue ->
            val keep = value == SheetValue.Hidden && dirtyNow.value
            if (keep) askDiscard = true
            !keep
        }
    }
    val sheetState =
        rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = confirm)
    ModalBottomSheet(
        onDismissRequest = actions.onClosed,
        modifier = Modifier.testTag(NOTE_EDITOR_TAG),
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = SHEET_RADIUS, topEnd = SHEET_RADIUS),
        containerColor = EvangelizaTheme.colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SHEET_PAD_X)
                .navigationBarsPadding()
                .imePadding()
        ) {
            NoteHeading(target)
            NoteField(text) { text = it }
            CopiedNotice(notices)
            NoteButtons(
                state = NoteButtonState(
                    existing = target.noteId != null,
                    canSave = text.isNotBlank() && dirty && !saving,
                    saving = saving
                ),
                onRemove = actions.onRemove,
                onCancel = { if (dirty) askDiscard = true else actions.onClosed() },
                onSave = { actions.onSave(text) }
            )
        }
    }
    if (askDiscard) {
        DiscardNoteDialog(onKeep = { askDiscard = false }, onDiscard = actions.onClosed)
    }
}

@Composable
private fun NoteHeading(target: NoteEditorTarget) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    Text(text = stringResource(R.string.note_title), style = styles.title, color = colors.ink)
    Text(
        text = stringResource(
            R.string.note_reference,
            target.reference,
            target.chapter.version.name
        ),
        style = styles.caption,
        color = colors.muted
    )
    Spacer(Modifier.height(GAP))
    val rule = colors.line
    val rulePx = with(LocalDensity.current) { QUOTE_RULE.toPx() }
    Text(
        text = target.versesText,
        style = styles.bodySm.copy(fontFamily = sourceSerif4, fontSize = QUOTE_SIZE.sp),
        color = colors.ink,
        maxLines = QUOTE_LINES,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .padding(start = QUOTE_INDENT)
            .drawBehind {
                val x = -QUOTE_INDENT.toPx()
                drawLine(rule, Offset(x, 0f), Offset(x, size.height), rulePx)
            }
    )
    Spacer(Modifier.height(GAP))
}

@Composable
private fun NoteField(text: String, onChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    OutlinedTextField(
        value = text,
        onValueChange = onChange,
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focus)
            .testTag(NOTE_FIELD_TAG),
        label = { Text(stringResource(R.string.note_field_label)) },
        placeholder = { Text(stringResource(R.string.note_placeholder)) },
        minLines = FIELD_LINES
    )
    Spacer(Modifier.height(GAP))
}

/** What the buttons of the editor show: a note that exists has Quitar nota. */
private class NoteButtonState(val existing: Boolean, val canSave: Boolean, val saving: Boolean)

@Composable
private fun NoteButtons(
    state: NoteButtonState,
    onRemove: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val colors = EvangelizaTheme.colors
    // "Guardando…" is for a slow save only: a quick one never flashes it.
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(state.saving) {
        slow = false
        if (state.saving) {
            delay(SAVING_DELAY_MILLIS)
            slow = true
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = GAP),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        if (state.existing) {
            TextButton(onClick = onRemove, modifier = Modifier.testTag(NOTE_REMOVE_TAG)) {
                Icon(
                    painter = painterResource(R.drawable.ic_trash),
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.size(ICON_SIZE)
                )
                Spacer(Modifier.width(ICON_GAP))
                Text(stringResource(R.string.note_remove), color = colors.error)
            }
            Spacer(Modifier.weight(1f))
        }
        TextButton(onClick = onCancel) { Text(stringResource(R.string.note_cancel)) }
        Spacer(Modifier.width(ICON_GAP))
        Button(
            onClick = onSave,
            enabled = state.canSave,
            modifier = Modifier.testTag(NOTE_SAVE_TAG),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent
            )
        ) {
            Text(stringResource(if (slow) R.string.note_saving else R.string.note_save))
        }
    }
}
