package io.github.gamug.evangeliza.ui.charlar

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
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

private const val SKELETON_ROWS = 3
private const val SKELETON_TITLE_SHARE = 0.4f
private const val SKELETON_LINE_SHARE = 0.95f
private const val SKELETON_TAIL_SHARE = 0.7f
private val SKELETON_WIDTHS = listOf(SKELETON_TITLE_SHARE, SKELETON_LINE_SHARE, SKELETON_TAIL_SHARE)
private val SKELETON_HEIGHT = SPACE_LG - SPACE_2XS
private val EMPTY_ICON = Dp(value = 40f)
private val SKELETON_CARD_HEIGHT = Dp(value = 72f)

/** The .empty block of the mockup: an icon, a title and a line, centred. */
@Composable
internal fun EmptyBlock(
    @DrawableRes icon: Int,
    @StringRes title: Int,
    body: String,
    tag: String,
    modifier: Modifier = Modifier
) {
    val colors = EvangelizaTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG, vertical = SPACE_3XL)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SPACE_SM)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(EMPTY_ICON)
        )
        Text(
            text = stringResource(title),
            style = EvangelizaTheme.textStyles.subtitle,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Text(
            text = body,
            style = EvangelizaTheme.textStyles.body,
            color = colors.muted,
            textAlign = TextAlign.Center
        )
    }
}

/** "No se encontraron pasajes"; it is read aloud when it appears. */
@Composable
internal fun NoResultsBlock(modifier: Modifier = Modifier) {
    EmptyBlock(
        icon = R.drawable.ic_tab_search,
        title = R.string.charlar_no_results_title,
        body = stringResource(R.string.charlar_no_results_body),
        tag = CharlarTags.NO_RESULTS,
        modifier = modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
        }
    )
}

/** "No se encontraron versículos para tu pregunta"; it is read aloud when it appears. */
@Composable
internal fun NoVersesBlock(modifier: Modifier = Modifier) {
    EmptyBlock(
        icon = R.drawable.ic_tab_search,
        title = R.string.charlar_no_verses_title,
        body = stringResource(R.string.charlar_no_verses_body),
        tag = CharlarTags.NO_VERSES,
        modifier = modifier.semantics(mergeDescendants = true) {
            liveRegion = LiveRegionMode.Polite
        }
    )
}

/** Three skeleton cards and the polite "Buscando…". */
@Composable
internal fun SkeletonCards(modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    val searching = stringResource(R.string.charlar_searching)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG)
            .testTag(CharlarTags.SKELETON)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = searching
            },
        verticalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        repeat(SKELETON_ROWS) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = SKELETON_CARD_HEIGHT)
                    .padding(top = SPACE_SM),
                verticalArrangement = Arrangement.spacedBy(SPACE_SM)
            ) {
                SKELETON_WIDTHS.forEach { width ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(width)
                            .height(SKELETON_HEIGHT)
                            .background(colors.line, RoundedCornerShape(RADIUS_XS))
                    )
                }
            }
        }
    }
}

/** The texts of a banner: the [title], an optional [reason] line and the [body]. */
internal class BannerText(
    @StringRes val title: Int,
    @StringRes val body: Int,
    @StringRes val reason: Int? = null
)

/**
 * An error banner whose text is announced when it appears; [actions] are its buttons, which wrap onto another
 * line when they do not fit.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ErrorBanner(
    text: BannerText,
    tag: String,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {}
) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(RADIUS_LG)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG)
            .background(colors.surface, shape)
            .border(BORDER, colors.muted, shape)
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD)
            .testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_error),
            contentDescription = null,
            tint = colors.error
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(SPACE_2XS)
        ) {
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Assertive
                },
                verticalArrangement = Arrangement.spacedBy(SPACE_2XS)
            ) {
                Text(
                    text = stringResource(text.title),
                    style = EvangelizaTheme.textStyles.subtitle,
                    color = colors.ink
                )
                text.reason?.let {
                    Text(
                        text = stringResource(it),
                        style = EvangelizaTheme.textStyles.bodySm,
                        color = colors.ink
                    )
                }
                Text(
                    text = stringResource(text.body),
                    style = EvangelizaTheme.textStyles.bodySm,
                    color = colors.ink
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SPACE_XS),
                verticalArrangement = Arrangement.spacedBy(SPACE_XS)
            ) { actions() }
        }
    }
}

/** U-19: the banner of an AI mode that cannot run yet, with the way out through Buscar. */
@Composable
internal fun UnavailableBanner(
    blockId: Int,
    actions: BannerActions,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    ErrorBanner(
        text = BannerText(R.string.charlar_unavailable_title, R.string.charlar_unavailable_body),
        tag = CharlarTags.UNAVAILABLE,
        modifier = modifier
    ) {
        BannerPrimaryButton(
            label = R.string.charlar_use_buscar,
            icon = null,
            tag = CharlarTags.USE_BUSCAR,
            enabled = enabled
        ) { actions.onUseBuscar(blockId) }
        BannerButton(R.string.charlar_retry, CharlarTags.UNAVAILABLE_RETRY, enabled) {
            actions.onRetry(blockId)
        }
    }
}

/** The search could not read the version. */
@Composable
internal fun FailedBlock(
    blockId: Int,
    actions: BannerActions,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    ErrorBanner(
        text = BannerText(R.string.charlar_failed_title, R.string.charlar_failed_body),
        tag = CharlarTags.FAILED,
        modifier = modifier
    ) {
        BannerButton(R.string.charlar_retry, CharlarTags.FAILED_RETRY, enabled) {
            actions.onRetry(blockId)
        }
    }
}

/** A text button of a banner; dimmed while [enabled] is false, bold only in the AI failure banner ([bold]). */
@Composable
internal fun BannerButton(
    @StringRes label: Int,
    tag: String,
    enabled: Boolean,
    bold: Boolean = false,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .heightIn(min = TARGET)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .testTag(tag)
    ) {
        Text(
            text = stringResource(label),
            style = EvangelizaTheme.textStyles.body,
            fontWeight = if (bold) FontWeight.W700 else null,
            color = EvangelizaTheme.colors.accent
        )
    }
}

/** The filled button of a banner, with an optional [icon]; it is dimmed while [enabled] is false. */
@Composable
internal fun BannerPrimaryButton(
    @StringRes label: Int,
    @DrawableRes icon: Int?,
    tag: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = EvangelizaTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .heightIn(min = TARGET)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .testTag(tag),
        shape = RoundedCornerShape(RADIUS_MD),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent,
            contentColor = colors.onAccent,
            disabledContainerColor = colors.accent,
            disabledContentColor = colors.onAccent
        )
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(ICON_SMALL)
            )
        }
        Text(
            text = stringResource(label),
            style = EvangelizaTheme.textStyles.body,
            fontWeight = FontWeight.W700,
            modifier = Modifier.padding(start = if (icon != null) SPACE_SM else Dp(value = 0f))
        )
    }
}
