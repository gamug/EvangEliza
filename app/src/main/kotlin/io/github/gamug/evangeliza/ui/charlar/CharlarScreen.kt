package io.github.gamug.evangeliza.ui.charlar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.reader.MenuButton
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private val TOP_BAR_HEIGHT = Dp(value = 56f)
private val MENU_TARGET = Dp(value = 48f)
private val ANNOUNCEMENT_SIZE = Dp(value = 1f)

/**
 * S-13 in Buscar and the other modes (FR-015, FR-049): the chat log, the compose field and the
 * mode list box. [announcement] is read aloud politely when it changes, like "Modo: Buscar".
 */
@Composable
fun CharlarScreen(
    state: CharlarUiState,
    actions: CharlarActions,
    modifier: Modifier = Modifier,
    announcement: String = "",
    fieldFocus: FocusRequester = remember { FocusRequester() }
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(EvangelizaTheme.colors.bg)
            .imePadding()
    ) {
        TopBar(state.versionName, actions.settings.onOpenDrawer)
        ChatLog(state, actions, Modifier.weight(1f))
        if (state.showsNotice) {
            NoticeCard(actions.banner.notice.onAcknowledge, Modifier.padding(vertical = SPACE_SM))
        } else {
            state.visibleDownloadCard()?.let {
                DownloadCardView(it, actions.banner.download, Modifier.padding(vertical = SPACE_SM))
            }
        }
        ChatFailureNotice(state.failure, actions.banner.notice)
        ComposeField(state, actions, fieldFocus)
        ModeListBox(state.mode, actions.onSelectMode)
        if (announcement.isNotEmpty()) Announcement(announcement)
        ChatSheets(state, actions.banner.sheet)
    }
}

/** The sheet over the chat, if one is open and its answer is still there. */
@Composable
private fun ChatSheets(state: CharlarUiState, actions: SheetActions) {
    val sheet = state.sheet ?: return
    val block = state.block(sheet.blockId)
    val body = block?.body as? BlockBody.Answer
    if (block != null && body != null) {
        when (sheet) {
            is ChatSheet.Preview -> CitationPreview(block, body.books, sheet.citation, actions)

            is ChatSheet.Answer -> state.query(block.queryId)?.let {
                AnswerSheet(block, it.text, actions)
            }
        }
    }
}

@Composable
private fun TopBar(versionName: String, onOpenDrawer: (() -> Unit)?) {
    val colors = EvangelizaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TOP_BAR_HEIGHT)
            .padding(horizontal = SPACE_XS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The room on each side keeps the title centred, with the button or without it.
        if (onOpenDrawer == null) {
            Spacer(Modifier.width(MENU_TARGET))
        } else {
            MenuButton(stringResource(R.string.saved_chats_menu_a11y), onOpenDrawer)
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.charlar_title),
                style = EvangelizaTheme.textStyles.title,
                color = colors.ink,
                modifier = Modifier.semantics { heading() }
            )
            if (versionName.isNotEmpty()) {
                Text(
                    text = versionName,
                    style = EvangelizaTheme.textStyles.label,
                    color = colors.muted
                )
            }
        }
        Spacer(Modifier.width(MENU_TARGET))
    }
    HorizontalDivider(thickness = BORDER, color = colors.line)
}

@Composable
private fun ChatLog(state: CharlarUiState, actions: CharlarActions, modifier: Modifier) {
    val log = stringResource(R.string.charlar_log)
    val listState = rememberLazyListState()
    LaunchedEffect(state.messages.size, state.endsInBanner, state.openings) {
        if (state.messages.isNotEmpty()) listState.scrollToItem(state.messages.lastIndex)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag(CharlarTags.LOG)
            .semantics { contentDescription = log }
    ) {
        if (state.messages.isEmpty()) {
            EmptyChat(state)
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = SPACE_LG),
                verticalArrangement = Arrangement.spacedBy(SPACE_LG)
            ) {
                items(state.messages, key = { it.id }) { message ->
                    when (message) {
                        is ChatMessage.Query -> QueryBubble(message.text)
                        is ChatMessage.Block -> ChatBlock(message, actions, enabled = !state.busy)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChat(state: CharlarUiState) {
    if (state.mode == EffortMode.BUSCAR) {
        EmptyBlock(
            icon = R.drawable.ic_tab_search,
            title = R.string.charlar_empty_buscar_title,
            body = stringResource(R.string.charlar_empty_buscar_body),
            tag = CharlarTags.EMPTY
        )
    } else {
        EmptyBlock(
            icon = R.drawable.ic_tab_chat,
            title = R.string.charlar_empty_detalle_title,
            body = stringResource(R.string.charlar_empty_detalle_body, state.versionName),
            tag = CharlarTags.EMPTY
        )
    }
}

/** A text nobody sees that is read aloud when it changes. */
@Composable
private fun Announcement(text: String) {
    Text(
        text = text,
        color = Color.Transparent,
        modifier = Modifier
            .size(ANNOUNCEMENT_SIZE)
            .testTag(CharlarTags.ANNOUNCEMENT)
            .semantics { liveRegion = LiveRegionMode.Polite }
    )
}
