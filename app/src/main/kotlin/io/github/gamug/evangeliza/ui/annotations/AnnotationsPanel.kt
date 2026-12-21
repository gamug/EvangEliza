package io.github.gamug.evangeliza.ui.annotations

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import io.github.gamug.evangeliza.domain.annotations.AnnotationListItem
import io.github.gamug.evangeliza.ui.reader.SKELETON_DELAY_MILLIS
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.delay

private val TARGET = Dp(value = 48f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_LG = Dp(value = 16f)
private val SPACE_XL = Dp(value = 24f)
private val RADIUS = Dp(value = 12f)
private val MESSAGE_ICON = Dp(value = 24f)
private val SKELETON_RADIUS = Dp(value = 4f)
private val SKELETON_LINE = Dp(value = 14f)
private val SKELETON_WIDTH = Dp(value = 120f)
private const val SKELETON_ROWS = 5
private const val SKELETON_SHORT = 0.4f

/** What the panel of bookmarks and notes asks of its owner. */
class AnnotationsActions(val onSelect: (AnnotationListItem) -> Unit, val onRetry: () -> Unit)

/** The Marcadores y notas tab of the Leer drawer (S-07). */
@Composable
fun AnnotationsPanel(
    state: AnnotationsUiState,
    actions: AnnotationsActions,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        when (state) {
            AnnotationsUiState.Loading -> AnnotationsLoading()

            AnnotationsUiState.Empty -> AnnotationsEmpty()

            AnnotationsUiState.Error -> AnnotationsError(actions.onRetry)

            is AnnotationsUiState.Loaded -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(state.items, key = { annotationRowTag(it.entry) }) { item ->
                    AnnotationRow(item, state.versionName) { actions.onSelect(item) }
                }
            }
        }
    }
}

@Composable
private fun AnnotationsEmpty() {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(SPACE_XL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SPACE_SM, Alignment.CenterVertically)
    ) {
        Text(
            text = stringResource(R.string.marks_list_empty_title),
            style = styles.subtitle,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.marks_list_empty_body),
            style = styles.body,
            color = colors.muted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AnnotationsError(onRetry: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(SPACE_XL)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SPACE_SM, Alignment.CenterVertically)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_error),
            contentDescription = null,
            tint = colors.error,
            modifier = Modifier.size(MESSAGE_ICON)
        )
        Text(
            text = stringResource(R.string.marks_list_error),
            style = styles.subtitle,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = TARGET),
            shape = RoundedCornerShape(RADIUS),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = colors.onAccent
            )
        ) {
            Text(
                text = stringResource(R.string.history_retry),
                style = styles.body,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Five skeleton rows, shown only when the list takes longer than [SKELETON_DELAY_MILLIS]. */
@Composable
private fun AnnotationsLoading() {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SKELETON_DELAY_MILLIS)
        visible = true
    }
    if (!visible) return
    val description = stringResource(R.string.marks_list_loading_a11y)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(SPACE_LG)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(SPACE_LG)
    ) {
        repeat(SKELETON_ROWS) {
            Column(verticalArrangement = Arrangement.spacedBy(SPACE_SM)) {
                SkeletonBlock(Modifier.width(SKELETON_WIDTH))
                SkeletonBlock(Modifier.fillMaxWidth())
                SkeletonBlock(Modifier.fillMaxWidth(SKELETON_SHORT))
            }
        }
    }
}

@Composable
private fun SkeletonBlock(modifier: Modifier) {
    Box(
        modifier
            .height(SKELETON_LINE)
            .background(EvangelizaTheme.colors.line, RoundedCornerShape(SKELETON_RADIUS))
    )
}
