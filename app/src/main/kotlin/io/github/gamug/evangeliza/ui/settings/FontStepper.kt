package io.github.gamug.evangeliza.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.settings.ReadingFontStep
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

internal const val STEP_SMALLER_TAG = "reading_size_smaller"
internal const val STEP_LARGER_TAG = "reading_size_larger"
internal const val STEP_VALUE_TAG = "reading_size_value"

// Sizes of the mockup (docs/design/settings-reading.html).
private val TARGET = Dp(value = 48f)
private val BORDER = Dp(value = 1f)
private val BUTTON_RADIUS = Dp(value = 12f)
private val DOT = Dp(value = 8f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private const val DISABLED_ALPHA = 0.45f

// From this font scale on, the controls stack instead of sharing one row.
internal const val LARGE_TEXT_SCALE = 1.5f

@Composable
internal fun isLargeText(): Boolean = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE

/**
 * The font-size stepper of S-19: "A−" and "A+" at 48 dp and, between them, the step number and
 * seven dots. The button at each end of the range is disabled.
 */
@Composable
internal fun FontStepper(
    step: ReadingFontStep,
    onSmaller: () -> Unit,
    onLarger: () -> Unit,
    modifier: Modifier = Modifier
) {
    val smaller = @Composable {
        StepButton(
            text = stringResource(R.string.reading_size_smaller),
            description = stringResource(R.string.reading_size_smaller_a11y),
            enabled = step.smaller() != null,
            onClick = onSmaller,
            modifier = Modifier.testTag(STEP_SMALLER_TAG)
        )
    }
    val larger = @Composable {
        StepButton(
            text = stringResource(R.string.reading_size_larger),
            description = stringResource(R.string.reading_size_larger_a11y),
            enabled = step.larger() != null,
            onClick = onLarger,
            modifier = Modifier.testTag(STEP_LARGER_TAG)
        )
    }
    if (isLargeText()) {
        Column(
            modifier = modifier.fillMaxWidth().padding(horizontal = SPACE_LG),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SPACE_MD)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(SPACE_MD)) {
                smaller()
                larger()
            }
            StepValue(step)
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth().padding(horizontal = SPACE_LG),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
        ) {
            smaller()
            StepValue(step, Modifier.weight(1f))
            larger()
        }
    }
}

@Composable
private fun StepButton(
    text: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(BUTTON_RADIUS)
    Box(
        modifier = modifier
            .size(TARGET)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .background(colors.surface, shape)
            .border(BORDER, colors.muted, shape)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        // The description names the button; the sign is only its picture.
        Text(
            text = text,
            style = EvangelizaTheme.textStyles.body,
            color = colors.accent,
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

@Composable
private fun StepValue(step: ReadingFontStep, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    Column(
        modifier = modifier.testTag(STEP_VALUE_TAG),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SPACE_XS)
    ) {
        Text(
            text = stringResource(
                R.string.reading_size_step,
                step.position,
                ReadingFontStep.COUNT
            ),
            style = EvangelizaTheme.textStyles.body,
            color = colors.ink
        )
        // Decorative: the text above already gives the step.
        Row(
            modifier = Modifier.clearAndSetSemantics {},
            horizontalArrangement = Arrangement.spacedBy(SPACE_XS)
        ) {
            repeat(ReadingFontStep.COUNT) { index ->
                val current = index + 1 == step.position
                Box(
                    modifier = Modifier
                        .size(DOT)
                        .background(if (current) colors.accent else colors.bg, CircleShape)
                        .border(BORDER, if (current) colors.accent else colors.muted, CircleShape)
                )
            }
        }
    }
}
