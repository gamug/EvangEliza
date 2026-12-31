package io.github.gamug.evangeliza.ui.chats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

// Sizes of the mockup (docs/design/design.css, .switch-row).
private val ROW_HEIGHT = Dp(value = 64f)
private val TRACK_WIDTH = Dp(value = 52f)
private val TRACK_HEIGHT = Dp(value = 32f)
private val TRACK_BORDER = Dp(value = 2f)
private val THUMB = Dp(value = 20f)
private val THUMB_OFF = Dp(value = 6f)
private val THUMB_ON = Dp(value = 26f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)

/** "Guardar historial": the whole row is one switch; the line under the title says what each state means. */
@Composable
internal fun SaveHistoryRow(saving: Boolean, onSaving: (Boolean) -> Unit) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .toggleable(value = saving, role = Role.Switch, onValueChange = onSaving)
            .padding(horizontal = SPACE_LG, vertical = SPACE_SM),
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.saved_chats_switch),
                style = styles.subtitle,
                color = colors.ink
            )
            Text(
                text = stringResource(
                    if (saving) R.string.saved_chats_switch_on else R.string.saved_chats_switch_off
                ),
                style = styles.caption,
                color = colors.muted
            )
        }
        val edge = if (saving) colors.accent else colors.muted
        Box(
            modifier = Modifier
                .size(TRACK_WIDTH, TRACK_HEIGHT)
                .border(TRACK_BORDER, edge, CircleShape)
                .background(if (saving) colors.accent else colors.surface, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = if (saving) THUMB_ON else THUMB_OFF)
                    .size(THUMB)
                    .background(if (saving) colors.onAccent else colors.muted, CircleShape)
            )
        }
    }
}
