package io.github.gamug.evangeliza.ui.picker

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.reading.BookInfo
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

// Sizes of the mockup (docs/design/picker.html).
private val TOP_BAR_HEIGHT = Dp(value = 56f)
private val TARGET = Dp(value = 48f)
private val BORDER = Dp(value = 1f)
private val SPACE_XXS = Dp(value = 2f)
private val SPACE_XS = Dp(value = 4f)
private val SPACE_SM = Dp(value = 8f)
private val SPACE_MD = Dp(value = 12f)
private val SPACE_LG = Dp(value = 16f)
private val STEP_ICON = Dp(value = 16f)
private val BANNER_RADIUS = Dp(value = 16f)

/** What the picker screen asks of its owner; [onLeave] is both back and close. */
class PickerActions(
    val onLeave: () -> Unit,
    val onBook: (BookInfo) -> Unit = {},
    val onChapter: (Int) -> Unit = {},
    /** Null opens the whole chapter. */
    val onVerse: (Int?) -> Unit = {},
    val onRetry: () -> Unit = {}
)

/** S-04, the picker, with the S-05 message (docs/DESIGN.md). */
@Composable
fun PickerScreen(state: PickerUiState, actions: PickerActions, modifier: Modifier = Modifier) {
    BackHandler(onBack = actions.onLeave)
    val books = rememberLazyGridState()
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EvangelizaTheme.colors.bg)
    ) {
        TopBar(state, actions.onLeave)
        when {
            state.error -> PickerError(actions.onRetry)

            state.loading -> PickerLoading()

            else -> {
                Steps(state.step)
                state.banner?.let { Banner(it) }
                when (val step = state.step) {
                    PickerStep.Books -> BookGrid(state, books, actions.onBook)

                    is PickerStep.Chapters ->
                        ChapterGrid(step.book, state.chapterCount, actions.onChapter)

                    is PickerStep.Verses -> VerseGrid(step, actions.onVerse)
                }
            }
        }
    }
}

@Composable
private fun TopBar(state: PickerUiState, onLeave: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val step = state.step
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TOP_BAR_HEIGHT)
            .padding(horizontal = SPACE_XS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val (icon, label) = when {
            state.closes -> R.drawable.ic_close to R.string.picker_close
            step is PickerStep.Verses -> R.drawable.ic_back to R.string.picker_back_chapters
            else -> R.drawable.ic_back to R.string.picker_back_books
        }
        IconButton(onClick = onLeave, modifier = Modifier.size(TARGET)) {
            Icon(
                painter = painterResource(icon),
                contentDescription = stringResource(label),
                tint = colors.ink
            )
        }
        Title(state, Modifier.weight(1f))
        Spacer(Modifier.width(TARGET))
    }
    HorizontalDivider(thickness = BORDER, color = colors.line)
}

@Composable
private fun Title(state: PickerUiState, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    val step = state.step
    val title = when (step) {
        PickerStep.Books -> R.string.picker_title_books
        is PickerStep.Chapters -> R.string.picker_title_chapters
        is PickerStep.Verses -> R.string.picker_title_verses
    }
    val subtitle = when (step) {
        PickerStep.Books -> state.versionName
        is PickerStep.Chapters -> "${step.book.name} · ${state.versionName}"
        is PickerStep.Verses -> "${step.book.name} ${step.chapter} · ${state.versionName}"
    }
    Column(
        modifier = modifier.padding(vertical = SPACE_XS),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(title),
            style = styles.title,
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = subtitle,
            style = styles.label,
            color = colors.muted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun Steps(step: PickerStep) {
    val name = stringResource(R.string.picker_steps)
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG, vertical = SPACE_SM)
            .semantics { contentDescription = name },
        horizontalArrangement = Arrangement.spacedBy(SPACE_XS),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        StepName(R.string.picker_step_book, step == PickerStep.Books)
        StepSeparator()
        StepName(R.string.picker_step_chapter, step is PickerStep.Chapters)
        StepSeparator()
        StepName(R.string.picker_step_verse, step is PickerStep.Verses)
    }
}

@Composable
private fun StepName(label: Int, current: Boolean) {
    val colors = EvangelizaTheme.colors
    val description = stringResource(R.string.picker_step_current)
    Text(
        text = stringResource(label),
        style = EvangelizaTheme.textStyles.caption,
        color = if (current) colors.ink else colors.muted,
        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
        modifier = Modifier.semantics {
            if (current) stateDescription = description
        }
    )
}

@Composable
private fun StepSeparator() {
    Icon(
        painter = painterResource(R.drawable.ic_chevron_right),
        contentDescription = null,
        tint = EvangelizaTheme.colors.muted,
        modifier = Modifier.size(STEP_ICON)
    )
}

@Composable
private fun Banner(banner: PickerBanner) {
    val colors = EvangelizaTheme.colors
    val styles = EvangelizaTheme.textStyles
    val shape = RoundedCornerShape(BANNER_RADIUS)
    Row(
        modifier = Modifier
            .padding(start = SPACE_LG, top = SPACE_MD, end = SPACE_LG)
            .fillMaxWidth()
            .background(colors.surface, shape)
            .border(BORDER, colors.muted, shape)
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = colors.accent
        )
        Column(verticalArrangement = Arrangement.spacedBy(SPACE_XXS)) {
            Text(text = bannerTitle(banner), style = styles.subtitle, color = colors.ink)
            Text(text = bannerBody(banner), style = styles.bodySm, color = colors.ink)
        }
    }
}

@Composable
private fun bannerTitle(banner: PickerBanner): String = when (banner) {
    is PickerBanner.BookMissing -> stringResource(R.string.na_book_title, banner.versionName)

    is PickerBanner.ChapterMissing ->
        stringResource(R.string.na_chapter_title, banner.bookName, banner.requestedChapter)
}

@Composable
private fun bannerBody(banner: PickerBanner): String = when (banner) {
    is PickerBanner.BookMissing -> {
        val book = banner.requestedBookName
            ?: stringResource(R.string.picker_unknown_book, banner.requestedBook)
        stringResource(
            R.string.na_book_body,
            "$book ${banner.requestedChapter}",
            banner.currentLabel
        )
    }

    is PickerBanner.ChapterMissing -> pluralStringResource(
        R.plurals.na_chapter_body,
        banner.chapterCount,
        banner.versionName,
        banner.bookName,
        banner.chapterCount,
        banner.currentLabel
    )
}
