package io.github.gamug.evangeliza.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlin.math.roundToInt

internal const val SELECTION_HANDLE_START_TAG = "selection_handle_start"
internal const val SELECTION_HANDLE_END_TAG = "selection_handle_end"

private val TARGET = Dp(value = 48f)
private val DROP = Dp(value = 22f)
private val DROP_TOP = Dp(value = 5f)
private val LIFT = Dp(value = 12f)
private const val DROP_TURN = 45f
private const val FULL_ROUND = 50

/** Moves one end of the selection with the finger; the other end stays where it was. */
internal class HandleDragger(
    private val state: ChapterTextState,
    private val movesStart: Boolean,
    private val liftPx: Float
) {
    private var fixed = 0
    private var point = Offset.Zero

    fun begin() {
        val range = state.selection
        val layout = state.layout
        if (range != null && layout != null) {
            val moving = if (movesStart) range.start else range.end
            fixed = if (movesStart) range.end else range.start
            // The finger holds the handle under the line; the line it means is the one above.
            point = layout.handleAnchor(moving, start = moving <= fixed) - Offset(0f, liftPx)
            state.dragging = true
        }
    }

    fun drag(delta: Offset) {
        point += delta
        val layout = state.layout
        if (layout != null && state.dragging) {
            val offset = layout.offsetAt(point)
            // A handle may cross the other one, but the selection never collapses.
            if (offset != fixed) {
                state.selection =
                    if (movesStart) TextRange(offset, fixed) else TextRange(fixed, offset)
            }
        }
    }

    fun end() {
        state.dragging = false
    }
}

/** A drop in the accent colour at [anchor], in a 48 dp target that drags one end of the selection. */
@Composable
internal fun SelectionHandle(anchor: Offset, tag: String, dragger: HandleDragger) {
    val colors = EvangelizaTheme.colors
    Box(
        modifier = Modifier
            .offset {
                IntOffset((anchor.x - TARGET.toPx() / 2).roundToInt(), anchor.y.roundToInt())
            }
            .size(TARGET)
            .testTag(tag)
            .pointerInput(dragger) {
                detectDragGestures(
                    onDragStart = { dragger.begin() },
                    onDragEnd = { dragger.end() },
                    onDragCancel = { dragger.end() }
                ) { change, amount ->
                    change.consume()
                    dragger.drag(amount)
                }
            }
    ) {
        // A square with one sharp corner, turned so that the corner points up at the text.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = DROP_TOP)
                .size(DROP)
                .rotate(DROP_TURN)
                .background(
                    colors.accent,
                    RoundedCornerShape(
                        topStartPercent = 0,
                        topEndPercent = FULL_ROUND,
                        bottomEndPercent = FULL_ROUND,
                        bottomStartPercent = FULL_ROUND
                    )
                )
        )
    }
}

/** How far above the bottom of its line a handle's finger is taken to point. */
internal val HANDLE_LIFT: Dp = LIFT
