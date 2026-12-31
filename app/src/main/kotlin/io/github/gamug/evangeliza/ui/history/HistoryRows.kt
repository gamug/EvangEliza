package io.github.gamug.evangeliza.ui.history

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.reading.HistoryEntry
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.sourceSerif4
import java.time.ZoneId

// Sizes of the mockup (docs/design/history.html).
private val ROW_HEIGHT = Dp(value = 64f)
private val GROUP_HEIGHT = Dp(value = 48f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_LG = Dp(value = 16f)
private val SKELETON_RADIUS = Dp(value = 4f)
private val SKELETON_LINE = Dp(value = 14f)
private val INFO_ICON = Dp(value = 18f)
private const val SNIPPET_LINES = 2
private const val SNIPPET_SP = 14
private const val SKELETON_ROWS = 5
private const val SKELETON_SHORT = 0.4f

/** One row to draw: its entry, the group it is in, and the zone its time is shown in. */
internal class HistoryRowModel(val entry: HistoryEntry, val group: HistoryGroup, val zone: ZoneId) {
    val key: String get() = "${entry.ref.book}-${entry.ref.chapter}"
}

internal class HistoryRowSection(val group: HistoryGroup, val rows: List<HistoryRowModel>)

@Composable
internal fun rememberHistoryRows(state: HistoryUiState.Loaded): List<HistoryRowSection> =
    remember(state) {
        state.sections.map { section ->
            HistoryRowSection(
                section.group,
                section.entries.map { HistoryRowModel(it, section.group, state.zone) }
            )
        }
    }

@Composable
internal fun GroupHeader(group: HistoryGroup) {
    val label = when (group) {
        HistoryGroup.TODAY -> R.string.history_today
        HistoryGroup.YESTERDAY -> R.string.history_yesterday
        HistoryGroup.THIS_WEEK -> R.string.history_week
        HistoryGroup.OLDER -> R.string.history_older
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = GROUP_HEIGHT)
            .padding(horizontal = SPACE_LG),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = stringResource(label),
            style = EvangelizaTheme.textStyles.label,
            color = EvangelizaTheme.colors.muted,
            modifier = Modifier.semantics { heading() }
        )
    }
}

/** A row: the reference and time, then the snippet or the note that the version lacks it. */
@Composable
internal fun HistoryRow(row: HistoryRowModel, versionName: String, onClick: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    val entry = row.entry
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val reference = referenceOf(entry)
    val time = historyTime(row.group, entry.visitedAt, row.zone, is24Hour)
    val spoken = historyTimeSpoken(row.group, entry.visitedAt, row.zone, is24Hour)
    val description = when {
        entry.snippet == null -> stringResource(
            R.string.history_row_missing_a11y,
            reference,
            versionName
        )

        row.group == HistoryGroup.TODAY -> stringResource(
            R.string.history_row_today_a11y,
            reference,
            spoken
        )

        row.group == HistoryGroup.YESTERDAY ->
            stringResource(R.string.history_row_yesterday_a11y, reference, spoken)

        else -> stringResource(R.string.history_row_week_a11y, reference, spoken)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = SPACE_LG, vertical = SPACE_SM)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(SPACE_XS)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = reference,
                style = styles.body,
                color = colors.ink,
                modifier = Modifier.weight(1f)
            )
            Text(text = time, style = styles.caption, color = colors.muted)
        }
        Snippet(entry.snippet, versionName)
    }
}

@Composable
private fun Snippet(snippet: String?, versionName: String) {
    val colors = EvangelizaTheme.colors
    if (snippet == null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_info),
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(INFO_ICON)
            )
            Text(
                text = stringResource(R.string.history_not_in_version, versionName),
                style = EvangelizaTheme.textStyles.bodySm,
                color = colors.muted,
                modifier = Modifier.padding(start = SPACE_SM)
            )
        }
    } else {
        // A fixed 14 sp: the reading size changes the reader behind the drawer, not the list.
        Text(
            text = snippet,
            style = EvangelizaTheme.textStyles.bodySm.copy(
                fontFamily = sourceSerif4,
                fontSize = SNIPPET_SP.sp
            ),
            color = colors.muted,
            maxLines = SNIPPET_LINES,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun referenceOf(entry: HistoryEntry): String {
    val name = entry.bookName ?: stringResource(R.string.picker_unknown_book, entry.ref.book)
    val verse = entry.verse?.let { ":$it" }.orEmpty()
    return "$name ${entry.ref.chapter}$verse"
}

/** Five skeleton rows while the history is read. */
@Composable
internal fun HistoryLoading() {
    val description = stringResource(R.string.history_loading_a11y)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(SPACE_LG)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(SPACE_LG)
    ) {
        repeat(SKELETON_ROWS) {
            Column(verticalArrangement = Arrangement.spacedBy(SPACE_SM)) {
                SkeletonBlock(Modifier.width(SKELETON_WIDTH))
                SkeletonBlock(Modifier.fillMaxWidth())
                SkeletonBlock(Modifier.fillMaxWidth(SKELETON_SHORT))
            }
        }
    }
}

private val SKELETON_WIDTH = Dp(value = 120f)

@Composable
internal fun SkeletonBlock(modifier: Modifier) {
    Box(
        modifier
            .height(SKELETON_LINE)
            .background(EvangelizaTheme.colors.line, RoundedCornerShape(SKELETON_RADIUS))
    )
}
