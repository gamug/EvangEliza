package io.github.gamug.evangeliza.ui.charlar

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.bible.BundledVersions
import io.github.gamug.evangeliza.domain.charlar.AnswerCopyWords
import io.github.gamug.evangeliza.domain.charlar.formatAnswerCopy
import io.github.gamug.evangeliza.ui.reader.CopiedNotice
import io.github.gamug.evangeliza.ui.reader.copyPassage
import io.github.gamug.evangeliza.ui.reader.showsCopiedNotice
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.launch

/**
 * S-24, the sheet of one answer (FR-027): the question and the answer scroll together, the chips are plain labels,
 * and Copiar and Compartir stay under them. Copiar keeps the sheet open; Compartir closes it. "Respuesta copiada"
 * shows only where the system does not confirm the copy ([sdk] below Android 13).
 */
@Composable
internal fun AnswerSheet(
    block: ChatMessage.Block,
    question: String,
    actions: SheetActions,
    sdk: Int = Build.VERSION.SDK_INT
) {
    val body = block.body as? BlockBody.Answer ?: return
    val words = AnswerCopyWords(
        interpretation = stringResource(R.string.charlar_interpretation),
        traditions = stringResource(R.string.charlar_traditions),
        ending = stringResource(R.string.charlar_copy_ending)
    )
    val text = remember(block, question, words) {
        val short = BundledVersions.shortNameOf(body.answer.versionCode) ?: block.versionName
        formatAnswerCopy(question, body.answer, body.books, short, words)
    }
    val notices = remember { SnackbarHostState() }
    ChatSheetFrame(
        head = SheetHead(
            title = stringResource(R.string.charlar_sheet_title),
            closeLabel = stringResource(R.string.charlar_sheet_close),
            tag = CharlarTags.ANSWER_SHEET
        ),
        onClose = actions.onClose,
        caption = {
            Text(
                text = stringResource(R.string.charlar_sheet_caption, block.versionName),
                style = EvangelizaTheme.textStyles.caption,
                color = EvangelizaTheme.colors.muted
            )
        },
        actions = { SheetButtons(text, notices, sdk, actions) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = SPACE_MD)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(SPACE_MD)
        ) {
            Text(
                text = stringResource(R.string.charlar_sheet_question, question),
                style = EvangelizaTheme.textStyles.caption,
                color = EvangelizaTheme.colors.muted,
                modifier = Modifier
                    .padding(horizontal = SPACE_LG)
                    .testTag(CharlarTags.ANSWER_SHEET_QUESTION)
            )
            AnswerContent(body.answer, body.books, onOpenCitation = null)
            if (body.answer.truncated) TruncatedLine()
        }
        CopiedNotice(notices, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun SheetButtons(
    text: String,
    notices: SnackbarHostState,
    sdk: Int,
    actions: SheetActions
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.charlar_sheet_title)
    val copied = stringResource(R.string.charlar_sheet_copied)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SPACE_SM),
        verticalArrangement = Arrangement.spacedBy(SPACE_SM)
    ) {
        SheetButton(
            icon = R.drawable.ic_copy,
            label = stringResource(R.string.reader_selection_copy),
            tag = CharlarTags.ANSWER_SHEET_COPY
        ) {
            scope.launch {
                clipboard.copyPassage(text, label)
                if (showsCopiedNotice(sdk)) {
                    notices.currentSnackbarData?.dismiss()
                    notices.showSnackbar(copied)
                }
            }
        }
        SheetButton(
            icon = R.drawable.ic_share,
            label = stringResource(R.string.reader_selection_share),
            tag = CharlarTags.ANSWER_SHEET_SHARE
        ) {
            actions.onShare(text)
            actions.onClose()
        }
    }
}

@Composable
private fun SheetButton(icon: Int, label: String, tag: String, onClick: () -> Unit) {
    val colors = EvangelizaTheme.colors
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = TARGET)
            .testTag(tag),
        shape = RoundedCornerShape(RADIUS_MD),
        border = BorderStroke(BORDER, colors.muted),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface,
            contentColor = colors.accent
        )
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(ICON_SMALL)
        )
        Text(
            text = label,
            style = EvangelizaTheme.textStyles.body,
            fontWeight = FontWeight.W700,
            modifier = Modifier.padding(start = SPACE_SM)
        )
    }
}
