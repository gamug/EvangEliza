package io.github.gamug.evangeliza.ui.reader.menu

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

internal const val VERSE_MENU_ROW_TAG = "verse_menu_row_"

private val ROW_HEIGHT = Dp(value = 56f)
private val ROW_PAD_X = Dp(value = 24f)
private val ROW_PAD_Y = Dp(value = 8f)
private val ICON_GAP = Dp(value = 16f)
private const val DISABLED_ALPHA = 0.45f

/**
 * One action of the verse menu: an icon, the [label], and an optional [subtitle]. A disabled row
 * draws at opacity .45, except the explanation of Añadir a sermón, and TalkBack says it is not
 * available. An applied row has a trailing check.
 */
@Composable
internal fun MenuRow(
    spec: MenuRowSpec,
    label: String,
    subtitle: String?,
    @DrawableRes icon: Int,
    onClick: () -> Unit
) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    val dim = if (spec.enabled) 1f else DISABLED_ALPHA
    val subtitleDim = if (spec.subtitle == RowSubtitle.LATER) 1f else dim
    val description = disabledDescription(spec, label, subtitle)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .testTag(VERSE_MENU_ROW_TAG + spec.id.tag)
            .clickable(enabled = spec.enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                if (description != null) contentDescription = description
            }
            .padding(horizontal = ROW_PAD_X, vertical = ROW_PAD_Y),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.alpha(dim)
        )
        Spacer(Modifier.width(ICON_GAP))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = styles.body,
                color = colors.ink,
                modifier = Modifier.alpha(dim)
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = styles.caption,
                    color = colors.muted,
                    modifier = Modifier.alpha(subtitleDim)
                )
            }
        }
        if (spec.applied) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.ink
            )
        }
    }
}

// What TalkBack reads for a disabled row; an enabled row reads its label and subtitle.
@Composable
private fun disabledDescription(spec: MenuRowSpec, label: String, subtitle: String?): String? =
    when {
        spec.enabled -> null

        spec.id == MenuRowId.SERMON -> stringResource(R.string.verse_menu_sermon_a11y)

        else -> stringResource(R.string.verse_menu_unavailable_a11y, label) +
            subtitle?.let { " $it" }.orEmpty()
    }
