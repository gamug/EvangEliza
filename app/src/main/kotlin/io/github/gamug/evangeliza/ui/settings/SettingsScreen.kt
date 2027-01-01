package io.github.gamug.evangeliza.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.sourceSerif4

internal const val SETTINGS_VERSIONS_ROW_TAG = "settings_row_versions"
internal const val SETTINGS_READING_ROW_TAG = "settings_row_reading"
internal const val SETTINGS_AI_ROW_TAG = "settings_row_ai"
internal const val SETTINGS_PRIVACY_ROW_TAG = "settings_row_privacy"

// Sizes of the mockup (docs/design/settings.html).
private val TOP_BAR_HEIGHT = Dp(value = 56f)
private val ROW_HEIGHT = Dp(value = 56f)
private val BORDER = Dp(value = 1f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private val ICON_SLOT = Dp(value = 24f)

/** S-17, the root list of Ajustes: Versiones, Lectura, IA, then Privacidad. */
@Composable
fun SettingsScreen(
    onOpenVersions: () -> Unit,
    onOpenReading: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = EvangelizaTheme.colors
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg)
            .testTag(TopLevelTab.Ajustes.screenTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TOP_BAR_HEIGHT)
                .padding(horizontal = SPACE_LG),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = EvangelizaTheme.textStyles.title,
                color = colors.ink,
                modifier = Modifier.semantics { heading() }
            )
        }
        HorizontalDivider(thickness = BORDER, color = colors.line)
        SettingsRow(R.string.settings_row_versions, SETTINGS_VERSIONS_ROW_TAG, onOpenVersions) {
            // Decorative: the title names the row.
            Icon(
                painter = painterResource(R.drawable.ic_tab_book),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(ICON_SLOT)
            )
        }
        SettingsRow(R.string.settings_row_reading, SETTINGS_READING_ROW_TAG, onOpenReading) {
            // Decorative: the title names the row.
            Box(modifier = Modifier.size(ICON_SLOT), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.reading_aa),
                    style = EvangelizaTheme.textStyles.title.copy(fontFamily = sourceSerif4),
                    color = colors.accent
                )
            }
        }
        SettingsRow(R.string.settings_row_ai, SETTINGS_AI_ROW_TAG, onOpenAi) {
            // Decorative: the title names the row.
            Icon(
                painter = painterResource(R.drawable.ic_sparkle),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(ICON_SLOT)
            )
        }
        SettingsRow(R.string.settings_row_privacy, SETTINGS_PRIVACY_ROW_TAG, onOpenPrivacy) {
            // Decorative: the title names the row.
            Icon(
                painter = painterResource(R.drawable.ic_info),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(ICON_SLOT)
            )
        }
    }
}

@Composable
private fun SettingsRow(
    @StringRes title: Int,
    tag: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val colors = EvangelizaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = SPACE_LG)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Text(
            text = stringResource(title),
            style = EvangelizaTheme.textStyles.body,
            color = colors.ink,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = SPACE_MD)
        )
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = colors.muted
        )
    }
}
