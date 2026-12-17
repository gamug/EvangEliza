package io.github.gamug.evangeliza.ui.settings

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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.bible.Coverage
import io.github.gamug.evangeliza.domain.versions.InstalledVersion
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

// Sizes of the mockup (docs/design/settings-versions.html).
private val ROW_HEIGHT = Dp(value = 96f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private val DOT_SLOT = Dp(value = 24f)
private val DOT_RING = Dp(value = 20f)
private val DOT_CORE = Dp(value = 10f)
private val RING_WIDTH = Dp(value = 2f)
private val SPINNER_WIDTH = Dp(value = 2f)

/**
 * One version: its name, its coverage and its license note in full. [loading] swaps the radio
 * dot for a spinner; [enabled] is false while any switch is under way.
 */
@Composable
internal fun VersionRow(
    version: InstalledVersion,
    checked: Boolean,
    loading: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit
) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT)
            .selectable(
                selected = checked,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onSelect
            )
            .testTag(VERSION_ROW_TAG_PREFIX + version.info.code)
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD),
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        RadioDot(checked, loading)
        Column(verticalArrangement = Arrangement.spacedBy(SPACE_XS)) {
            Text(
                text = version.info.name,
                style = styles.subtitle,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                color = colors.ink
            )
            if (loading) {
                Text(
                    text = stringResource(R.string.versions_loading),
                    style = styles.caption,
                    color = colors.accent,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            Text(
                text = stringResource(coverageName(version.info.coverage)),
                style = styles.caption,
                color = colors.muted
            )
            // Verbatim and never clamped: the license asks for the note in full.
            Text(text = version.licenseNote, style = styles.bodySm, color = colors.ink)
        }
    }
}

private fun coverageName(coverage: Coverage): Int = when (coverage) {
    Coverage.FULL -> R.string.versions_full
    Coverage.NEW_TESTAMENT -> R.string.versions_nt_only
}

@Composable
private fun RadioDot(checked: Boolean, loading: Boolean) {
    val colors = EvangelizaTheme.colors
    Box(modifier = Modifier.size(DOT_SLOT), contentAlignment = Alignment.Center) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(DOT_RING),
                color = colors.accent,
                strokeWidth = SPINNER_WIDTH
            )
        } else {
            Box(
                modifier = Modifier
                    .size(DOT_RING)
                    .border(RING_WIDTH, if (checked) colors.accent else colors.muted, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Box(
                        modifier = Modifier
                            .size(DOT_CORE)
                            .background(colors.accent, CircleShape)
                    )
                }
            }
        }
    }
}
