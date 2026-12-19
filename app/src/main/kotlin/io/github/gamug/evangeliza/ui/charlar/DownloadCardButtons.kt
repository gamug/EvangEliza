package io.github.gamug.evangeliza.ui.charlar

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

/** The buttons of the download card: the first one takes the focus when the card changes under the Reader's focus. */
@Composable
internal fun CardButtons(card: DownloadCard, actions: DownloadActions, primary: FocusRequester) {
    if (card is DownloadCard.Verifying || card is DownloadCard.Done) return
    val lead = Modifier
        .testTag(CharlarTags.DOWNLOAD_PRIMARY)
        .focusRequester(primary)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(SPACE_SM),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        when {
            card is DownloadCard.Offer -> PrimaryButton(
                R.string.charlar_download_start,
                R.drawable.ic_download,
                actions.onDownload,
                lead
            )

            card is DownloadCard.Downloading -> {
                OutlinedAction(
                    R.string.charlar_download_pause,
                    R.drawable.ic_pause,
                    actions.onPause,
                    lead
                )
                CancelButton(actions.onCancel)
            }

            card is DownloadCard.Problem && !card.problem.resumable -> {
                PrimaryButton(R.string.charlar_retry, R.drawable.ic_retry, actions.onDownload, lead)
            }

            else -> {
                PrimaryButton(
                    R.string.charlar_download_resume,
                    R.drawable.ic_download,
                    actions.onDownload,
                    lead
                )
                CancelButton(actions.onCancel)
            }
        }
    }
}

@Composable
private fun PrimaryButton(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val colors = EvangelizaTheme.colors
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = TARGET),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent,
            contentColor = colors.onAccent
        )
    ) {
        ButtonContent(label, icon)
    }
}

@Composable
private fun OutlinedAction(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val colors = EvangelizaTheme.colors
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = TARGET),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accent),
        border = BorderStroke(BORDER, colors.accent)
    ) {
        ButtonContent(label, icon)
    }
}

@Composable
private fun ButtonContent(@StringRes label: Int, @DrawableRes icon: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(SPACE_SM),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(ICON_SMALL)
        )
        Text(text = stringResource(label), style = EvangelizaTheme.textStyles.body)
    }
}

@Composable
private fun CancelButton(onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = TARGET)
            .testTag(CharlarTags.DOWNLOAD_CANCEL)
    ) {
        Text(
            text = stringResource(R.string.charlar_download_cancel),
            style = EvangelizaTheme.textStyles.body,
            color = EvangelizaTheme.colors.accent
        )
    }
}

@Composable
internal fun CloseButton(onClick: () -> Unit, focus: FocusRequester) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(TARGET)
            .testTag(CharlarTags.DOWNLOAD_CLOSE)
            .focusRequester(focus)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_close),
            contentDescription = stringResource(R.string.charlar_download_close),
            tint = EvangelizaTheme.colors.muted
        )
    }
}
