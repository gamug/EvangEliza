package io.github.gamug.evangeliza.ui.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.unifrakturCook

// Sizes of the mockup (docs/design/first-run.html).
private val SCREEN_PADDING = Dp(value = 32f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private val MARK_SIZE = Dp(value = 72f)
private val MARK_RADIUS = Dp(value = 16f)
private val CONTENT_MAX_WIDTH = Dp(value = 320f)
private val ANNOUNCER_SIZE = Dp(value = 1f)
private val MARK_FONT_SIZE = 48.sp

// The app mark is the initial of the name, drawn as art.
private const val MARK_LETTER = "E"
private const val PERCENT_MILESTONE = 25
private const val LAST_MILESTONE = 75

/** S-01, the first import (docs/DESIGN.md). The column scrolls when the text does not fit. */
@Composable
fun FirstRunScreen(
    state: FirstRunUiState.Screen,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EvangelizaTheme.colors.bg)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(SCREEN_PADDING),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SPACE_SM, Alignment.CenterVertically)
    ) {
        Heading(state)
        Box(
            modifier = Modifier
                .padding(top = SPACE_LG)
                .widthIn(max = CONTENT_MAX_WIDTH)
                .fillMaxWidth()
        ) {
            when (state) {
                is FirstRunUiState.Failed -> FirstRunErrorBanner(state.reason, onRetry)
                is FirstRunUiState.Copying -> FirstRunProgress(step = 1, percent = state.percent)
                is FirstRunUiState.Preparing -> FirstRunProgress(step = 2, percent = state.percent)
                FirstRunUiState.Done -> FirstRunProgress(step = 3, percent = 100)
            }
        }
        Announcer(announcementFor(state))
    }
}

@Composable
private fun Heading(state: FirstRunUiState.Screen) {
    val styles = EvangelizaTheme.textStyles
    val colors = EvangelizaTheme.colors
    AppMark()
    CenteredText(
        text = stringResource(R.string.app_name),
        style = styles.titleLg.copy(color = colors.ink),
        modifier = Modifier.padding(top = SPACE_MD)
    )
    val title = if (state == FirstRunUiState.Done) {
        R.string.first_run_title_done
    } else {
        R.string.first_run_title
    }
    CenteredText(
        text = stringResource(title),
        style = styles.subtitle.copy(color = colors.ink),
        modifier = Modifier.semantics { heading() }
    )
    CenteredText(
        text = stringResource(R.string.first_run_body),
        style = styles.body.copy(color = colors.muted)
    )
}

@Composable
private fun AppMark() {
    Box(
        modifier = Modifier
            .size(MARK_SIZE)
            .background(EvangelizaTheme.colors.accent, RoundedCornerShape(MARK_RADIUS))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = MARK_LETTER,
            color = EvangelizaTheme.colors.onAccent,
            fontFamily = unifrakturCook,
            fontWeight = FontWeight.Bold,
            fontSize = MARK_FONT_SIZE
        )
    }
}

@Composable
private fun CenteredText(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = style,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

/** What TalkBack hears: step changes, 25, 50 and 75 %, the error, and the end. */
@Composable
private fun announcementFor(state: FirstRunUiState.Screen): String = when (state) {
    is FirstRunUiState.Copying -> {
        val milestone = (state.percent / PERCENT_MILESTONE * PERCENT_MILESTONE)
            .coerceAtMost(LAST_MILESTONE)
        if (milestone == 0) {
            stringResource(R.string.first_run_step_copying)
        } else {
            stringResource(R.string.first_run_step, 1, STEP_COUNT, milestone)
        }
    }

    is FirstRunUiState.Preparing -> stringResource(R.string.first_run_step_preparing)

    is FirstRunUiState.Failed -> listOfNotNull(
        stringResource(R.string.first_run_error_title),
        state.reason?.let { stringResource(it.textRes) },
        stringResource(R.string.first_run_error_safe)
    ).joinToString(separator = " ")

    FirstRunUiState.Done -> stringResource(R.string.first_run_title_done)
}

// One node that stays on screen, because a live region only speaks when its content changes.
@Composable
private fun Announcer(text: String) {
    Box(
        modifier = Modifier
            .size(ANNOUNCER_SIZE)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = text
            }
    )
}
