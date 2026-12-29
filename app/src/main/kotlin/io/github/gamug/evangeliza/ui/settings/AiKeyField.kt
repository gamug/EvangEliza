package io.github.gamug.evangeliza.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentDataType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDataType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.inputText
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

internal const val AI_KEY_FIELD_TAG = "ai_key_field"
internal const val AI_REVEAL_TAG = "ai_key_reveal"

// Sizes of the mockup (docs/design/screens/settings-ai.html).
private val TARGET = Dp(value = 48f)
private val BORDER = Dp(value = 1f)
private val FIELD_RADIUS = Dp(value = 12f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)

/** What the key field shows; [hint] is the text of its placeholder, none when null. */
internal class AiKeyFieldState(
    val text: String,
    val revealed: Boolean,
    val enabled: Boolean,
    @StringRes val hint: Int?
)

/**
 * The key field of S-21: one line, masked unless revealed, with the eye that reveals it. It is
 * excluded from autofill and its spoken text, while masked, is the number of characters.
 */
@Composable
internal fun AiKeyField(
    field: AiKeyFieldState,
    actions: AiKeyActions,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(FIELD_RADIUS)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG)
            .heightIn(min = TARGET)
            .background(colors.surface, shape)
            .border(BORDER, colors.muted, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KeyInput(field, actions.onKeyChange, focusRequester, Modifier.weight(1f))
        RevealToggle(field.revealed, field.enabled, actions.onToggleReveal)
    }
}

@Composable
private fun KeyInput(
    field: AiKeyFieldState,
    onTextChange: (String) -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier
) {
    val colors = EvangelizaTheme.colors
    val focus = LocalFocusManager.current
    val label = stringResource(R.string.ai_field_label)
    val hintText = field.hint?.let { stringResource(it) }.orEmpty()
    val mask = "\u2022".repeat(field.text.length)
    val spoken = if (field.revealed || field.text.isEmpty()) {
        label
    } else {
        pluralStringResource(
            R.plurals.ai_key_chars_a11y,
            field.text.length,
            label,
            field.text.length
        )
    }
    val typed = rememberSyncedTextState(field.text, onTextChange)
    BasicSecureTextField(
        state = typed,
        enabled = field.enabled,
        textStyle = EvangelizaTheme.textStyles.body.copy(color = colors.ink),
        cursorBrush = SolidColor(colors.accent),
        textObfuscationMode = if (field.revealed) {
            TextObfuscationMode.Visible
        } else {
            TextObfuscationMode.Hidden
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        onKeyboardAction = { focus.clearFocus() },
        modifier = modifier
            .focusRequester(focusRequester)
            .testTag(AI_KEY_FIELD_TAG)
            .semantics {
                // A saved key never comes back and the field is never offered to autofill.
                contentDataType = ContentDataType.None
                if (!field.revealed) {
                    contentDescription = spoken
                    // Only a mask of the same length is exposed while the key is hidden.
                    editableText = AnnotatedString(mask)
                    inputText = AnnotatedString(mask)
                }
                if (field.text.isEmpty() && hintText.isNotEmpty()) stateDescription = hintText
            },
        decorator = { inner -> HintDecorator(hintText, field.text.isEmpty(), inner) }
    )
}

// The state-based secure field exposes a masked text to accessibility while hidden.
@Composable
private fun rememberSyncedTextState(text: String, onTextChange: (String) -> Unit): TextFieldState {
    // Not remembered as saveable: the typed key must never reach the saved instance state.
    val typed = remember { TextFieldState(text) }
    val current = rememberUpdatedState(text)
    val onChange = rememberUpdatedState(onTextChange)
    LaunchedEffect(text) {
        if (typed.text.toString() != text) typed.setTextAndPlaceCursorAtEnd(text)
    }
    LaunchedEffect(typed) {
        snapshotFlow { typed.text.toString() }.collect {
            if (it != current.value) onChange.value(it)
        }
    }
    return typed
}

@Composable
private fun HintDecorator(hint: String, empty: Boolean, inner: @Composable () -> Unit) {
    Box(
        modifier = Modifier.padding(horizontal = SPACE_MD),
        contentAlignment = Alignment.CenterStart
    ) {
        if (empty && hint.isNotEmpty()) {
            Text(
                text = hint,
                style = EvangelizaTheme.textStyles.body,
                color = EvangelizaTheme.colors.muted
            )
        }
        inner()
    }
}

@Composable
private fun RevealToggle(revealed: Boolean, enabled: Boolean, onChange: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val label = stringResource(if (revealed) R.string.ai_hide_key else R.string.ai_show_key)
    Box(
        modifier = Modifier
            .size(TARGET)
            .toggleable(
                value = revealed,
                enabled = enabled,
                role = Role.Button,
                onValueChange = { onChange() }
            )
            .semantics { contentDescription = label }
            .testTag(AI_REVEAL_TAG),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(if (revealed) R.drawable.ic_eye_off else R.drawable.ic_eye),
            contentDescription = null,
            tint = if (enabled) colors.ink else colors.muted
        )
    }
}
