package io.github.gamug.evangeliza.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.flow.Flow

internal const val VERSIONS_SCREEN_TAG = "screen_versions"
internal const val VERSIONS_BACK_TAG = "versions_back"
internal const val VERSION_ROW_TAG_PREFIX = "version_row_"

// Sizes of the mockup (docs/design/settings-versions.html).
private val TARGET = Dp(value = 48f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_LG = Dp(value = 16f)
private val SPACE_XL = Dp(value = 24f)
private val BUTTON_RADIUS = Dp(value = 12f)
private val ERROR_ICON = Dp(value = 24f)

/** What S-18 asks of its owner. */
class VersionsActions(
    val onBack: () -> Unit,
    val onSelect: (String) -> Unit,
    val onRetry: () -> Unit,
    val onReload: () -> Unit,
    val onConfirm: () -> Unit,
    val onDismiss: () -> Unit
)

/**
 * S-18, the versions with their license notes. Each event of [notices] shows its message; the
 * failure one offers a retry through [VersionsActions.onRetry].
 */
@Composable
fun VersionsScreen(
    state: VersionsUiState,
    actions: VersionsActions,
    notices: Flow<VersionNotice>,
    modifier: Modifier = Modifier
) {
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val failed = stringResource(R.string.versions_load_failed)
    val retry = stringResource(R.string.versions_retry)
    LaunchedEffect(notices, resources, failed, retry) {
        notices.collect { notice ->
            when (notice) {
                is VersionNotice.Switched -> snackbar.showSnackbar(
                    NoticeVisuals(
                        message = resources.getString(R.string.versions_switched, notice.name),
                        actionLabel = null,
                        error = false,
                        duration = SnackbarDuration.Short
                    )
                )

                VersionNotice.Failed -> {
                    val result = snackbar.showSnackbar(
                        NoticeVisuals(failed, retry, error = true, duration = SnackbarDuration.Long)
                    )
                    if (result == SnackbarResult.ActionPerformed) actions.onRetry()
                }
            }
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EvangelizaTheme.colors.bg)
            .testTag(VERSIONS_SCREEN_TAG)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                title = R.string.versions_title,
                backLabel = R.string.settings_back,
                onBack = actions.onBack,
                backTag = VERSIONS_BACK_TAG
            )
            if (state.listFailed) {
                VersionsListError(actions.onReload)
            } else {
                VersionList(state, actions.onSelect)
            }
        }
        SettingsNoticeHost(snackbar, Modifier.align(Alignment.BottomCenter))
        state.dialog?.let { NewTestamentDialog(it.moves, actions.onConfirm, actions.onDismiss) }
    }
}

@Composable
private fun ColumnScope.VersionList(state: VersionsUiState, onSelect: (String) -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(bottom = SPACE_XL)
    ) {
        Text(
            text = stringResource(R.string.versions_heading),
            style = EvangelizaTheme.textStyles.label,
            fontWeight = FontWeight.Bold,
            color = EvangelizaTheme.colors.muted,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = SPACE_LG, top = SPACE_LG, end = SPACE_LG, bottom = SPACE_XS)
                .semantics { heading() }
        )
        Column(modifier = Modifier.selectableGroup()) {
            state.versions.forEach { version ->
                VersionRow(
                    version = version,
                    checked = version.info.code == state.activeCode,
                    loading = version.info.code == state.loadingCode && state.showSpinner,
                    enabled = state.loadingCode == null,
                    onSelect = { onSelect(version.info.code) }
                )
            }
        }
    }
}

/** The versions could not be read: a message and a retry. */
@Composable
private fun VersionsListError(onRetry: () -> Unit) {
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
            text = stringResource(R.string.versions_list_failed),
            style = styles.subtitle,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Text(
            text = stringResource(R.string.versions_list_failed_body),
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
                text = stringResource(R.string.versions_retry),
                style = styles.body,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
