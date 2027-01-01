package io.github.gamug.evangeliza.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

internal const val PRIVACY_CARD_TAG = "privacy_card"
internal const val PRIVACY_DELETE_ALL_TAG = "privacy_delete_all"

// Sizes of the mockup (docs/design/design.css: .card, .list-h, .list-row).
private val ROW_HEIGHT = Dp(value = 64f)
private val BORDER = Dp(value = 1f)
private val CARD_RADIUS = Dp(value = 16f)
private val ICON = Dp(value = 24f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private const val DISABLED_ALPHA = 0.45f

/** A heading of the page, like the ones of the lists ("Tus datos", "Chats"). */
@Composable
internal fun PrivacyHeading(text: String) {
    Text(
        text = text,
        style = EvangelizaTheme.textStyles.label,
        fontWeight = FontWeight.Bold,
        color = EvangelizaTheme.colors.muted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SPACE_LG, top = SPACE_LG, end = SPACE_LG, bottom = SPACE_XS)
            .semantics { heading() }
    )
}

/**
 * The card of the page: where the data lives and what leaves the device. The sentence about a prédica is not here
 * until WI-050 (answers 49 and 52).
 */
@Composable
internal fun PrivacyCard() {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(CARD_RADIUS)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SPACE_LG, top = SPACE_MD, end = SPACE_LG)
            .background(colors.surface, shape)
            .border(BORDER, colors.muted, shape)
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD)
            .testTag(PRIVACY_CARD_TAG),
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        // Decorative: the text says everything.
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = colors.accent
        )
        Column(modifier = Modifier.weight(1f)) {
            val lines = listOf(
                R.string.privacy_card_local,
                R.string.privacy_card_account,
                R.string.privacy_card_provider,
                R.string.privacy_card_search
            )
            lines.forEach {
                Text(
                    text = stringResource(it),
                    style = EvangelizaTheme.textStyles.bodySm,
                    color = colors.ink
                )
            }
        }
    }
}

/**
 * "Borrar todo" in the error colour. The line under it counts the chats; it is left out while the count is read and
 * when the read failed. The row is drawn at 45 % and takes no tap unless [enabled].
 */
@Composable
internal fun PrivacyDeleteAllRow(chats: PrivacyChats, enabled: Boolean, onClick: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .padding(horizontal = SPACE_LG, vertical = SPACE_SM)
            .testTag(PRIVACY_DELETE_ALL_TAG),
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_trash),
            contentDescription = null,
            tint = colors.error,
            modifier = Modifier.size(ICON)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.saved_chats_delete_all),
                style = styles.subtitle,
                color = colors.error
            )
            val count = chats.countLine()
            if (count != null) Text(text = count, style = styles.caption, color = colors.muted)
        }
    }
}

// Singular when there is one chat (answer 88's rule, used here for Borrar todo too).
@Composable
private fun PrivacyChats.countLine(): String? {
    if (this !is PrivacyChats.Counted) return null
    return if (count > 0) {
        pluralStringResource(R.plurals.privacy_delete_all_count, count, count)
    } else {
        stringResource(R.string.privacy_delete_all_none)
    }
}
