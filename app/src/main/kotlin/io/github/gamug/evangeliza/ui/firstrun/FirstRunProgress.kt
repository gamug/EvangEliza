package io.github.gamug.evangeliza.ui.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

internal const val STEP_COUNT = 2
private const val PERCENT_MAX = 100f

private val STEP_MIN_HEIGHT = Dp(value = 48f)
private val STEP_ICON_SIZE = Dp(value = 24f)
private val RING_SIZE = Dp(value = 20f)
private val RING_WIDTH = Dp(value = 2f)
private val SPINNER_WIDTH = Dp(value = 3f)
private val BAR_HEIGHT = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)

/**
 * The two steps, the bar, and the step line. [step] is the current step, and a value above
 * [STEP_COUNT] means that every step is done.
 */
@Composable
internal fun FirstRunProgress(step: Int, percent: Int) {
    Column(modifier = Modifier.fillMaxWidth()) {
        StepRow(number = 1, current = step, labelRes = R.string.first_run_step_copying)
        StepRow(number = 2, current = step, labelRes = R.string.first_run_step_preparing)
        ProgressBar(percent = percent, modifier = Modifier.padding(top = SPACE_MD))
        Text(
            text = stringResource(
                R.string.first_run_step,
                step.coerceAtMost(STEP_COUNT),
                STEP_COUNT,
                percent
            ),
            style = EvangelizaTheme.textStyles.caption,
            color = EvangelizaTheme.colors.muted,
            textAlign = TextAlign.Start,
            modifier = Modifier.padding(top = SPACE_SM)
        )
    }
}

@Composable
private fun StepRow(number: Int, current: Int, labelRes: Int) {
    val isCurrent = number == current
    val style = EvangelizaTheme.textStyles.body
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = STEP_MIN_HEIGHT)
            .semantics(mergeDescendants = true) {
                if (isCurrent) selected = true
            },
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(STEP_ICON_SIZE), contentAlignment = Alignment.Center) {
            StepIcon(done = number < current, isCurrent = isCurrent)
        }
        Text(
            text = stringResource(labelRes),
            style = if (isCurrent) style.copy(fontWeight = FontWeight.SemiBold) else style,
            color = EvangelizaTheme.colors.ink
        )
    }
}

// Decorative: the label and the step line carry the meaning.
@Composable
private fun StepIcon(done: Boolean, isCurrent: Boolean) {
    val colors = EvangelizaTheme.colors
    when {
        done -> Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = colors.success
        )

        // The animation stops by itself when the system turns animations off.
        isCurrent -> CircularProgressIndicator(
            modifier = Modifier
                .size(STEP_ICON_SIZE)
                .clearAndSetSemantics {},
            color = colors.accent,
            strokeWidth = SPINNER_WIDTH,
            trackColor = colors.line
        )

        else -> Box(
            modifier = Modifier
                .size(RING_SIZE)
                .border(RING_WIDTH, colors.muted, CircleShape)
        )
    }
}

@Composable
private fun ProgressBar(percent: Int, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    val name = stringResource(R.string.first_run_progress_label)
    val fraction = percent / PERCENT_MAX
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT)
            .clip(CircleShape)
            .background(colors.line)
            .semantics(mergeDescendants = true) {
                contentDescription = name
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(colors.accent)
        )
    }
}
