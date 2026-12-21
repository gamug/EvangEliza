package io.github.gamug.evangeliza.ui.picker

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

// Sizes of the mockup (docs/design/picker.html).
private val TARGET = Dp(value = 48f)
private val BORDER = Dp(value = 1f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
internal val PILL_RADIUS = Dp(value = 12f)

@Composable
internal fun BookPill(name: String, current: Boolean, onClick: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val style = EvangelizaTheme.textStyles.bodySm
    val description = if (current) name + stringResource(R.string.picker_current) else name
    Pill(RoundedCornerShape(PILL_RADIUS), current, description, onClick) {
        Text(
            text = name,
            style = style.copy(hyphens = Hyphens.Auto),
            color = if (current) colors.onAccent else colors.ink,
            fontWeight = if (current) FontWeight.Bold else style.fontWeight,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun NumberPill(number: Int, description: String, onClick: () -> Unit) {
    Pill(CircleShape, current = false, description, onClick) {
        Text(
            text = number.toString(),
            style = EvangelizaTheme.textStyles.body,
            color = EvangelizaTheme.colors.ink
        )
    }
}

@Composable
private fun Pill(
    shape: Shape,
    current: Boolean,
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = EvangelizaTheme.colors
    Box(
        modifier = Modifier
            .heightIn(min = TARGET)
            .clip(shape)
            .background(if (current) colors.accent else colors.surface)
            .border(BORDER, if (current) colors.accent else colors.line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = SPACE_SM, vertical = SPACE_XS),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
