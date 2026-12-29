package io.github.gamug.evangeliza.ui.charlar

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.charlar.DetallePhase
import io.github.gamug.evangeliza.ui.reader.animationsOn
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private val SPINNER_SIZE = Dp(value = 24f)
private val SPINNER_STROKE = Dp(value = 3f)

@StringRes
private fun DetallePhase.label(): Int = when (this) {
    DetallePhase.EXPANDING -> R.string.charlar_phase_expanding
    DetallePhase.SEARCHING -> R.string.charlar_phase_searching
    DetallePhase.WRITING -> R.string.charlar_phase_writing
}

/**
 * The status line of Buscar en detalle (C-16): a spinner and the text of the [phase], read politely each time the
 * phase changes. It is the same node while the text changes. There is no Cancelar. With animations off the spinner
 * stands still.
 */
@Composable
internal fun WaitingLine(phase: DetallePhase, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD)
            .testTag(CharlarTags.STATUS)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        val spinner = Modifier
            .size(SPINNER_SIZE)
            .clearAndSetSemantics {}
        if (animationsOn()) {
            CircularProgressIndicator(
                modifier = spinner,
                color = colors.accent,
                trackColor = colors.line,
                strokeWidth = SPINNER_STROKE,
                strokeCap = StrokeCap.Round
            )
        } else {
            CircularProgressIndicator(
                progress = { 1f },
                modifier = spinner,
                color = colors.accent,
                trackColor = colors.line,
                strokeWidth = SPINNER_STROKE,
                strokeCap = StrokeCap.Round
            )
        }
        Text(
            text = stringResource(phase.label()),
            style = EvangelizaTheme.textStyles.body,
            color = colors.ink
        )
    }
}
