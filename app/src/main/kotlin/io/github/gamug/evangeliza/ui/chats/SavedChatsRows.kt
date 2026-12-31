package io.github.gamug.evangeliza.ui.chats

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import io.github.gamug.evangeliza.ui.charlar.labelRes
import io.github.gamug.evangeliza.ui.history.HistoryGroup
import io.github.gamug.evangeliza.ui.history.historyTime
import io.github.gamug.evangeliza.ui.history.historyTimeSpoken
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import java.time.ZoneId

// Sizes of the mockup (docs/design/screens/saved-chats.html).
private val ROW_HEIGHT = Dp(value = 64f)
private val SPACE_XS = Dp(value = 2f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private const val TITLE_LINES = 2

/**
 * A saved chat: its title (two lines at most), the mode under it and the time at the top right. The open chat has the
 * selection background, a bold title and is read as "Chat abierto.". The options button is outside the merged row, so
 * the row is still one line for a screen reader.
 */
@Composable
internal fun SavedChatRow(
    chat: SavedConversation,
    group: HistoryGroup,
    zone: ZoneId,
    open: Boolean,
    actions: SavedChatsActions
) {
    val styles = EvangelizaTheme.textStyles
    val colors = EvangelizaTheme.colors
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val time = historyTime(group, chat.updatedAt, zone, is24Hour)
    val mode = if (chat.modeKnown) stringResource(chat.mode.labelRes) else null
    val spoken = historyTimeSpoken(group, chat.updatedAt, zone, is24Hour)
    val description = rowDescription(chat, mode, group, spoken, open)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (open) colors.selection else colors.surface),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = ROW_HEIGHT)
                .clickable(role = Role.Button) { actions.onOpen(chat.id) }
                .padding(start = SPACE_LG, top = SPACE_SM, bottom = SPACE_SM)
                .semantics(mergeDescendants = true) {
                    selected = open
                    contentDescription = description
                },
            horizontalArrangement = Arrangement.spacedBy(SPACE_MD),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(SPACE_XS)
            ) {
                Text(
                    text = chat.title,
                    style = styles.subtitle,
                    fontWeight = if (open) FontWeight.Bold else null,
                    color = colors.ink,
                    maxLines = TITLE_LINES,
                    overflow = TextOverflow.Ellipsis
                )
                if (mode != null) Text(text = mode, style = styles.caption, color = colors.muted)
            }
            Text(text = time, style = styles.caption, color = colors.muted)
        }
        ChatOptions(chat, actions)
    }
}

// What a screen reader says: "Chat abierto." for the open row, the title, the mode, then the time in words.
@Composable
private fun rowDescription(
    chat: SavedConversation,
    mode: String?,
    group: HistoryGroup,
    spoken: String,
    open: Boolean
): String {
    val head = listOfNotNull(chat.title, mode).joinToString(", ")
    val line = when (group) {
        HistoryGroup.TODAY -> stringResource(R.string.history_row_today_a11y, head, spoken)
        HistoryGroup.YESTERDAY -> stringResource(R.string.history_row_yesterday_a11y, head, spoken)
        else -> stringResource(R.string.history_row_week_a11y, head, spoken)
    }
    return if (open) "${stringResource(R.string.saved_chats_open)} $line" else line
}
