package io.github.gamug.evangeliza.ui.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

const val RENAME_FIELD_TAG = "chat_rename_field"
const val RENAME_SAVE_TAG = "chat_rename_save"
const val RENAME_CANCEL_TAG = "chat_rename_cancel"

private val TARGET = Dp(value = 48f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private val RADIUS = Dp(value = 12f)
private val BORDER = Dp(value = 1f)
private const val DISABLED_ALPHA = 0.4f

/**
 * The row of the chat whose name is changed (answers 94 to 99): the label, the field with the name, Guardar nombre and
 * Cancelar el cambio de nombre. The keyboard opens at once with the cursor at the end, and Listo saves. While the
 * name is saved every control is off; Guardar nombre is also off while the field is empty.
 */
@Composable
internal fun ChatRenameRow(session: RenameSession, rows: RowActions) {
    val colors = EvangelizaTheme.colors
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(session.id) {
        withFrameNanos { }
        focus.requestFocus()
        keyboard?.show()
    }
    val label = stringResource(R.string.saved_chats_rename_label)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SPACE_LG, end = SPACE_XS, top = SPACE_SM, bottom = SPACE_SM),
        verticalArrangement = Arrangement.spacedBy(SPACE_XS)
    ) {
        Text(text = label, style = EvangelizaTheme.textStyles.caption, color = colors.muted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                state = session.field,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus)
                    .semantics { contentDescription = label }
                    .testTag(RENAME_FIELD_TAG),
                enabled = !session.saving,
                textStyle = EvangelizaTheme.textStyles.body.copy(color = colors.ink),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = KeyboardActionHandler { rows.onSave() },
                lineLimits = TextFieldLineLimits.SingleLine,
                cursorBrush = SolidColor(colors.accent),
                decorator = TextFieldDecorator { inner -> NameBox(inner) }
            )
            RenameButton(
                icon = R.drawable.ic_check,
                label = stringResource(R.string.saved_chats_rename_save),
                enabled = session.canSave(),
                tag = RENAME_SAVE_TAG,
                onClick = rows.onSave
            )
            RenameButton(
                icon = R.drawable.ic_close,
                label = stringResource(R.string.saved_chats_rename_cancel),
                enabled = !session.saving,
                tag = RENAME_CANCEL_TAG,
                onClick = rows.onCancel
            )
        }
    }
}

@Composable
private fun NameBox(inner: @Composable () -> Unit) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(RADIUS)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TARGET)
            .background(colors.surface, shape)
            .border(BORDER, colors.muted, shape)
            .padding(SPACE_MD),
        contentAlignment = Alignment.CenterStart
    ) {
        inner()
    }
}

@Composable
private fun RenameButton(
    icon: Int,
    label: String,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(TARGET)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .testTag(tag)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = label,
            tint = EvangelizaTheme.colors.accent
        )
    }
}
