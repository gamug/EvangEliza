package io.github.gamug.evangeliza.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

// Sizes of the mockups (docs/design/settings-reading.html, docs/design/settings-versions.html).
private val TOP_BAR_HEIGHT = Dp(value = 56f)
private val TARGET = Dp(value = 48f)
private val BORDER = Dp(value = 1f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_LG = Dp(value = 16f)
private val NOTICE_RADIUS = Dp(value = 12f)
private val NOTICE_ICON = Dp(value = 24f)

/** The top bar of a settings sub-screen: a back button named [backLabel] and the [title]. */
@Composable
internal fun SettingsTopBar(
    @StringRes title: Int,
    @StringRes backLabel: Int,
    onBack: () -> Unit,
    backTag: String
) {
    val colors = EvangelizaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TOP_BAR_HEIGHT)
            .padding(horizontal = SPACE_XS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(TARGET)
                .testTag(backTag)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = stringResource(backLabel),
                tint = colors.ink
            )
        }
        Text(
            text = stringResource(title),
            style = EvangelizaTheme.textStyles.title,
            color = colors.ink,
            modifier = Modifier
                .padding(horizontal = SPACE_SM)
                .semantics { heading() }
        )
    }
    HorizontalDivider(thickness = BORDER, color = colors.line)
}

/**
 * The host of the notices of a settings screen: inverse colours, the action of the notice and,
 * for a [NoticeVisuals] with `error`, an icon.
 */
@Composable
internal fun SettingsNoticeHost(snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    SnackbarHost(hostState = snackbar, modifier = modifier) { data ->
        Snackbar(
            modifier = Modifier.padding(SPACE_LG),
            action = {
                data.visuals.actionLabel?.let { label ->
                    TextButton(onClick = { data.performAction() }) {
                        Text(text = label, color = colors.onInverse)
                    }
                }
            },
            shape = RoundedCornerShape(NOTICE_RADIUS),
            containerColor = colors.inverseSurface,
            contentColor = colors.onInverse
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SPACE_SM)
            ) {
                if ((data.visuals as? NoticeVisuals)?.error == true) {
                    Icon(
                        painter = painterResource(R.drawable.ic_error),
                        contentDescription = null,
                        tint = colors.onInverse,
                        modifier = Modifier.size(NOTICE_ICON)
                    )
                }
                Text(text = data.visuals.message, style = EvangelizaTheme.textStyles.body)
            }
        }
    }
}
