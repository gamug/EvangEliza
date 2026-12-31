package io.github.gamug.evangeliza.ui.charlar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.flow.drop

private const val MAX_LINES = 5
private val FIELD_RADIUS = RADIUS_MD
private val FIELD_PADDING = Dp(value = 12f)

/**
 * U-4: the compose field and the send button of the mode in [state]. The keyboard action submits;
 * there is no clear button and no autofocus. A draft that arrives from outside puts the cursor at its end.
 */
@Composable
internal fun ComposeField(
    state: CharlarUiState,
    actions: CharlarActions,
    focus: FocusRequester,
    modifier: Modifier = Modifier
) {
    val colors = EvangelizaTheme.colors
    val buscar = state.mode == EffortMode.BUSCAR
    val label =
        stringResource(
            if (buscar) R.string.charlar_field_buscar else R.string.charlar_field_detalle
        )
    val text = rememberTextFieldState(state.draft)
    val onDraftChange by rememberUpdatedState(actions.onDraftChange)
    // The field owns what is typed; only a draft that arrives from another tab replaces it.
    LaunchedEffect(state.arrivals) {
        if (text.text.toString() != state.draft) text.setTextAndPlaceCursorAtEnd(state.draft)
    }
    // The first value is what the field started with: reporting it could overwrite a draft that arrived meanwhile.
    LaunchedEffect(text) {
        snapshotFlow { text.text.toString() }.drop(1).collect { onDraftChange(it) }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bg)
            .padding(start = SPACE_LG, end = SPACE_XS, top = SPACE_SM, bottom = SPACE_SM),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(SPACE_XS)
    ) {
        BasicTextField(
            state = text,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focus)
                .focusProperties { canFocus = !state.drawerOpen }
                .semantics { contentDescription = label }
                .testTag(CharlarTags.FIELD),
            textStyle = EvangelizaTheme.textStyles.body.copy(color = colors.ink),
            keyboardOptions = KeyboardOptions(
                imeAction = if (buscar) ImeAction.Search else ImeAction.Send
            ),
            onKeyboardAction = KeyboardActionHandler { if (state.canSend) actions.onSubmit() },
            lineLimits = TextFieldLineLimits.MultiLine(
                minHeightInLines = 1,
                maxHeightInLines = MAX_LINES
            ),
            cursorBrush = SolidColor(colors.accent),
            decorator = TextFieldDecorator { inner ->
                FieldBox(placeholder(buscar), show = text.text.isEmpty(), inner)
            }
        )
        SendButton(buscar, state.canSend, actions.onSubmit)
    }
}

@Composable
private fun placeholder(buscar: Boolean): String = stringResource(
    if (buscar) R.string.charlar_placeholder_buscar else R.string.charlar_placeholder_detalle
)

@Composable
private fun FieldBox(placeholder: String, show: Boolean, inner: @Composable () -> Unit) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(FIELD_RADIUS)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TARGET)
            .background(colors.surface, shape)
            .border(BORDER, colors.muted, shape)
            .padding(FIELD_PADDING),
        contentAlignment = Alignment.CenterStart
    ) {
        if (show) {
            Text(
                text = placeholder,
                style = EvangelizaTheme.textStyles.body,
                color = colors.muted
            )
        }
        inner()
    }
}

@Composable
private fun SendButton(buscar: Boolean, enabled: Boolean, onSubmit: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val label =
        stringResource(if (buscar) R.string.charlar_send_buscar else R.string.charlar_send_detalle)
    IconButton(
        onClick = onSubmit,
        enabled = enabled,
        modifier = Modifier
            .size(TARGET)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .testTag(CharlarTags.SEND)
    ) {
        Icon(
            painter = painterResource(if (buscar) R.drawable.ic_tab_search else R.drawable.ic_send),
            contentDescription = label,
            tint = colors.accent
        )
    }
}
