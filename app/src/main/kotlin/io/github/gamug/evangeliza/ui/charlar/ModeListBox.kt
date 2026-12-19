package io.github.gamug.evangeliza.ui.charlar

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private val OPTION_MIN_HEIGHT = Dp(value = 56f)
private val MENU_MIN_WIDTH = Dp(value = 280f)
private val MENU_MAX_WIDTH = Dp(value = 360f)
private const val DISABLED_ALPHA = 0.45f

@get:StringRes
internal val EffortMode.labelRes: Int
    get() = when (this) {
        EffortMode.BUSCAR -> R.string.charlar_mode_buscar
        EffortMode.BUSCAR_EN_DETALLE -> R.string.charlar_mode_detalle
        EffortMode.PENSAMIENTO_PROFUNDO -> R.string.charlar_mode_profundo
    }

@get:StringRes
private val EffortMode.descriptionRes: Int
    get() = when (this) {
        EffortMode.BUSCAR -> R.string.charlar_mode_buscar_desc
        EffortMode.BUSCAR_EN_DETALLE -> R.string.charlar_mode_detalle_desc
        EffortMode.PENSAMIENTO_PROFUNDO -> R.string.charlar_mode_profundo_desc
    }

private val EffortMode.tag: String
    get() = when (this) {
        EffortMode.BUSCAR -> CharlarTags.MODE_BUSCAR
        EffortMode.BUSCAR_EN_DETALLE -> CharlarTags.MODE_DETALLE
        EffortMode.PENSAMIENTO_PROFUNDO -> CharlarTags.MODE_PROFUNDO
    }

/** U-2: the 48 dp button of the current mode and the popup with the three modes, opening upwards. */
@Composable
internal fun ModeListBox(
    mode: EffortMode,
    onSelect: (EffortMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val close: () -> Unit = {
        open = false
        focus.requestFocus()
    }
    Box(modifier = modifier.padding(start = SPACE_LG, end = SPACE_XS, bottom = SPACE_SM)) {
        ModeButton(mode, open, focus) { open = it }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { close() },
            modifier = Modifier
                .widthIn(min = MENU_MIN_WIDTH, max = MENU_MAX_WIDTH)
                .testTag(CharlarTags.MODE_MENU),
            containerColor = EvangelizaTheme.colors.surface,
            shape = RoundedCornerShape(RADIUS_MD)
        ) {
            Column(modifier = Modifier.selectableGroup()) {
                EffortMode.entries.forEach { option ->
                    ModeOption(option, selected = option == mode) {
                        // The row that is not available yet changes nothing and keeps the menu open.
                        if (option.selectable) {
                            onSelect(option)
                            close()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeButton(
    mode: EffortMode,
    open: Boolean,
    focus: FocusRequester,
    onOpenChange: (Boolean) -> Unit
) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(RADIUS_MD)
    val description = stringResource(
        R.string.charlar_mode_button,
        stringResource(mode.labelRes)
    )
    Row(
        modifier = Modifier
            .heightIn(min = TARGET)
            .widthIn(min = TARGET)
            .background(colors.surface, shape)
            .border(BORDER, colors.muted, shape)
            .focusRequester(focus)
            .clickable(role = Role.DropdownList) { onOpenChange(!open) }
            .semantics {
                contentDescription = description
                if (open) {
                    collapse {
                        onOpenChange(false)
                        true
                    }
                } else {
                    expand {
                        onOpenChange(true)
                        true
                    }
                }
            }
            .padding(horizontal = SPACE_MD)
            .testTag(CharlarTags.MODE_BUTTON),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SPACE_XS)
    ) {
        Text(
            text = stringResource(mode.labelRes),
            style = EvangelizaTheme.textStyles.label,
            color = colors.ink
        )
        Icon(
            painter = painterResource(R.drawable.ic_chevron_down),
            contentDescription = null,
            tint = colors.ink,
            modifier = Modifier.size(ICON_SMALL)
        )
    }
}

@Composable
private fun ModeOption(mode: EffortMode, selected: Boolean, onClick: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    val unavailable = stringResource(R.string.charlar_mode_profundo_unavailable)
    val semantics = if (mode.selectable) {
        Modifier
    } else {
        Modifier.semantics {
            disabled()
            contentDescription = unavailable
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = OPTION_MIN_HEIGHT)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .then(semantics)
            .padding(horizontal = SPACE_LG, vertical = SPACE_SM)
            .testTag(mode.tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(SPACE_2XS)
        ) {
            val weight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            Text(
                text = stringResource(mode.labelRes),
                style = styles.body.copy(fontWeight = weight),
                color = colors.ink,
                modifier = Modifier.alpha(if (mode.selectable) 1f else DISABLED_ALPHA)
            )
            Text(
                text = stringResource(mode.descriptionRes),
                style = styles.caption,
                color = colors.muted
            )
        }
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.accent
            )
        }
    }
}
