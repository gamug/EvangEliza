package io.github.gamug.evangeliza.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

// Sizes of the mockup tab bar (docs/design/reader.html).
private val TAB_BAR_HEIGHT = Dp(value = 64f)
private val DIVIDER_THICKNESS = Dp(value = 1f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_2XS = Dp(value = 2f)

@Composable
fun EvangelizaTabBar(
    selected: TopLevelTab?,
    onSelect: (TopLevelTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = EvangelizaTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        HorizontalDivider(thickness = DIVIDER_THICKNESS, color = colors.line)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = TAB_BAR_HEIGHT)
                .selectableGroup()
        ) {
            TopLevelTab.entries.forEach { tab ->
                TabItem(
                    tab = tab,
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
                    modifier = Modifier.weight(weight = 1f)
                )
            }
        }
    }
}

@Composable
private fun TabItem(
    tab: TopLevelTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    val color = if (selected) colors.accent else colors.muted
    Column(
        modifier = modifier
            .heightIn(min = TAB_BAR_HEIGHT)
            .testTag(tab.tabTag)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(vertical = SPACE_XS, horizontal = SPACE_2XS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(
            space = SPACE_2XS,
            alignment = Alignment.CenterVertically
        )
    ) {
        // Decorative: the label names the tab.
        Icon(painter = painterResource(tab.iconRes), contentDescription = null, tint = color)
        Text(
            text = stringResource(tab.labelRes),
            style = if (selected) styles.labelActive else styles.label,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
