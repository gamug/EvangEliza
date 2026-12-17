package io.github.gamug.evangeliza.ui.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange

/**
 * The handles and the toolbar of a free selection, over the box that holds the chapter text.
 * [viewport] is the reading area in the window; the toolbar hides while the selection is out of
 * it and while a finger drags the selection.
 */
@Composable
internal fun SelectionOverlay(
    state: ChapterTextState,
    actions: List<ToolbarAction>,
    viewport: Rect?,
    modifier: Modifier = Modifier
) {
    var window by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.onGloballyPositioned { window = it.positionInWindow() }) {
        val range = state.selection
        val layout = state.layout
        if (range != null && layout != null && !range.collapsed) {
            Handles(state, layout, range)
            val bounds = layout.selectionBounds(range).translate(state.origin)
            val shown = viewport == null ||
                (bounds.bottom + window.y > viewport.top && bounds.top + window.y < viewport.bottom)
            if (shown && !state.dragging) {
                SelectionToolbar(bounds, viewport?.top ?: 0f, actions)
            }
        }
    }
}

@Composable
private fun Handles(state: ChapterTextState, layout: ChapterTextLayout, range: TextRange) {
    val lift = with(LocalDensity.current) { HANDLE_LIFT.toPx() }
    val first = range.start <= range.end
    val startDragger =
        remember(state, lift) { HandleDragger(state, movesStart = true, liftPx = lift) }
    val endDragger =
        remember(state, lift) { HandleDragger(state, movesStart = false, liftPx = lift) }
    SelectionHandle(
        anchor = state.origin + layout.handleAnchor(range.start, start = first),
        tag = SELECTION_HANDLE_START_TAG,
        dragger = startDragger
    )
    SelectionHandle(
        anchor = state.origin + layout.handleAnchor(range.end, start = !first),
        tag = SELECTION_HANDLE_END_TAG,
        dragger = endDragger
    )
}
