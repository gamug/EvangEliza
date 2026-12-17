package io.github.gamug.evangeliza.ui.settings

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

internal const val SETTINGS_READING_ROW_TAG = "settings_row_reading"

// Sizes of the mockup (docs/design/settings.html).
private val TOP_BAR_HEIGHT = Dp(value = 56f)
private val ROW_HEIGHT = Dp(value = 56f)
private val BORDER = Dp(value = 1f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private val ICON_SLOT = Dp(value = 24f)

/** S-17, the root list of Ajustes. Only Lectura has a screen so far, so it is the only row. */
@Composable
fun SettingsScreen(onOpenReading: () -> Unit, modifier: Modifier = Modifier) {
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
        ReadingRow(onOpenReading)
    }
}

@Composable
private fun ReadingRow(onClick: () -> Unit) {
    val colors = EvangelizaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = SPACE_LG)
            .testTag(SETTINGS_READING_ROW_TAG),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Decorative: the title names the row.
        Box(modifier = Modifier.size(ICON_SLOT), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.reading_aa),
                style = EvangelizaTheme.textStyles.title.copy(fontFamily = sourceSerif4),
                color = colors.accent
            )
        }
        Text(
            text = stringResource(R.string.settings_row_reading),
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
