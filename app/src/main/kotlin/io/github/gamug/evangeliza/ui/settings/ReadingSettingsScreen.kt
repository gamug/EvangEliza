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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.reading.PreviewPassage
import io.github.gamug.evangeliza.domain.settings.ReadingLineSpacing
import io.github.gamug.evangeliza.domain.settings.ReadingStyle
import io.github.gamug.evangeliza.domain.settings.ReadingTheme
import io.github.gamug.evangeliza.ui.reader.ChapterText
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.flow.Flow

internal const val READING_SETTINGS_TAG = "screen_reading_settings"
internal const val READING_BACK_TAG = "reading_back"
internal const val READING_PREVIEW_TAG = "reading_preview"
internal const val SPACING_TAG_PREFIX = "reading_spacing_"

// Sizes of the mockup (docs/design/settings-reading.html).
private val TOP_BAR_HEIGHT = Dp(value = 56f)
private val TARGET = Dp(value = 48f)
private val BORDER = Dp(value = 1f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_LG = Dp(value = 16f)
private val SPACE_XL = Dp(value = 24f)
private val SEGMENT_RADIUS = Dp(value = 12f)
private val CARD_RADIUS = Dp(value = 16f)
private val CARD_PADDING = Dp(value = 14f)
private val CHECK_SIZE = Dp(value = 18f)
private val NOTICE_RADIUS = Dp(value = 12f)
private val NOTICE_ICON = Dp(value = 24f)
private const val THEME_CARDS_PER_ROW = 3

/** What S-19 asks of its owner. */
class ReadingSettingsActions(
    val onBack: () -> Unit,
    val onTheme: (ReadingTheme) -> Unit,
    val onSmaller: () -> Unit,
    val onLarger: () -> Unit,
    val onSpacing: (ReadingLineSpacing) -> Unit,
    val onRetry: () -> Unit
)

/** What S-19 shows: the style in force and the [preview], null while there is none. */
class ReadingSettingsState(val style: ReadingStyle, val preview: PreviewPassage?)

/**
 * S-19, the reading settings. [backLabel] names the back button, since it returns to Ajustes or
 * to the reader; each event of [saveFailed] shows the message with a retry through
 * [ReadingSettingsActions.onRetry]. Without a preview its card is not shown.
 */
@Composable
fun ReadingSettingsScreen(
    state: ReadingSettingsState,
    @StringRes backLabel: Int,
    actions: ReadingSettingsActions,
    saveFailed: Flow<Unit>,
    modifier: Modifier = Modifier
) {
    val snackbar = remember { SnackbarHostState() }
    val message = stringResource(R.string.reading_save_failed)
    val retry = stringResource(R.string.reading_retry)
    LaunchedEffect(saveFailed) {
        saveFailed.collect {
            val result = snackbar.showSnackbar(
                message = message,
                actionLabel = retry,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) actions.onRetry()
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EvangelizaTheme.colors.bg)
            .testTag(READING_SETTINGS_TAG)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(backLabel, actions.onBack)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = SPACE_XL)
            ) {
                ThemeSection(state.style.theme, actions.onTheme)
                SectionHeader(R.string.reading_size)
                FontStepper(state.style.fontStep, actions.onSmaller, actions.onLarger)
                SectionHeader(R.string.reading_spacing)
                SpacingSection(state.style.lineSpacing, actions.onSpacing)
                state.preview?.let { PreviewCard(it) }
            }
        }
        FailureNotice(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun TopBar(@StringRes backLabel: Int, onBack: () -> Unit) {
    val colors = EvangelizaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TOP_BAR_HEIGHT)
            .padding(horizontal = SPACE_XS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(TARGET)
                .testTag(READING_BACK_TAG)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = stringResource(backLabel),
                tint = colors.ink
            )
        }
        Text(
            text = stringResource(R.string.reading_title),
            style = EvangelizaTheme.textStyles.title,
            color = colors.ink,
            modifier = Modifier
                .padding(horizontal = SPACE_SM)
                .semantics { heading() }
        )
    }
    HorizontalDivider(thickness = BORDER, color = colors.line)
}

