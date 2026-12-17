package io.github.gamug.evangeliza.ui.firstrun

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private val SPACE_2XS = Dp(value = 2f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private val BORDER_WIDTH = Dp(value = 1f)
private val BANNER_RADIUS = Dp(value = 16f)
private val BUTTON_RADIUS = Dp(value = 12f)
private val BUTTON_MIN_HEIGHT = Dp(value = 48f)
private val BUTTON_ICON_SIZE = Dp(value = 18f)

internal val FirstRunFailure.textRes: Int
    get() = when (this) {
        FirstRunFailure.NoSpace -> R.string.first_run_reason_no_space
        FirstRunFailure.Damaged -> R.string.first_run_reason_damaged
    }

/** The S-01 error banner. It has no reason line when [reason] is null. */
@Composable
internal fun FirstRunErrorBanner(reason: FirstRunFailure?, onRetry: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(BANNER_RADIUS)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, shape)
            .border(BORDER_WIDTH, colors.muted, shape)
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD),
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_error),
            contentDescription = null,
            tint = colors.error
        )
        Column(verticalArrangement = Arrangement.spacedBy(SPACE_2XS)) {
            val styles = EvangelizaTheme.textStyles
            BannerText(R.string.first_run_error_title, styles.subtitle)
            reason?.let { BannerText(it.textRes, styles.bodySm) }
            BannerText(R.string.first_run_error_safe, styles.bodySm)
            RetryButton(onRetry, Modifier.padding(top = SPACE_XS))
        }
    }
}

@Composable
private fun BannerText(textRes: Int, style: TextStyle) {
    Text(text = stringResource(textRes), style = style, color = EvangelizaTheme.colors.ink)
}

@Composable
private fun RetryButton(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onRetry,
        shape = RoundedCornerShape(BUTTON_RADIUS),
        modifier = modifier.heightIn(min = BUTTON_MIN_HEIGHT)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_retry),
            contentDescription = null,
            modifier = Modifier
                .padding(end = SPACE_SM)
                .size(BUTTON_ICON_SIZE)
        )
        Text(
            text = stringResource(R.string.first_run_retry),
            style = EvangelizaTheme.textStyles.body.copy(fontWeight = FontWeight.Bold)
        )
    }
}
