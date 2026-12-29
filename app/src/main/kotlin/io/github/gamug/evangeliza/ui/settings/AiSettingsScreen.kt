package io.github.gamug.evangeliza.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.provider.KeySource
import io.github.gamug.evangeliza.domain.provider.ProviderPreset
import io.github.gamug.evangeliza.domain.provider.ProviderPresets
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

internal const val AI_SETTINGS_TAG = "screen_ai_settings"
internal const val AI_BACK_TAG = "ai_back"
internal const val AI_STATUS_TAG = "ai_key_status"
internal const val AI_BANNER_TAG = "ai_rejected_banner"
internal const val AI_SAVE_TAG = "ai_save_key"
internal const val AI_REMOVE_TAG = "ai_remove_key"

// Sizes of the mockup (docs/design/screens/settings-ai.html).
private val TARGET = Dp(value = 48f)
private val BORDER = Dp(value = 1f)
private val SPACE_2XS = Dp(value = 2f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private val SPACE_XL = Dp(value = 24f)
private val BANNER_RADIUS = Dp(value = 16f)
private val BUTTON_RADIUS = Dp(value = 12f)
private val STATUS_ICON = Dp(value = 18f)
private val BUTTON_ICON = Dp(value = 18f)

/** What the key field, its buttons and the remove question of S-21 ask of their owner. */
class AiKeyActions(
    val onKeyChange: (String) -> Unit,
    val onToggleReveal: () -> Unit,
    val onSave: () -> Unit,
    val onAskRemove: () -> Unit,
    val onConfirmRemove: () -> Unit,
    val onDismissRemove: () -> Unit
)

/** What S-21 asks of its owner. */
class AiSettingsActions(
    val onBack: () -> Unit,
    val onChoose: (ProviderPreset) -> Unit,
    val onRetry: () -> Unit,
    val key: AiKeyActions
)

/**
 * How S-21 was opened: [backLabel] names the back button, since it returns to Ajustes or to
 * Charlar, and [focusKey] moves focus to the key field once the page shows (arrival from a
 * rejected key).
 */
class AiSettingsOpening(@StringRes val backLabel: Int, val focusKey: Boolean)

/** S-21 over its [viewModel]. */
@Composable
fun AiSettingsRoute(
    viewModel: AiSettingsViewModel,
    onBack: () -> Unit,
    @StringRes backLabel: Int,
    focusKey: Boolean
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AiSettingsScreen(
        state = state,
        opening = AiSettingsOpening(backLabel, focusKey),
        actions = AiSettingsActions(
            onBack = onBack,
            onChoose = viewModel::choose,
            onRetry = viewModel::retry,
            key = AiKeyActions(
                onKeyChange = viewModel::onKeyChange,
                onToggleReveal = viewModel::toggleReveal,
                onSave = viewModel::save,
                onAskRemove = viewModel::askRemove,
                onConfirmRemove = viewModel::confirmRemove,
                onDismissRemove = viewModel::dismissRemove
            )
        ),
        events = viewModel.events
    )
}

/**
 * S-21, the AI settings, opened as [opening] says. Each of [events] shows its notice; a failure
 * offers a retry. Before the first read ends only the top bar shows.
 */
@Composable
fun AiSettingsScreen(
    state: AiSettingsState,
    opening: AiSettingsOpening,
    actions: AiSettingsActions,
    events: Flow<AiSettingsEvent>,
    modifier: Modifier = Modifier
) {
    val snackbar = remember { SnackbarHostState() }
    NoticeEffect(events, snackbar, actions.onRetry)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EvangelizaTheme.colors.bg)
            .testTag(AI_SETTINGS_TAG)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SettingsTopBar(R.string.ai_title, opening.backLabel, actions.onBack, AI_BACK_TAG)
            if (state is AiSettingsState.Ready) {
                AiSettingsBody(state, actions, opening.focusKey, Modifier.weight(1f))
            }
        }
        SettingsNoticeHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun NoticeEffect(
    events: Flow<AiSettingsEvent>,
    snackbar: SnackbarHostState,
    onRetry: () -> Unit
) {
    val saved = stringResource(R.string.ai_key_saved)
    val failed = stringResource(R.string.ai_save_failed)
    val retry = stringResource(R.string.ai_retry)
    val resources = LocalResources.current
    LaunchedEffect(events) {
        // A new notice replaces the one on screen.
        events.collectLatest { event ->
            val visuals = when (event) {
                is AiSettingsEvent.ProviderChosen -> NoticeVisuals(
                    resources.getString(
                        R.string.ai_provider_chosen,
                        resources.getString(event.preset.nameRes())
                    ),
                    actionLabel = null,
                    error = false,
                    duration = SnackbarDuration.Short
                )

                AiSettingsEvent.KeySaved ->
                    NoticeVisuals(saved, null, error = false, duration = SnackbarDuration.Short)

                AiSettingsEvent.SaveFailed ->
                    NoticeVisuals(failed, retry, error = true, duration = SnackbarDuration.Long)
            }
            if (snackbar.showSnackbar(visuals) == SnackbarResult.ActionPerformed) onRetry()
        }
    }
}

