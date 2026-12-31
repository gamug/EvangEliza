package io.github.gamug.evangeliza.ui.charlar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme

private val SHEET_RADIUS = Dp(value = 24f)
private val HANDLE_WIDTH = Dp(value = 40f)
private val HANDLE_HEIGHT = Dp(value = 4f)
private val HANDLE_GAP = Dp(value = 10f)
private val SHEET_SIDE = Dp(value = 18f)
private val SHEET_BOTTOM = Dp(value = 20f)
private val HANDLE_AREA = HANDLE_GAP + HANDLE_HEIGHT + HANDLE_GAP
private const val SHEET_MAX_SHARE = 0.9f

/** What the head of a sheet says: its [title], the name of its close button and the test [tag] of the sheet. */
internal class SheetHead(val title: String, val closeLabel: String, val tag: String)

/**
 * The frame of the sheets over the chat (S-23, S-24): a Material 3 modal sheet with a drag handle, a head with the
 * title, a [caption] and a 48 dp close button, a [body] that the caller scrolls and the [actions], always visible
 * under the body. The sheet grows with its body up to 90 % of the window. The scrim, a swipe down and Back all call
 * [onClose].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatSheetFrame(
    head: SheetHead,
    onClose: () -> Unit,
    caption: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    body: @Composable BoxScope.() -> Unit
) {
    val colors = EvangelizaTheme.colors
    // Read in the window of the chat: the window of the sheet is only as tall as its content.
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val maxHeight =
        with(LocalDensity.current) { (windowHeight * SHEET_MAX_SHARE).toDp() } - HANDLE_AREA
    ModalBottomSheet(
        onDismissRequest = onClose,
        modifier = Modifier.testTag(head.tag),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = SHEET_RADIUS, topEnd = SHEET_RADIUS),
        containerColor = colors.surface,
        scrimColor = colors.scrim,
        dragHandle = { DragHandle() },
        // The bar inset is added inside the 90 % cap below, so the sheet never grows past it.
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .navigationBarsPadding()
                .padding(start = SHEET_SIDE, end = SHEET_SIDE, bottom = SHEET_BOTTOM)
                .semantics { paneTitle = head.title }
        ) {
            SheetHeadRow(head, onClose, caption)
            Box(modifier = Modifier.weight(1f, fill = false), content = body)
            Box(modifier = Modifier.padding(top = SPACE_LG)) { actions() }
        }
    }
}

@Composable
private fun DragHandle() {
    Box(
        modifier = Modifier
            .padding(vertical = HANDLE_GAP)
            .width(HANDLE_WIDTH)
            .size(width = HANDLE_WIDTH, height = HANDLE_HEIGHT)
            .background(EvangelizaTheme.colors.line, RoundedCornerShape(HANDLE_HEIGHT))
    )
}

@Composable
private fun SheetHeadRow(head: SheetHead, onClose: () -> Unit, caption: @Composable () -> Unit) {
    val colors = EvangelizaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = head.title,
                style = EvangelizaTheme.textStyles.subtitle,
                color = colors.ink,
                modifier = Modifier
                    .padding(top = SPACE_MD)
                    .semantics { heading() }
            )
            caption()
        }
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .size(TARGET)
                .testTag(head.tag + "_close")
                .semantics { contentDescription = head.closeLabel }
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = null,
                tint = colors.ink,
                modifier = Modifier.size(ICON)
            )
        }
    }
}
