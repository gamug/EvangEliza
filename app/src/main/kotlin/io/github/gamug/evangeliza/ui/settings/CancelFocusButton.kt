package io.github.gamug.evangeliza.ui.settings

import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private const val FOCUS_TRIES = 10

private val TARGET = Dp(value = 48f)

/**
 * The Cancelar button of a confirmation dialog: it takes the focus when the dialog shows, so a stray key press keeps
 * what the dialog would delete. Call it inside the dialog window (the slot of a button), where the button exists
 * when focus is asked for. A button that is not [enabled] is drawn muted and takes no tap.
 */
@Composable
internal fun CancelFocusButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = EvangelizaTheme.colors
    val cancelFocus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // The dialog window takes focus a frame after it shows; ask once it has.
        repeat(FOCUS_TRIES) {
            withFrameNanos { }
            if (!focused && cancelFocus.requestFocus()) return@LaunchedEffect
        }
    }
    TextButton(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = TARGET)
            // A button takes focus in touch mode only when it is told to.
            .focusProperties { canFocus = true }
            .focusRequester(cancelFocus)
            .onFocusChanged { focused = it.isFocused },
        enabled = enabled
    ) {
        Text(
            text,
            style = EvangelizaTheme.textStyles.body,
            color = if (enabled) colors.accent else colors.muted
        )
    }
}
