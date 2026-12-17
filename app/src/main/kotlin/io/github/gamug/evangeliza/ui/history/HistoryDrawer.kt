package io.github.gamug.evangeliza.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.reading.HistoryEntry
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

// Sizes of the mockup (docs/design/history.html).
private val TOP_BAR_HEIGHT = Dp(value = 56f)
private val TARGET = Dp(value = 48f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_LG = Dp(value = 16f)
private val SPACE_XL = Dp(value = 24f)
private val BORDER = Dp(value = 1f)
private val RADIUS = Dp(value = 12f)
private val MESSAGE_ICON = Dp(value = 24f)

/** What the history panel asks of its owner. */
class HistoryActions(
    val onClose: () -> Unit,
    val onSelect: (HistoryEntry) -> Unit,
    val onRetry: () -> Unit
)

/**
 * The content of the Leer drawer (S-06). It holds the Historial panel only: the tab row comes
 * with the bookmarks and notes (S-07).
 */
@Composable
fun HistoryDrawer(state: HistoryUiState, actions: HistoryActions, modifier: Modifier = Modifier) {
    val pane = stringResource(R.string.drawer_pane)
    Column(modifier = modifier.fillMaxSize().semantics { paneTitle = pane }) {
        DrawerHead(actions.onClose)
        HorizontalDivider(thickness = BORDER, color = EvangelizaTheme.colors.line)
        when (state) {
            HistoryUiState.Loading -> HistoryLoading()
            HistoryUiState.Empty -> HistoryEmpty()
            HistoryUiState.Error -> HistoryError(actions.onRetry)
            is HistoryUiState.Loaded -> HistoryList(state, actions.onSelect)
        }
    }
}

@Composable
private fun DrawerHead(onClose: () -> Unit) {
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
            text = stringResource(R.string.drawer_title),
            style = EvangelizaTheme.textStyles.title,
            color = colors.ink,
            modifier = Modifier
                .weight(1f)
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

@Composable
private fun HistoryList(state: HistoryUiState.Loaded, onSelect: (HistoryEntry) -> Unit) {
    val rows = rememberHistoryRows(state)
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        rows.forEach { section ->
            item(key = "group-${section.group}") { GroupHeader(section.group) }
            items(section.rows, key = { it.key }) { row ->
                HistoryRow(row, state.versionName) { onSelect(row.entry) }
            }
        }
    }
}

@Composable
private fun HistoryEmpty() {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(SPACE_XL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SPACE_SM, Alignment.CenterVertically)
    ) {
        Text(
            text = stringResource(R.string.history_empty_title),
            style = styles.subtitle,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.history_empty_body),
            style = styles.body,
            color = colors.muted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun HistoryError(onRetry: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(SPACE_XL)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SPACE_SM, Alignment.CenterVertically)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_error),
            contentDescription = null,
            tint = colors.error,
            modifier = Modifier.size(MESSAGE_ICON)
        )
        Text(
            text = stringResource(R.string.history_error),
            style = styles.subtitle,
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
                text = stringResource(R.string.history_retry),
                style = styles.body,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
