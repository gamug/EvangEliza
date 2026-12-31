package io.github.gamug.evangeliza.ui.chats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.history.SkeletonBlock
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private val TARGET = Dp(value = 48f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_LG = Dp(value = 16f)
private val SPACE_XL = Dp(value = 24f)
private val RADIUS = Dp(value = 12f)
private val ICON = Dp(value = 24f)
private const val PLACEHOLDER_ROWS = 3
private const val PLACEHOLDER_TITLE = 0.8f
private const val PLACEHOLDER_MODE = 0.3f

/** No saved chats; the line under the title says why when the switch is off (answer 83). */
@Composable
internal fun SavedChatsEmpty(saving: Boolean) {
    val styles = EvangelizaTheme.textStyles
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(SPACE_XL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SPACE_SM)
    ) {
        Text(
            text = stringResource(R.string.saved_chats_empty_title),
            style = styles.subtitle,
            color = EvangelizaTheme.colors.ink,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(
                if (saving) R.string.saved_chats_empty_body else R.string.saved_chats_empty_off
            ),
            style = styles.body,
            color = EvangelizaTheme.colors.muted,
            textAlign = TextAlign.Center
        )
    }
}

/** The list could not be read: the message and "Reintentar". */
@Composable
internal fun SavedChatsError(onRetry: () -> Unit) {
    val colors = EvangelizaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(SPACE_XL)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SPACE_SM)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_error),
            contentDescription = null,
            tint = colors.error,
            modifier = Modifier.size(ICON)
        )
        Text(
            text = stringResource(R.string.saved_chats_error),
            style = EvangelizaTheme.textStyles.subtitle,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = TARGET),
            shape = RoundedCornerShape(RADIUS),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent
            )
        ) {
            Text(
                text = stringResource(R.string.charlar_retry),
                style = EvangelizaTheme.textStyles.body,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Three placeholder rows while the list is read, read by a screen reader as one line. */
@Composable
internal fun SavedChatsPlaceholders() {
    val description = stringResource(R.string.saved_chats_loading_a11y)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(SPACE_LG)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(SPACE_LG)
    ) {
        repeat(PLACEHOLDER_ROWS) {
            Column(verticalArrangement = Arrangement.spacedBy(SPACE_SM)) {
                SkeletonBlock(Modifier.fillMaxWidth(PLACEHOLDER_TITLE))
                SkeletonBlock(Modifier.fillMaxWidth(PLACEHOLDER_MODE))
            }
        }
    }
}
