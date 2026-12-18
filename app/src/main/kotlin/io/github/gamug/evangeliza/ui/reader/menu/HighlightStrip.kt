package io.github.gamug.evangeliza.ui.reader.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.ui.reader.labelRes
import io.github.gamug.evangeliza.ui.reader.of
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

internal const val SWATCH_TAG = "highlight_swatch_"
internal const val SWATCH_REMOVE_TAG = "highlight_swatch_remove"

private val TARGET = Dp(value = 48f)
private val DOT = Dp(value = 30f)
private val RING = Dp(value = 1f)
private val STRIP_PAD_X = Dp(value = 24f)
private val STRIP_PAD_Y = Dp(value = 4f)
private val STRIP_GAP = Dp(value = 8f)

/**
 * The four colors of Resaltar and, while something is highlighted, Quitar. A tap on a color calls
 * [onColor] with it; a tap on Quitar calls it with null. The applied color has a check.
 */
@Composable
internal fun HighlightStrip(applied: AppliedMarks, onColor: (HighlightColor?) -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = STRIP_PAD_X, vertical = STRIP_PAD_Y),
        horizontalArrangement = Arrangement.spacedBy(STRIP_GAP)
    ) {
        HighlightColor.entries.forEach { color ->
            val label = stringResource(color.labelRes)
            Swatch(
                look = SwatchLook(EvangelizaTheme.colors.of(color), label, label),
                tag = SWATCH_TAG + color.code,
                checked = applied.color == color
            ) { onColor(color) }
        }
        if (applied.anyHighlight) {
            val look = SwatchLook(
                fill = EvangelizaTheme.colors.surface,
                label = stringResource(R.string.highlight_remove),
                description = stringResource(R.string.highlight_remove_a11y),
                icon = R.drawable.ic_close
            )
            Swatch(look, SWATCH_REMOVE_TAG, checked = false) { onColor(null) }
        }
    }
}

/** How a swatch looks: its [fill], the [label] under it, what TalkBack says and an [icon]. */
private class SwatchLook(
    val fill: Color,
    val label: String,
    val description: String,
    val icon: Int? = null
)

@Composable
private fun Swatch(look: SwatchLook, tag: String, checked: Boolean, onClick: () -> Unit) {
    val colors = EvangelizaTheme.colors
    Column(
        modifier = Modifier
            .widthIn(min = TARGET)
            .heightIn(min = TARGET)
            .testTag(tag)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                contentDescription = look.description
                selected = checked
                role = Role.RadioButton
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(DOT)
                .background(look.fill, CircleShape)
                .border(RING, colors.muted, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val symbol = if (checked) R.drawable.ic_check else look.icon
            if (symbol != null) {
                Icon(
                    painter = painterResource(symbol),
                    contentDescription = null,
                    tint = if (checked) colors.ink else colors.muted
                )
            }
        }
        Text(text = look.label, style = EvangelizaTheme.textStyles.caption, color = colors.muted)
    }
}
