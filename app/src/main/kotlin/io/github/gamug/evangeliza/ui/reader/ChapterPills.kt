package io.github.gamug.evangeliza.ui.reader

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

// Sizes of the mockup (docs/design/reader.html).
private val TARGET = Dp(value = 48f)
private val BORDER = Dp(value = 1f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_LG = Dp(value = 16f)
private val HEADING_GAP = Dp(value = 14f)
private const val DISABLED_ALPHA = 0.45f

private class PillSpec(
    val label: String,
    val description: String,
    @DrawableRes val icon: Int,
    val iconLeads: Boolean,
    val enabled: Boolean
)

/** Previous and next, which stay inside the book. */
@Composable
internal fun ChapterPills(chapter: Chapter, actions: ReaderActions) {
    val chapters = stringResource(R.string.reader_chapters)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = HEADING_GAP)
            .semantics { contentDescription = chapters },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val name = chapter.book.name
        Pill(
            spec = PillSpec(
                label = stringResource(R.string.reader_previous),
                description = if (chapter.hasPrevious) {
                    stringResource(R.string.reader_previous_a11y, "$name ${chapter.number - 1}")
                } else {
                    stringResource(R.string.reader_previous_a11y_none)
                },
                icon = R.drawable.ic_chevron_left,
                iconLeads = true,
                enabled = chapter.hasPrevious
            ),
            onClick = actions.onPrevious,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(Modifier.width(SPACE_SM))
        Pill(
            spec = PillSpec(
                label = stringResource(R.string.reader_next),
                description = if (chapter.hasNext) {
                    stringResource(R.string.reader_next_a11y, "$name ${chapter.number + 1}")
                } else {
                    stringResource(R.string.reader_next_a11y_none)
                },
                icon = R.drawable.ic_chevron_right,
                iconLeads = false,
                enabled = chapter.hasNext
            ),
            onClick = actions.onNext,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun Pill(spec: PillSpec, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    Row(
        modifier = modifier
            .heightIn(min = TARGET)
            .widthIn(min = TARGET)
            .alpha(if (spec.enabled) 1f else DISABLED_ALPHA)
            .clip(CircleShape)
            .background(colors.surface)
            .border(BORDER, colors.line, CircleShape)
            .clickable(enabled = spec.enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = spec.description }
            .padding(horizontal = SPACE_LG, vertical = SPACE_SM),
        horizontalArrangement = Arrangement.spacedBy(SPACE_XS, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (spec.iconLeads) PillIcon(spec.icon)
        Text(text = spec.label, style = EvangelizaTheme.textStyles.body, color = colors.ink)
        if (!spec.iconLeads) PillIcon(spec.icon)
    }
}

@Composable
private fun PillIcon(@DrawableRes icon: Int) {
    // Decorative: the pill is named by its description.
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = EvangelizaTheme.colors.ink
    )
}
