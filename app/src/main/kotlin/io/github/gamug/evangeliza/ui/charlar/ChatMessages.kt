package io.github.gamug.evangeliza.ui.charlar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.readerBodyStyle

private const val BUBBLE_MAX_SHARE = 0.85f
private val CHIP_RADIUS = SPACE_LG + SPACE_LG

/** What the Reader sent: at the end, up to 85 % of the width, with the corner next to the Reader small. */
@Composable
internal fun QueryBubble(text: String, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(
        topStart = RADIUS_LG,
        topEnd = RADIUS_LG,
        bottomEnd = RADIUS_XS,
        bottomStart = RADIUS_LG
    )
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(
            text = text,
            style = EvangelizaTheme.textStyles.body,
            color = colors.ink,
            modifier = Modifier
                .widthIn(max = maxWidth * BUBBLE_MAX_SHARE)
                .background(colors.surface, shape)
                .border(BORDER, colors.line, shape)
                .padding(horizontal = SPACE_LG, vertical = SPACE_MD)
                .testTag(CharlarTags.BUBBLE)
        )
    }
}

/** The full-width block that answers a query. */
@Composable
internal fun ChatBlock(
    block: ChatMessage.Block,
    actions: CharlarActions,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    when (val body = block.body) {
        is BlockBody.Searching -> if (body.skeleton) SkeletonCards(modifier)

        is BlockBody.Cards -> ResultsBlock(block, body, actions, modifier)

        is BlockBody.NoResults -> NoResultsBlock(modifier)

        is BlockBody.TooManyWords -> ErrorBanner(
            text = BannerText(R.string.charlar_too_many_title, R.string.charlar_too_many_body),
            tag = CharlarTags.TOO_MANY,
            modifier = modifier
        )

        is BlockBody.Failed -> FailedBlock(block.id, actions.banner, enabled, modifier)

        is BlockBody.Unavailable ->
            UnavailableBanner(block.id, actions.banner, enabled, modifier)

        is BlockBody.Waiting -> WaitingLine(body.phase, modifier)

        is BlockBody.Answer -> AnswerView(
            body,
            onOpenCitation = { actions.banner.onOpenCitation(it, block) },
            onOpenActions = { actions.banner.sheet.onOpenAnswer(block) },
            modifier = modifier
        )

        is BlockBody.NoVerses -> NoVersesBlock(modifier)

        is BlockBody.AnswerFailed ->
            FailureBanner(block.id, body.code.toAnswerFailure(), actions, enabled, modifier)
    }
}

@Composable
private fun ResultsBlock(
    block: ChatMessage.Block,
    body: BlockBody.Cards,
    actions: CharlarActions,
    modifier: Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(CharlarTags.RESULTS),
        verticalArrangement = Arrangement.spacedBy(SPACE_SM)
    ) {
        Text(
            text = stringResource(R.string.charlar_results_label, block.versionName),
            style = EvangelizaTheme.textStyles.subtitle,
            color = EvangelizaTheme.colors.muted,
            modifier = Modifier
                .padding(horizontal = SPACE_LG)
                .semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                }
        )
        body.items.forEach { item ->
            ResultCard(item) { actions.onOpenPassage(item, block) }
        }
        if (body.cutOff) CutOffNote(body.limit, actions.settings.onOpenSearch)
    }
}

@Composable
private fun ResultCard(item: BuscarItem, onOpen: () -> Unit) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(RADIUS_LG)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG)
            .background(colors.surface, shape)
            .border(BORDER, colors.line, shape)
            .padding(horizontal = SPACE_LG, vertical = SPACE_MD)
    ) {
        Column(
            modifier = Modifier
                .testTag(CharlarTags.card(item.id))
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(SPACE_2XS)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
            ) {
                Text(
                    text = item.reference,
                    style = EvangelizaTheme.textStyles.subtitle,
                    color = colors.ink,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (item.exactMatch) ExactChip()
            }
            Text(
                text = item.markedText(),
                style = readerBodyStyle(
                    EvangelizaTheme.reader.size,
                    EvangelizaTheme.reader.lineHeight
                ),
                color = colors.ink
            )
        }
        OpenChapterButton(item, onOpen)
    }
}

/** The text of the card, with the matched words in weight 700. */
internal fun BuscarItem.markedText(): AnnotatedString = buildAnnotatedString {
    append(text)
    marks.filter { it.end <= text.length }.forEach {
        addStyle(SpanStyle(fontWeight = FontWeight.W700), it.start, it.end)
    }
}

@Composable
private fun ExactChip() {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(CHIP_RADIUS)
    Row(
        modifier = Modifier
            .background(colors.surface, shape)
            .border(BORDER, colors.muted, shape)
            .padding(start = SPACE_SM, end = SPACE_MD, top = SPACE_2XS, bottom = SPACE_2XS),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SPACE_XS)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(ICON_SMALL)
        )
        Text(
            text = stringResource(R.string.charlar_chip_exact),
            style = EvangelizaTheme.textStyles.caption,
            color = colors.accent
        )
    }
}

@Composable
private fun OpenChapterButton(item: BuscarItem, onOpen: () -> Unit) {
    val description = stringResource(R.string.charlar_open_chapter_for, item.reference)
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        TextButton(
            onClick = onOpen,
            modifier = Modifier
                .heightIn(min = TARGET)
                .testTag(CharlarTags.open(item.id))
                .semantics { contentDescription = description }
        ) {
            Text(
                text = stringResource(R.string.charlar_open_chapter),
                style = EvangelizaTheme.textStyles.body,
                color = EvangelizaTheme.colors.accent
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = EvangelizaTheme.colors.accent
            )
        }
    }
}

/** The note after the last card when more matches exist; its button is hidden without [onOpenSettings]. */
@Composable
private fun CutOffNote(limit: Int, onOpenSettings: (() -> Unit)?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG)
            .testTag(CharlarTags.CUT_OFF)
    ) {
        Text(
            text = stringResource(R.string.charlar_cut_off, limit),
            style = EvangelizaTheme.textStyles.caption,
            color = EvangelizaTheme.colors.muted
        )
        if (onOpenSettings != null) {
            TextButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .heightIn(min = TARGET)
                    .testTag(CharlarTags.CUT_OFF_SETTINGS)
            ) {
                Text(
                    text = stringResource(R.string.charlar_cut_off_settings),
                    style = EvangelizaTheme.textStyles.body,
                    color = EvangelizaTheme.colors.accent
                )
            }
        }
    }
}
