package io.github.gamug.evangeliza.ui.charlar

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.reader.animationsOn
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private const val SLOT_SHARE = 0.4f
private const val FULL_PERCENT = 100f
private val BAR_HEIGHT = Dp(value = 4f)

/** The icon, text and buttons of one card; [tint] is the colour of the icon. */
private class Look(@DrawableRes val icon: Int, val tint: Color)

/** The most the slot above the field may take: 40 % of the window height. */
@Composable
internal fun slotMaxHeight(): Dp {
    val windowHeight = LocalWindowInfo.current.containerSize.height
    return with(LocalDensity.current) { windowHeight.toDp() } * SLOT_SHARE
}

/**
 * The S-12 download card in its slot of S-13 (FR-045, FR-046). The slot scrolls when it would take more than 40 % of
 * the screen. Nothing on the card is a live region: changes are read through the screen's polite announcement.
 */
@Composable
internal fun DownloadCardView(
    card: DownloadCard,
    actions: DownloadActions,
    modifier: Modifier = Modifier
) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(RADIUS_LG)
    val maxHeight = slotMaxHeight()
    var hadFocus by remember { mutableStateOf(false) }
    val primary = remember { FocusRequester() }
    val title = remember { FocusRequester() }
    LaunchedEffect(card::class) {
        if (hadFocus) (if (card is DownloadCard.Verifying) title else primary).requestFocus()
    }
    val look = card.look()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG)
            .heightIn(max = maxHeight)
            .background(colors.surface, shape)
            .border(BORDER, colors.line, shape)
            .onFocusChanged { hadFocus = it.hasFocus }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD)
            .testTag(CharlarTags.DOWNLOAD_CARD),
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        Icon(
            painter = painterResource(look.icon),
            contentDescription = null,
            tint = look.tint,
            modifier = Modifier.size(ICON)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(SPACE_SM)
        ) {
            Text(
                text = stringResource(card.titleRes()),
                style = EvangelizaTheme.textStyles.subtitle,
                color = colors.ink,
                modifier = Modifier
                    .focusRequester(title)
                    .focusable()
                    .semantics { heading() }
            )
            CardBody(card)
            CardButtons(card, actions, primary)
        }
        if (card is DownloadCard.Done) CloseButton(actions.onDismiss, primary)
    }
}

@Composable
private fun DownloadCard.look(): Look {
    val colors = EvangelizaTheme.colors
    return when (this) {
        is DownloadCard.Done -> Look(R.drawable.ic_check, colors.success)
        is DownloadCard.Problem -> Look(R.drawable.ic_error, colors.error)
        else -> Look(R.drawable.ic_download, colors.accent)
    }
}

@StringRes
private fun DownloadCard.titleRes(): Int = when (this) {
    is DownloadCard.Offer -> R.string.charlar_download_offer_title
    is DownloadCard.Downloading, is DownloadCard.Paused -> R.string.charlar_download_running_title
    is DownloadCard.Verifying -> R.string.charlar_download_verifying_title
    is DownloadCard.Done -> R.string.charlar_download_done_title
    is DownloadCard.Problem -> problem.title
}

@Composable
private fun CardBody(card: DownloadCard) {
    when (card) {
        is DownloadCard.Offer -> BodyText(
            stringResource(
                R.string.charlar_download_offer_body,
                card.versionName,
                approxMegabytes(card.totalBytes)
            )
        )

        is DownloadCard.Downloading -> {
            val done = percent(card.bytesDone, card.totalBytes)
            val status = stringResource(
                R.string.charlar_download_progress,
                megabytes(card.bytesDone),
                megabytes(card.totalBytes),
                done
            )
            ProgressArea(done, status)
        }

        is DownloadCard.Paused -> {
            val status = stringResource(
                R.string.charlar_download_paused_status,
                megabytes(card.bytesDone),
                megabytes(card.totalBytes)
            )
            ProgressArea(percent(card.bytesDone, card.totalBytes), status)
        }

        is DownloadCard.Verifying -> VerifyingBar()

        is DownloadCard.Done -> BodyText(
            stringResource(R.string.charlar_download_done_body, card.versionName)
        )

        is DownloadCard.Problem -> {
            BodyText(stringResource(card.problem.reason))
            BodyText(stringResource(R.string.charlar_download_keep))
        }
    }
}

@Composable
private fun BodyText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = EvangelizaTheme.textStyles.bodySm,
        color = EvangelizaTheme.colors.ink,
        modifier = modifier
    )
}

@Composable
private fun ProgressArea(percent: Int, status: String) {
    val colors = EvangelizaTheme.colors
    val name = stringResource(R.string.charlar_download_bar)
    LinearProgressIndicator(
        progress = { percent / FULL_PERCENT },
        modifier = Modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT)
            .testTag(CharlarTags.DOWNLOAD_BAR)
            .semantics { contentDescription = name },
        color = colors.accent,
        trackColor = colors.line,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {}
    )
    BodyText(status, Modifier.testTag(CharlarTags.DOWNLOAD_STATUS))
}

@Composable
private fun VerifyingBar() {
    val colors = EvangelizaTheme.colors
    val name = stringResource(R.string.charlar_download_verifying_bar)
    val modifier = Modifier
        .fillMaxWidth()
        .height(BAR_HEIGHT)
        .testTag(CharlarTags.DOWNLOAD_BAR)
    if (animationsOn()) {
        LinearProgressIndicator(
            modifier = modifier.semantics { contentDescription = name },
            color = colors.accent,
            trackColor = colors.line,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp
        )
    } else {
        LinearProgressIndicator(
            progress = { 1f },
            modifier = modifier.semantics {
                contentDescription = name
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            },
            color = colors.accent,
            trackColor = colors.line,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}

/** What a screen reader says for this announcement. */
internal fun DownloadAnnouncement.text(resources: Resources): String = when (this) {
    DownloadAnnouncement.Started -> resources.getString(R.string.charlar_download_running_title)

    is DownloadAnnouncement.Percent -> resources.getString(
        R.string.charlar_download_percent_announce,
        value
    )

    DownloadAnnouncement.Paused -> resources.getString(R.string.charlar_download_paused_announce)

    DownloadAnnouncement.Verifying -> resources.getString(R.string.charlar_download_verifying_title)

    DownloadAnnouncement.Done -> resources.getString(R.string.charlar_download_done_title)

    is DownloadAnnouncement.Problem -> resources.getString(
        R.string.charlar_download_problem_announce,
        resources.getString(problem.title),
        resources.getString(problem.reason)
    )
}
