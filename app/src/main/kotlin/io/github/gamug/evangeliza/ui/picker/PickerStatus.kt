package io.github.gamug.evangeliza.ui.picker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

// Sizes of the mockup (docs/design/picker.html).
private val TARGET = Dp(value = 48f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_LG = Dp(value = 16f)
private val SPACE_XL = Dp(value = 24f)
private val SKELETON_HEIGHT = Dp(value = 14f)
private val SKELETON_RADIUS = Dp(value = 4f)
private val CELL_RADIUS = Dp(value = 12f)
private val ERROR_ICON = Dp(value = 24f)
private const val SKELETON_TITLE = 0.4f
private const val SKELETON_COLUMNS = 3
private const val SKELETON_ROWS = 6

/** A skeleton heading and 18 cells. */
@Composable
internal fun PickerLoading() {
    val description = stringResource(R.string.picker_loading)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(SPACE_LG)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(SPACE_SM)
    ) {
        val heading = Modifier
            .fillMaxWidth(SKELETON_TITLE)
            .height(SKELETON_HEIGHT)
        SkeletonBlock(heading, SKELETON_RADIUS)
        repeat(SKELETON_ROWS) {
            Row(horizontalArrangement = Arrangement.spacedBy(SPACE_SM)) {
                repeat(SKELETON_COLUMNS) {
                    SkeletonBlock(Modifier.weight(1f).height(TARGET), CELL_RADIUS)
                }
            }
        }
    }
}

@Composable
private fun SkeletonBlock(modifier: Modifier, radius: Dp) {
    Box(modifier.background(EvangelizaTheme.colors.line, RoundedCornerShape(radius)))
}

@Composable
internal fun PickerError(onRetry: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(SPACE_XL)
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
            text = stringResource(R.string.picker_error),
            style = styles.subtitle,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.picker_error_body),
            style = styles.body,
            color = colors.muted,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = TARGET),
            shape = RoundedCornerShape(CELL_RADIUS),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent
            )
        ) {
            Text(
                text = stringResource(R.string.picker_retry),
                style = styles.body,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