@Composable
private fun AiSettingsBody(
    state: AiSettingsState.Ready,
    actions: AiSettingsActions,
    focusKey: Boolean,
    modifier: Modifier
) {
    val keyFocus = remember { FocusRequester() }
    LaunchedEffect(focusKey) {
        if (focusKey && state.controlsEnabled) keyFocus.requestFocus()
    }
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = SPACE_XL)
    ) {
        if (state.keyRejected) RejectedBanner(state.selected)
        ProviderList(state.selected, actions.onChoose)
        state.keySource?.let { KeyStatus(it) }
        FieldLabel()
        AiKeyField(
            field = AiKeyFieldState(
                text = state.typedKey.fieldText(),
                revealed = state.revealed,
                enabled = state.controlsEnabled,
                hint = when (state.keyHint) {
                    null -> null
                    KeyHint.REPLACE -> R.string.ai_field_hint_user
                    KeyHint.LEAVE_EMPTY -> R.string.ai_field_hint_included
                    KeyHint.TYPE_KEY -> R.string.ai_field_hint_needs_key
                }
            ),
            actions = actions.key,
            focusRequester = keyFocus
        )
        KeyActions(state, actions.key)
        Caption(stringResource(R.string.ai_caption_key))
        state.selected?.let {
            Caption(stringResource(R.string.ai_caption_provider, stringResource(it.nameRes())))
        }
    }
    if (state.confirmingRemove) {
        AiRemoveKeyDialog(
            body = if (state.selected?.code == ProviderPresets.default.code) {
                R.string.ai_remove_body_included
            } else {
                R.string.ai_remove_body_needs_key
            },
            onConfirm = actions.key.onConfirmRemove,
            onDismiss = actions.key.onDismissRemove
        )
    }
}

@Composable
private fun RejectedBanner(selected: ProviderPreset?) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    val shape = RoundedCornerShape(BANNER_RADIUS)
    val body = if (selected?.code == ProviderPresets.default.code) {
        R.string.ai_rejected_body_included
    } else {
        R.string.ai_rejected_body
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SPACE_LG, top = SPACE_MD, end = SPACE_LG)
            .background(colors.surface, shape)
            .border(BORDER, colors.muted, shape)
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Assertive }
            .testTag(AI_BANNER_TAG),
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_error),
            contentDescription = null,
            tint = colors.error
        )
        Column(verticalArrangement = Arrangement.spacedBy(SPACE_2XS)) {
            Text(
                text = stringResource(R.string.ai_rejected_title),
                style = styles.subtitle,
                color = colors.ink
            )
            Text(text = stringResource(body), style = styles.bodySm, color = colors.ink)
        }
    }
}

@Composable
private fun KeyStatus(source: KeySource) {
    val colors = EvangelizaTheme.colors
    val (icon, text) = when (source) {
        KeySource.USER -> R.drawable.ic_key to R.string.ai_status_user

        KeySource.INCLUDED -> R.drawable.ic_key to R.string.ai_status_included

        KeySource.MISSING, KeySource.UNREADABLE ->
            R.drawable.ic_info to
                R.string.ai_status_needs_key
    }
    // A live region, so TalkBack announces the new line after a key is saved or removed.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SPACE_LG, top = SPACE_MD, end = SPACE_LG)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .testTag(AI_STATUS_TAG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SPACE_SM)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(STATUS_ICON)
        )
        Text(
            text = stringResource(text),
            style = EvangelizaTheme.textStyles.bodySm,
            color = colors.ink
        )
        if (source == KeySource.USER) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(STATUS_ICON)
            )
        }
    }
}

@Composable
private fun FieldLabel() {
    Text(
        text = stringResource(R.string.ai_field_label),
        style = EvangelizaTheme.textStyles.label,
        fontWeight = FontWeight.Bold,
        color = EvangelizaTheme.colors.muted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SPACE_LG, top = SPACE_MD, end = SPACE_LG, bottom = SPACE_XS)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeyActions(state: AiSettingsState.Ready, actions: AiKeyActions) {
    val colors = EvangelizaTheme.colors
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SPACE_LG, top = SPACE_MD, end = SPACE_LG),
        horizontalArrangement = Arrangement.spacedBy(SPACE_XS),
        verticalArrangement = Arrangement.spacedBy(SPACE_XS)
    ) {
        Button(
            onClick = actions.onSave,
            enabled = state.canSave,
            shape = RoundedCornerShape(BUTTON_RADIUS),
            modifier = Modifier
                .heightIn(min = TARGET)
                .testTag(AI_SAVE_TAG)
        ) {
            Text(text = stringResource(R.string.ai_save_key), fontWeight = FontWeight.Bold)
        }
        if (state.canRemove) {
            TextButton(
                onClick = actions.onAskRemove,
                modifier = Modifier
                    .heightIn(min = TARGET)
                    .testTag(AI_REMOVE_TAG)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_trash),
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier
                        .padding(end = SPACE_SM)
                        .size(BUTTON_ICON)
                )
                Text(
                    text = stringResource(R.string.ai_remove_key),
                    style = EvangelizaTheme.textStyles.body,
                    fontWeight = FontWeight.Bold,
                    color = colors.error
                )
            }
        }
    }
}

@Composable
private fun Caption(text: String) {
    Text(
        text = text,
        style = EvangelizaTheme.textStyles.caption,
        color = EvangelizaTheme.colors.muted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SPACE_LG, top = SPACE_SM, end = SPACE_LG)
    )
}
