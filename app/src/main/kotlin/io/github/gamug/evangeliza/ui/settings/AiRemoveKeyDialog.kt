package io.github.gamug.evangeliza.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

internal const val AI_DIALOG_TAG = "ai_remove_dialog"
internal const val AI_DIALOG_CANCEL_TAG = "ai_remove_cancel"
internal const val AI_DIALOG_CONFIRM_TAG = "ai_remove_confirm"

private const val FOCUS_TRIES = 10

private val TARGET = Dp(value = 48f)

/**
 * The question before removing the key. Focus starts on Cancelar, so a stray key press keeps the
 * key; [body] is the text of the provider (answer 18).
 */
@Composable
internal fun AiRemoveKeyDialog(@StringRes body: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    val cancelFocus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag(AI_DIALOG_TAG),
        containerColor = colors.surface,
        title = {
            Text(
                text = stringResource(R.string.ai_remove_title),
                style = styles.subtitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() }
            )
        },
        text = { Text(stringResource(body), style = styles.body, color = colors.ink) },
        dismissButton = {
            // Inside the dialog window, so the button exists when focus is asked for.
            LaunchedEffect(Unit) {
                // The dialog window takes focus a frame after it shows; ask once it has.
                repeat(FOCUS_TRIES) {
                    withFrameNanos { }
                    if (!focused && cancelFocus.requestFocus()) return@LaunchedEffect
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = TARGET)
                    // A button takes focus in touch mode only when it is told to.
                    .focusProperties { canFocus = true }
                    .focusRequester(cancelFocus)
                    .onFocusChanged { focused = it.isFocused }
                    .testTag(AI_DIALOG_CANCEL_TAG)
            ) {
                Text(
                    stringResource(R.string.ai_remove_cancel),
                    style = styles.body,
                    color = colors.accent
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = TARGET)
                    .testTag(AI_DIALOG_CONFIRM_TAG)
            ) {
                Text(
                    stringResource(R.string.ai_remove_confirm),
                    style = styles.body,
                    fontWeight = FontWeight.Bold,
                    color = colors.error
                )
            }
        }
    )
}
