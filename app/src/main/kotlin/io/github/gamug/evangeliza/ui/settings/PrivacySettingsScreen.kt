package io.github.gamug.evangeliza.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.chats.ChatDeleteDialog
import io.github.gamug.evangeliza.ui.chats.DeleteTarget
import io.github.gamug.evangeliza.ui.chats.SaveHistoryRow
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

internal const val PRIVACY_SETTINGS_TAG = "privacy_settings"
internal const val PRIVACY_BACK_TAG = "privacy_back"

/** What the reader does on S-22. */
class PrivacyActions(
    val onBack: () -> Unit,
    val onSaving: (Boolean) -> Unit,
    val onAsk: () -> Unit,
    val onCancel: () -> Unit,
    val onConfirm: () -> Unit,
    val onRetry: () -> Unit
)

/** S-22 over its [viewModel]; the list of the chats is followed while it shows. */
@Composable
fun PrivacySettingsRoute(viewModel: PrivacySettingsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.follow() }
    PrivacySettingsScreen(
        state = state,
        actions = PrivacyActions(
            onBack = onBack,
            onSaving = viewModel::setSaving,
            onAsk = viewModel::ask,
            onCancel = viewModel::cancel,
            onConfirm = viewModel::confirm,
            onRetry = viewModel::retry
        ),
        events = viewModel.events
    )
}

/**
 * S-22, Ajustes > Privacidad: the card, the switch "Guardar historial" and Borrar todo with its question. Each of
 * [events] shows its notice; a failure offers a retry. There is no loading state (answer 16).
 */
@Composable
fun PrivacySettingsScreen(
    state: PrivacyState,
    actions: PrivacyActions,
    events: Flow<PrivacyEvent>,
    modifier: Modifier = Modifier
) {
    val snackbar = remember { SnackbarHostState() }
    NoticeEffect(events, snackbar, actions.onRetry)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EvangelizaTheme.colors.bg)
            .testTag(PRIVACY_SETTINGS_TAG)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(
                title = R.string.privacy_title,
                backLabel = R.string.settings_back,
                onBack = actions.onBack,
                backTag = PRIVACY_BACK_TAG
            )
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                PrivacyHeading(stringResource(R.string.privacy_data_heading))
                PrivacyCard()
                PrivacyHeading(stringResource(R.string.privacy_chats_heading))
                SaveHistoryRow(state.saving, actions.onSaving)
                PrivacyDeleteAllRow(state.chats, state.canDelete, actions.onAsk)
            }
        }
        SettingsNoticeHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    if (state.asking) {
        ChatDeleteDialog(
            asking = DeleteTarget.All,
            count = (state.chats as? PrivacyChats.Counted)?.count ?: 0,
            deleting = state.deleting,
            onConfirm = actions.onConfirm,
            onCancel = actions.onCancel
        )
    }
}

@Composable
private fun NoticeEffect(
    events: Flow<PrivacyEvent>,
    snackbar: SnackbarHostState,
    onRetry: () -> Unit
) {
    val resources = LocalResources.current
    LaunchedEffect(events) {
        // A new notice replaces the one on screen.
        events.collectLatest { event ->
            val visuals = when (event) {
                PrivacyEvent.Deleted -> NoticeVisuals(
                    resources.getString(R.string.saved_chats_deleted_all_a11y),
                    actionLabel = null,
                    error = false,
                    duration = SnackbarDuration.Short
                )

                PrivacyEvent.DeleteFailed -> failure(
                    resources.getString(R.string.saved_chats_delete_failed),
                    resources.getString(R.string.charlar_retry)
                )

                PrivacyEvent.SaveFailed -> failure(
                    resources.getString(R.string.privacy_save_failed),
                    resources.getString(R.string.charlar_retry)
                )
            }
            if (snackbar.showSnackbar(visuals) == SnackbarResult.ActionPerformed) onRetry()
        }
    }
}

private fun failure(message: String, retry: String) =
    NoticeVisuals(message, retry, error = true, duration = SnackbarDuration.Long)
