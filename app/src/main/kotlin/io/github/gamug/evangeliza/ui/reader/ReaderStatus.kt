package io.github.gamug.evangeliza.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.delay

internal const val SKELETON_DELAY_MILLIS = 300L

// Sizes of the mockup (docs/design/reader.html).
private val TARGET = Dp(value = 48f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)
private val PAD_X = Dp(value = 24f)
private val PAD_TOP = Dp(value = 20f)
private val SKELETON_HEIGHT = Dp(value = 14f)
private val SKELETON_RADIUS = Dp(value = 4f)
private val BUTTON_RADIUS = Dp(value = 12f)
private val ERROR_ICON = Dp(value = 24f)

// Widths of the skeleton lines, as fractions of the column.
private const val SKELETON_TITLE = 0.4f
private const val SKELETON_FULL = 1f
private const val SKELETON_LONG = 0.96f
private const val SKELETON_MEDIUM = 0.92f
private const val SKELETON_SHORT = 0.88f
private const val SKELETON_LAST = 0.7f
private val SKELETON_WIDTHS = listOf(
    SKELETON_FULL,
    SKELETON_LONG,
    SKELETON_FULL,
    SKELETON_SHORT,
    SKELETON_FULL,
    SKELETON_MEDIUM,
    SKELETON_FULL,
    SKELETON_LAST
)

@Composable
internal fun LoadingBody(label: String) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SKELETON_DELAY_MILLIS)
        visible = true
    }
    if (!visible) return
    val description = stringResource(R.string.reader_loading, label)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = PAD_X, top = PAD_TOP, end = PAD_X)
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        SkeletonBar(SKELETON_TITLE)
        SKELETON_WIDTHS.forEach { width ->
            Box(Modifier.fillMaxWidth()) { SkeletonBar(width) }
        }
    }
}

@Composable
private fun SkeletonBar(widthFraction: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(SKELETON_HEIGHT)
            .background(EvangelizaTheme.colors.line, RoundedCornerShape(SKELETON_RADIUS))
    )
}

@Composable
internal fun ErrorBody(onRetry: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(PAD_X)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SPACE_SM, Alignment.CenterVertically)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_error),
            contentDescription = null,
            tint = colors.error,
            modifier = Modifier.size(ERROR_ICON)
        )
        Text(
            text = stringResource(R.string.reader_error_title),
            style = styles.subtitle,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.reader_error_body),
            style = styles.body,
            color = colors.muted,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = TARGET),
            shape = RoundedCornerShape(BUTTON_RADIUS),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent
            )
        ) {
            Text(
                text = stringResource(R.string.reader_retry),
                style = styles.body,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
