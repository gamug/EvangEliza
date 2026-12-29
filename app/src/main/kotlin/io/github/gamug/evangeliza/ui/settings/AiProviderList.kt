package io.github.gamug.evangeliza.ui.settings

import androidx.annotation.StringRes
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.provider.ProviderPreset
import io.github.gamug.evangeliza.domain.provider.ProviderPresets
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

internal const val AI_PROVIDER_TAG_PREFIX = "ai_provider_"

private val TARGET = Dp(value = 48f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private val DOT = Dp(value = 20f)
private val DOT_BORDER = Dp(value = 2f)
private val DOT_INNER = Dp(value = 14f)

/** The radio list of providers; with [selected] null none is marked. */
@Composable
internal fun ProviderList(selected: ProviderPreset?, onChoose: (ProviderPreset) -> Unit) {
    Text(
        text = stringResource(R.string.ai_providers),
        style = EvangelizaTheme.textStyles.label,
        fontWeight = FontWeight.Bold,
        color = EvangelizaTheme.colors.muted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SPACE_LG, top = SPACE_LG, end = SPACE_LG, bottom = SPACE_XS)
            .semantics { heading() }
    )
    Column(modifier = Modifier.selectableGroup()) {
        ProviderPresets.all.forEach { preset ->
            ProviderRow(preset, preset == selected) { onChoose(preset) }
        }
    }
}

@Composable
private fun ProviderRow(preset: ProviderPreset, checked: Boolean, onClick: () -> Unit) {
    val colors = EvangelizaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TARGET)
            .selectable(selected = checked, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = SPACE_LG, vertical = SPACE_SM)
            .testTag(AI_PROVIDER_TAG_PREFIX + preset.code),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        Box(
            modifier = Modifier
                .size(DOT)
                .border(DOT_BORDER, if (checked) colors.accent else colors.muted, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Box(Modifier.size(DOT_INNER).background(colors.accent, CircleShape))
            }
        }
        Text(
            text = stringResource(preset.nameRes()),
            style = EvangelizaTheme.textStyles.body,
            color = colors.ink
        )
    }
}

/** The name the Reader sees for a provider; the screens never show its URL or model. */
@StringRes
internal fun ProviderPreset.nameRes(): Int = when (code) {
    "openai" -> R.string.ai_provider_openai
    "gemini" -> R.string.ai_provider_gemini
    "anthropic" -> R.string.ai_provider_anthropic
    else -> R.string.ai_provider_deepseek
}
