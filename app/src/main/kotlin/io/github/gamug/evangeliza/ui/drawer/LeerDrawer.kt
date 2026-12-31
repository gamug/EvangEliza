package io.github.gamug.evangeliza.ui.drawer

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

const val DRAWER_TAB_HISTORY_TAG = "drawer_tab_history"
const val DRAWER_TAB_MARKS_TAG = "drawer_tab_marks"

// Sizes of the mockup (docs/design/history.html).
private val TOP_BAR_HEIGHT = Dp(value = 56f)
private val TARGET = Dp(value = 48f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_LG = Dp(value = 16f)
private val BORDER = Dp(value = 1f)
private val INDICATOR = Dp(value = 2f)

/** The two tabs of the Leer drawer. */
enum class DrawerTab(@StringRes val label: Int, val tag: String) {
    HISTORY(R.string.drawer_tab_history, DRAWER_TAB_HISTORY_TAG),
    MARKS(R.string.drawer_tab_marks, DRAWER_TAB_MARKS_TAG)
}

/**
 * The Leer drawer (S-06, S-07): its head, the tab row, and the [content] of the [tab] shown.
 */
@Composable
fun LeerDrawer(
    tab: DrawerTab,
    onTab: (DrawerTab) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val pane = stringResource(R.string.drawer_pane)
    Column(modifier = modifier.fillMaxSize().semantics { paneTitle = pane }) {
        DrawerHead(stringResource(R.string.drawer_title), onClose)
        HorizontalDivider(thickness = BORDER, color = EvangelizaTheme.colors.line)
        DrawerTabs(tab, onTab)
        content()
    }
}

@Composable
private fun DrawerTabs(tab: DrawerTab, onTab: (DrawerTab) -> Unit) {
    val colors = EvangelizaTheme.colors
    PrimaryTabRow(
        selectedTabIndex = tab.ordinal,
        containerColor = colors.surface,
        contentColor = colors.ink,
        indicator = {
            TabRowDefaults.PrimaryIndicator(
                modifier = Modifier.tabIndicatorOffset(tab.ordinal),
                height = INDICATOR,
                color = colors.accent
            )
        },
        divider = { HorizontalDivider(thickness = BORDER, color = colors.line) }
    ) {
        DrawerTab.entries.forEach { entry ->
            Tab(
                selected = entry == tab,
                onClick = { onTab(entry) },
                modifier = Modifier
                    .heightIn(min = TARGET)
                    .testTag(entry.tag),
                selectedContentColor = colors.accent,
                unselectedContentColor = colors.muted
            ) {
                Text(
                    text = stringResource(entry.label),
                    style = EvangelizaTheme.textStyles.body,
                    modifier = Modifier.padding(horizontal = SPACE_LG)
                )
            }
        }
    }
}

/**
 * The head of a drawer: its [title] as a heading and the Cerrar button. With a [titleFocus] the title can take the
 * focus through it, while [titleCanFocus] is true.
 */
@Composable
internal fun DrawerHead(
    title: String,
    onClose: () -> Unit,
    titleFocus: FocusRequester? = null,
    titleCanFocus: Boolean = false
) {
    val colors = EvangelizaTheme.colors
    val close = stringResource(R.string.drawer_close)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TOP_BAR_HEIGHT)
            .padding(start = SPACE_LG, end = SPACE_XS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = EvangelizaTheme.textStyles.title,
            color = colors.ink,
            modifier = Modifier
                .weight(1f)
                .then(
                    if (titleFocus == null) {
                        Modifier
                    } else {
                        Modifier
                            .focusProperties { canFocus = titleCanFocus }
                            .focusRequester(titleFocus)
                            .focusable()
                    }
                )
                .semantics { heading() }
        )
        Box(
            modifier = Modifier
                .size(TARGET)
                .clickable(role = Role.Button, onClick = onClose)
                .semantics { contentDescription = close },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = null,
                tint = colors.ink
            )
        }
    }
}