@Composable
private fun SectionHeader(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        style = EvangelizaTheme.textStyles.label,
        fontWeight = FontWeight.Bold,
        color = EvangelizaTheme.colors.muted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SPACE_LG, top = SPACE_LG, end = SPACE_LG, bottom = SPACE_XS)
            .semantics { heading() }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeSection(selected: ReadingTheme, onTheme: (ReadingTheme) -> Unit) {
    SectionHeader(R.string.reading_theme)
    // Three cards share a row; at a large font scale they wrap to two rows.
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(SPACE_SM),
        verticalArrangement = Arrangement.spacedBy(SPACE_SM),
        maxItemsInEachRow = if (isLargeText()) THEME_CARDS_PER_ROW - 1 else THEME_CARDS_PER_ROW
    ) {
        ReadingTheme.entries.forEach { theme ->
            ThemeChoice(
                theme = theme,
                selected = theme == selected,
                onSelect = { onTheme(theme) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SpacingSection(selected: ReadingLineSpacing, onSpacing: (ReadingLineSpacing) -> Unit) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(SEGMENT_RADIUS)
    val options = ReadingLineSpacing.entries.map { spacing ->
        @Composable { SpacingOption(spacing, spacing == selected) { onSpacing(spacing) } }
    }
    val modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = SPACE_LG)
        .border(BORDER, colors.muted, shape)
        .clip(shape)
        .background(colors.surface)
        .selectableGroup()
    if (isLargeText()) {
        Column(modifier) { options.forEach { it() } }
    } else {
        Row(modifier) { options.forEach { Box(Modifier.weight(1f)) { it() } } }
    }
}

@Composable
private fun SpacingOption(spacing: ReadingLineSpacing, checked: Boolean, onSelect: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val ink = if (checked) colors.onAccent else colors.ink
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TARGET)
            .background(if (checked) colors.accent else colors.surface)
            .selectable(selected = checked, role = Role.RadioButton, onClick = onSelect)
            .testTag(SPACING_TAG_PREFIX + spacing.code)
            .padding(horizontal = SPACE_SM),
        horizontalArrangement = Arrangement.spacedBy(SPACE_XS, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (checked) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(CHECK_SIZE)
            )
        }
        Text(
            text = stringResource(spacingName(spacing)),
            style = EvangelizaTheme.textStyles.body,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@StringRes
private fun spacingName(spacing: ReadingLineSpacing): Int = when (spacing) {
    ReadingLineSpacing.TIGHT -> R.string.reading_spacing_tight
    ReadingLineSpacing.NORMAL -> R.string.reading_spacing_normal
    ReadingLineSpacing.WIDE -> R.string.reading_spacing_wide
}

@Composable
private fun PreviewCard(preview: PreviewPassage) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(CARD_RADIUS)
    SectionHeader(R.string.reading_preview)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG)
            .background(colors.surface, shape)
            .border(BORDER, colors.line, shape)
            .padding(horizontal = CARD_PADDING, vertical = SPACE_LG)
            .testTag(READING_PREVIEW_TAG),
        verticalArrangement = Arrangement.spacedBy(SPACE_SM)
    ) {
        Text(
            text = stringResource(
                R.string.settings_preview_ref,
                preview.reference,
                preview.versionName
            ),
            style = EvangelizaTheme.textStyles.caption,
            color = colors.muted
        )
        // The text follows the size and spacing at once; selecting it would do nothing here.
        ChapterText(verses = preview.verses, dropCap = true, selectable = false)
    }
}

/** The message that a choice was not saved: inverse colours, an icon and the retry action. */
@Composable
private fun FailureNotice(snackbar: SnackbarHostState, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    SnackbarHost(hostState = snackbar, modifier = modifier) { data ->
        Snackbar(
            modifier = Modifier.padding(SPACE_LG),
            action = {
                data.visuals.actionLabel?.let { label ->
                    TextButton(onClick = { data.performAction() }) {
                        Text(text = label, color = colors.onInverse)
                    }
                }
            },
            shape = RoundedCornerShape(NOTICE_RADIUS),
            containerColor = colors.inverseSurface,
            contentColor = colors.onInverse
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SPACE_SM)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_error),
                    contentDescription = null,
                    tint = colors.onInverse,
                    modifier = Modifier.size(NOTICE_ICON)
                )
                Text(text = data.visuals.message, style = EvangelizaTheme.textStyles.body)
            }
        }
    }
}
