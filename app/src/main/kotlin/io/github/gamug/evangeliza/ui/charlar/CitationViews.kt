package io.github.gamug.evangeliza.ui.charlar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.charlar.Citation
import io.github.gamug.evangeliza.domain.charlar.reference
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private val CHIP_RADIUS = SPACE_LG + SPACE_LG
private val RULE_WIDTH = Dp(value = 2f)
private val VERSE_NUMBER_SIZE = 10.sp

/** What a screen reader says for a quote: "Cita, Efesios 2:8." and then "Versículo 8." before each verse. */
@Composable
private fun Citation.quoteDescription(books: Map<Int, String>): String {
    val resources = LocalResources.current
    val head = resources.getString(R.string.charlar_quote_a11y, reference(books))
    return verses.joinToString(" ", prefix = "$head ") { verse ->
        resources.getString(R.string.charlar_verse_a11y, verse.id.verse) + " " + verse.text
    }
}

/**
 * A verse the app verified (adr-008): an indented block with a 2 dp rule at the start, in the reading face. The verse
 * numbers are small and raised; a screen reader hears "Versículo N." instead of the number.
 */
@Composable
internal fun QuoteView(citation: Citation, books: Map<Int, String>, modifier: Modifier = Modifier) {
    val colors = EvangelizaTheme.colors
    val description = citation.quoteDescription(books)
    val tag = CharlarTags.quote(citation.verses.first().id)
    val text = citationText(citation, VERSE_NUMBER_SIZE, colors.accent)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SPACE_LG + SPACE_LG, end = SPACE_LG)
            .height(IntrinsicSize.Min)
            .clearAndSetSemantics {
                testTag = tag
                contentDescription = description
            },
        horizontalArrangement = Arrangement.spacedBy(SPACE_MD)
    ) {
        Box(
            modifier = Modifier
                .width(RULE_WIDTH)
                .fillMaxHeight()
                .background(colors.line)
        )
        Text(
            text = text,
            style = EvangelizaTheme.textStyles.readQuote,
            color = colors.ink,
            modifier = Modifier.weight(1f)
        )
    }
}

/** The verses of [citation], each after its small raised number, in one text. */
internal fun citationText(
    citation: Citation,
    numberSize: TextUnit,
    numberColor: Color
): AnnotatedString = buildAnnotatedString {
    citation.verses.forEachIndexed { index, verse ->
        if (index > 0) append(" ")
        withStyle(
            SpanStyle(
                color = numberColor,
                fontWeight = FontWeight.Bold,
                fontSize = numberSize,
                baselineShift = BaselineShift.Superscript
            )
        ) { append(verse.id.verse.toString()) }
        append(" ")
        append(verse.text)
    }
}

/**
 * The chips of [citations], in a row that wraps, under the text that holds their tags. A null [onOpen] makes them
 * plain labels.
 */
@Composable
internal fun CitationChips(
    citations: List<Citation>,
    books: Map<Int, String>,
    onOpen: ((Citation) -> Unit)?,
    modifier: Modifier = Modifier
) {
    if (citations.isEmpty()) return
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SPACE_LG),
        horizontalArrangement = Arrangement.spacedBy(SPACE_SM),
        verticalArrangement = Arrangement.spacedBy(SPACE_SM)
    ) {
        citations.forEach { citation ->
            CitationChip(citation, books, onOpen?.let { open -> { open(citation) } })
        }
    }
}

/**
 * A verified citation as a button (FR-020): the reference and "Verificada", at least 48 dp tall, named
 * "Efesios 2:8, Verificada. Ver vista previa". The label wraps when the text is large.
 */
@Composable
private fun CitationChip(citation: Citation, books: Map<Int, String>, onClick: (() -> Unit)?) {
    val colors = EvangelizaTheme.colors
    val shape = RoundedCornerShape(CHIP_RADIUS)
    val reference = citation.reference(books)
    val name = if (onClick == null) {
        stringResource(R.string.charlar_citation_label_a11y, reference)
    } else {
        stringResource(R.string.charlar_citation_a11y, reference)
    }
    FlowRow(
        modifier = Modifier
            .heightIn(min = TARGET)
            .clip(shape)
            .background(colors.surface, shape)
            .border(BORDER, colors.muted, shape)
            .then(
                if (onClick == null) {
                    Modifier
                } else {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                }
            )
            .padding(horizontal = SPACE_MD, vertical = SPACE_SM)
            .testTag(CharlarTags.citation(citation.verses.first().id))
            .semantics(mergeDescendants = true) { contentDescription = name },
        horizontalArrangement = Arrangement.spacedBy(SPACE_SM),
        verticalArrangement = Arrangement.spacedBy(SPACE_XS),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = reference,
            style = EvangelizaTheme.textStyles.bodySm.copy(fontWeight = FontWeight.W600),
            color = colors.accent
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SPACE_XS)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = colors.success,
                modifier = Modifier.size(ICON_SMALL)
            )
            Text(
                text = stringResource(R.string.charlar_verified),
                style = EvangelizaTheme.textStyles.caption,
                color = colors.success
            )
        }
    }
}
