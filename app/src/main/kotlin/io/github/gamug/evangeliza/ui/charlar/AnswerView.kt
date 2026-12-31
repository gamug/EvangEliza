package io.github.gamug.evangeliza.ui.charlar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.charlar.AnswerBlock
import io.github.gamug.evangeliza.domain.charlar.AnswerPart
import io.github.gamug.evangeliza.domain.charlar.AnswerSection
import io.github.gamug.evangeliza.domain.charlar.CheckedAnswer
import io.github.gamug.evangeliza.domain.charlar.Citation
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

/**
 * The answer of Buscar en detalle (FR-022, AC-FR019-01, AC-FR020-01): the label, the sections in the order of the
 * model, the note of the dropped citations, the line of a cut answer and the foot with "Acciones de la respuesta".
 * It uses the whole width.
 */
@Composable
internal fun AnswerView(
    body: BlockBody.Answer,
    onOpenCitation: (Citation) -> Unit,
    onOpenActions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val answer = body.answer
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(CharlarTags.ANSWER),
        verticalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        AnswerContent(answer, body.books, onOpenCitation)
        if (answer.dropped > 0) DroppedNote(answer.dropped)
        if (answer.truncated) TruncatedLine()
        AnswerFoot(onOpenActions)
    }
}

/**
 * The label and the sections of [answer], in the order of the model. The chips open their preview through
 * [onOpenCitation]; null makes them plain labels (the sheet of the answer).
 */
@Composable
internal fun AnswerContent(
    answer: CheckedAnswer,
    books: Map<Int, String>,
    onOpenCitation: ((Citation) -> Unit)?,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        AnswerLabel()
        answer.sections.forEach { SectionView(it, books, onOpenCitation) }
    }
}

/** The foot of every answer: one 48 dp button, at the end, that opens the sheet of the answer. */
@Composable
private fun AnswerFoot(onOpen: () -> Unit) {
    val name = stringResource(R.string.charlar_answer_actions)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG),
        horizontalArrangement = Arrangement.End
    ) {
        IconButton(
            onClick = onOpen,
            modifier = Modifier
                .size(TARGET)
                .testTag(CharlarTags.ANSWER_ACTIONS)
                .semantics { contentDescription = name }
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_more),
                contentDescription = null,
                tint = EvangelizaTheme.colors.ink,
                modifier = Modifier.size(ICON)
            )
        }
    }
}

@Composable
private fun AnswerLabel() {
    val colors = EvangelizaTheme.colors
    Row(
        modifier = Modifier.padding(horizontal = SPACE_LG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SPACE_SM)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_sparkle),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(ICON_SMALL)
        )
        Text(
            text = stringResource(R.string.charlar_answer_label),
            style = EvangelizaTheme.textStyles.label,
            color = colors.muted
        )
    }
}

@Composable
private fun SectionView(
    section: AnswerSection,
    books: Map<Int, String>,
    onOpen: ((Citation) -> Unit)?
) {
    val bodyStyle = EvangelizaTheme.textStyles.body
    when (section.part) {
        AnswerPart.EXPLANATION -> Blocks(section.blocks, books, bodyStyle, onOpen)

        AnswerPart.INTERPRETATION -> {
            Text(
                text = stringResource(R.string.charlar_interpretation),
                style = EvangelizaTheme.textStyles.subtitle,
                color = EvangelizaTheme.colors.ink,
                modifier = Modifier
                    .padding(horizontal = SPACE_LG)
                    .semantics { heading() }
            )
            Blocks(section.blocks, books, bodyStyle, onOpen)
        }

        AnswerPart.TRADITIONS ->
            TraditionsCard(section.blocks, books, EvangelizaTheme.textStyles.bodySm, onOpen)
    }
}

@Composable
private fun Blocks(
    blocks: List<AnswerBlock>,
    books: Map<Int, String>,
    style: TextStyle,
    onOpen: ((Citation) -> Unit)?
) {
    blocks.forEach { block ->
        Column(verticalArrangement = Arrangement.spacedBy(SPACE_SM)) {
            when (block) {
                is AnswerBlock.Paragraph -> {
                    Text(
                        text = block.text,
                        style = style,
                        color = EvangelizaTheme.colors.ink,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SPACE_LG)
                    )
                    CitationChips(block.citations, books, onOpen)
                }

                is AnswerBlock.Quote -> {
                    QuoteView(block.citation, books)
                    CitationChips(listOf(block.citation), books, onOpen)
                }
            }
        }
    }
}

/** The note of the traditions (UC-005-ALT1): the words are the model's own; the app adds none. */
@Composable
private fun TraditionsCard(
    blocks: List<AnswerBlock>,
    books: Map<Int, String>,
    style: TextStyle,
    onOpen: ((Citation) -> Unit)?
) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(RADIUS_MD)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG)
            .background(colors.surface, shape)
            .border(BORDER, colors.line, shape)
            .padding(SPACE_MD)
            .testTag(CharlarTags.TRADITIONS),
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(ICON)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(SPACE_SM)
        ) {
            Text(
                text = stringResource(R.string.charlar_traditions),
                style = style.copy(fontWeight = FontWeight.Bold),
                color = colors.ink
            )
            Blocks(blocks, books, style, onOpen)
        }
    }
}

/** "Se omitieron N citas…" with a Detalles button that opens one more line in place. */
@Composable
private fun DroppedNote(dropped: Int) {
    val colors = EvangelizaTheme.colors
    var open by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG)
            .testTag(CharlarTags.DROPPED)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SPACE_SM)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_info),
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(ICON_SMALL)
            )
            Text(
                text = pluralStringResource(R.plurals.charlar_dropped, dropped, dropped),
                style = EvangelizaTheme.textStyles.caption,
                color = colors.muted,
                modifier = Modifier.weight(1f)
            )
            DetailsButton(open) { open = it }
        }
        if (open) {
            Text(
                text = pluralStringResource(R.plurals.charlar_dropped_more, dropped, dropped),
                style = EvangelizaTheme.textStyles.caption,
                color = colors.muted,
                modifier = Modifier.testTag(CharlarTags.DROPPED_MORE)
            )
        }
    }
}

/** "Detalles" or "Ocultar detalles": it also offers TalkBack the expand and collapse actions. */
@Composable
private fun DetailsButton(open: Boolean, onChange: (Boolean) -> Unit) {
    TextButton(
        onClick = { onChange(!open) },
        modifier = Modifier
            .heightIn(min = TARGET)
            .testTag(CharlarTags.DROPPED_TOGGLE)
            .semantics {
                if (open) {
                    collapse {
                        onChange(false)
                        true
                    }
                } else {
                    expand {
                        onChange(true)
                        true
                    }
                }
            }
    ) {
        Text(
            text = stringResource(
                if (open) R.string.charlar_details_hide else R.string.charlar_details
            ),
            style = EvangelizaTheme.textStyles.body,
            color = EvangelizaTheme.colors.accent
        )
    }
}

/** The answer was cut by the provider; there is no Reintentar (the Reader asks again in the field). */
@Composable
internal fun TruncatedLine() {
    val colors = EvangelizaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG)
            .testTag(CharlarTags.TRUNCATED),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SPACE_SM)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_info),
            contentDescription = null,
            tint = colors.muted,
            modifier = Modifier.size(ICON_SMALL)
        )
        Text(
            text = stringResource(R.string.charlar_truncated),
            style = EvangelizaTheme.textStyles.caption,
            color = colors.muted
        )
    }
}
