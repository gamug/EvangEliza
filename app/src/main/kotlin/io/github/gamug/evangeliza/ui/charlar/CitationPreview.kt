package io.github.gamug.evangeliza.ui.charlar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.charlar.Citation
import io.github.gamug.evangeliza.domain.charlar.reference
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import io.github.gamug.evangeliza.ui.theme.readerBodyStyle
import io.github.gamug.evangeliza.ui.theme.verseNumberFontSize

/**
 * S-23, the preview of a verified citation (FR-020): the reference, the version of the answer with "Verificada", the
 * verses in the reading face and "Abrir capítulo", which opens the chapter at the first verse.
 */
@Composable
internal fun CitationPreview(
    block: ChatMessage.Block,
    books: Map<Int, String>,
    citation: Citation,
    actions: SheetActions
) {
    ChatSheetFrame(
        head = SheetHead(
            title = citation.reference(books),
            closeLabel = stringResource(R.string.charlar_preview_close),
            tag = CharlarTags.PREVIEW
        ),
        onClose = actions.onClose,
        caption = { PreviewCaption(block.versionName) },
        actions = { OpenChapterBar { actions.onOpenVerse(citation.verses.first().id, block) } }
    ) {
        PreviewText(citation)
    }
}

@Composable
private fun PreviewCaption(versionName: String) {
    val colors = EvangelizaTheme.colors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(SPACE_SM),
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = versionName,
            style = EvangelizaTheme.textStyles.caption,
            color = colors.muted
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

@Composable
private fun PreviewText(citation: Citation) {
    val resources = LocalResources.current
    val size = EvangelizaTheme.reader.size
    val spoken = citation.verses.joinToString(" ") { verse ->
        resources.getString(R.string.charlar_verse_a11y, verse.id.verse) + " " + verse.text
    }
    Text(
        text = citationText(citation, verseNumberFontSize(size), EvangelizaTheme.colors.accent),
        style = readerBodyStyle(size, EvangelizaTheme.reader.lineHeight),
        color = EvangelizaTheme.colors.ink,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = SPACE_MD)
            .verticalScroll(rememberScrollState())
            .clearAndSetSemantics {
                testTag = CharlarTags.PREVIEW_TEXT
                contentDescription = spoken
            }
    )
}

@Composable
private fun OpenChapterBar(onOpen: () -> Unit) {
    val colors = EvangelizaTheme.colors
    Button(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TARGET)
            .testTag(CharlarTags.PREVIEW_OPEN),
        shape = RoundedCornerShape(RADIUS_MD),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent,
            contentColor = colors.onAccent
        )
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_tab_book),
            contentDescription = null,
            modifier = Modifier.size(ICON_SMALL)
        )
        Text(
            text = stringResource(R.string.charlar_open_chapter),
            style = EvangelizaTheme.textStyles.body,
            fontWeight = FontWeight.W700,
            modifier = Modifier.padding(start = SPACE_SM)
        )
    }
}
