package io.github.gamug.evangeliza.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.settings.ReadingTheme
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.sourceSerif4
import io.github.gamug.evangeliza.ui.theme.toAppTheme

internal const val THEME_CHOICE_TAG_PREFIX = "reading_theme_"

// Sizes of the mockup (docs/design/settings-reading.html).
private val CARD_HEIGHT = Dp(value = 72f)
private val CARD_RADIUS = Dp(value = 16f)
private val BORDER = Dp(value = 1f)
private val BORDER_CHECKED = Dp(value = 2f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val CHECK_SIZE = Dp(value = 18f)
private const val SAMPLE_SP = 22

/**
 * One card of the theme radio group (S-19). It is drawn in its own theme, so it always shows
 * that theme's background and ink; the checked one has a 2 dp accent border and a check.
 */
@Composable
internal fun ThemeChoice(
    theme: ReadingTheme,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    EvangelizaTheme(theme = theme.toAppTheme()) {
        val colors = EvangelizaTheme.colors
        val shape = RoundedCornerShape(CARD_RADIUS)
        val border = if (selected) BORDER_CHECKED to colors.accent else BORDER to colors.muted
        Box(
            modifier = modifier
                .heightIn(min = CARD_HEIGHT)
                .background(colors.bg, shape)
                .border(border.first, border.second, shape)
                .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
                .testTag(THEME_CHOICE_TAG_PREFIX + theme.code)
                .padding(SPACE_SM)
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SPACE_XS)
            ) {
                // Decorative: the name below says which theme the card is.
                Text(
                    text = stringResource(R.string.reading_aa),
                    style = EvangelizaTheme.textStyles.body.copy(
                        fontFamily = sourceSerif4,
                        fontSize = SAMPLE_SP.sp
                    ),
                    color = colors.ink,
                    modifier = Modifier.clearAndSetSemantics {}
                )
                Text(
                    text = stringResource(themeName(theme)),
                    style = EvangelizaTheme.textStyles.body,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = colors.ink
                )
            }
            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(CHECK_SIZE)
                )
            }
        }
    }
}

@StringRes
private fun themeName(theme: ReadingTheme): Int = when (theme) {
    ReadingTheme.LIGHT -> R.string.reading_theme_light
    ReadingTheme.DARK -> R.string.reading_theme_dark
    ReadingTheme.SEPIA -> R.string.reading_theme_sepia
}
