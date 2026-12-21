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
private val TARGET = Dp(value = 48f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_XL = Dp(value = 24f)
private val RADIUS = Dp(value = 12f)
private val MESSAGE_ICON = Dp(value = 24f)

/** What the history panel asks of its owner. */
class HistoryActions(val onSelect: (HistoryEntry) -> Unit, val onRetry: () -> Unit)

/** The Historial tab of the Leer drawer (S-06); the head and the tab row come from the drawer. */
@Composable
fun HistoryPanel(state: HistoryUiState, actions: HistoryActions, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        when (state) {
            HistoryUiState.Loading -> HistoryLoading()
            HistoryUiState.Empty -> HistoryEmpty()
            HistoryUiState.Error -> HistoryError(actions.onRetry)
            is HistoryUiState.Loaded -> HistoryList(state, actions.onSelect)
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
