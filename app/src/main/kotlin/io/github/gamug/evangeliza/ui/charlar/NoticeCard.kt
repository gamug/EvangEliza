package io.github.gamug.evangeliza.ui.charlar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

/**
 * S-14 (FR-014): the card "Antes de preguntar" in the slot above the field of an AI mode. The slot scrolls when it
 * would take more than 40 % of the screen. It is not a live region: the Reader meets it while moving to the field.
 */
@Composable
internal fun NoticeCard(onAcknowledge: () -> Unit, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(RADIUS_LG)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG)
            .heightIn(max = slotMaxHeight())
            .background(colors.surface, shape)
            .border(BORDER, colors.muted, shape)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD)
            .testTag(CharlarTags.NOTICE),
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(ICON)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(SPACE_SM)
        ) {
            Text(
                text = stringResource(R.string.charlar_notice_title),
                style = EvangelizaTheme.textStyles.subtitle,
                color = colors.ink,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(R.string.charlar_notice_body),
                style = EvangelizaTheme.textStyles.bodySm,
                color = colors.ink
            )
            Button(
                onClick = onAcknowledge,
                modifier = Modifier
                    .heightIn(min = TARGET)
                    .testTag(CharlarTags.NOTICE_OK),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = stringResource(R.string.charlar_notice_ok),
                    style = EvangelizaTheme.textStyles.body
                )
            }
        }
    }
}
