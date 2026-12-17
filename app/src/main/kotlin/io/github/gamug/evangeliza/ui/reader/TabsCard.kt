package io.github.gamug.evangeliza.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

internal const val TABS_CARD_TAG = "tabs_card"
internal const val TABS_CARD_OK_TAG = "tabs_card_ok"

// Sizes of the mockup (docs/design/reader.html).
private val TARGET = Dp(value = 48f)
private val BORDER = Dp(value = 1f)
private val ELEVATION = Dp(value = 2f)
private val RADIUS = Dp(value = 16f)
private val MARGIN_X = Dp(value = 16f)
private val MARGIN_BOTTOM = Dp(value = 10f)
private val PAD_Y = Dp(value = 12f)
private val PAD_X = Dp(value = 14f)

/**
 * S-03: the one-time card above the tab bar. Its only close control is [onDismiss]; it does not
 * react to back.
 */
@Composable
internal fun TabsCard(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    val shape = RoundedCornerShape(RADIUS)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = MARGIN_X, end = MARGIN_X, bottom = MARGIN_BOTTOM)
            .shadow(ELEVATION, shape)
            .background(colors.surface, shape)
            .border(BORDER, colors.line, shape)
            .padding(horizontal = PAD_X, vertical = PAD_Y)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag(TABS_CARD_TAG)
    ) {
        Text(
            text = stringResource(R.string.tabs_card_title),
            style = styles.subtitle,
            color = colors.ink,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(R.string.tabs_card_body),
            style = styles.bodySm,
            color = colors.muted
        )
        Box(
            modifier = Modifier
                .align(Alignment.End)
                .heightIn(min = TARGET)
                .widthIn(min = TARGET)
                .clickable(role = Role.Button, onClick = onDismiss)
                .testTag(TABS_CARD_OK_TAG),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.tabs_card_ok),
                style = styles.body,
                fontWeight = FontWeight.Bold,
                color = colors.accent
            )
        }
    }
}
