package io.github.gamug.evangeliza.ui.reader

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange

/**
 * The gestures of the chapter text: a long-press selects the word under the finger and a drag
 * from there extends it, also across verses; a plain tap clears a selection. Anything else, such
 * as a scroll or a swipe, is left to the parents of the text.
 */
@Composable
internal fun Modifier.selectionGestures(state: ChapterTextState): Modifier {
    val haptic = LocalHapticFeedback.current
    return pointerInput(state) {
        awaitEachGesture { selectionGesture(state, haptic) }
    }
}

private suspend fun AwaitPointerEventScope.selectionGesture(
    state: ChapterTextState,
    haptic: HapticFeedback
) {
    val down = awaitFirstDown(requireUnconsumed = false)
    val press = awaitLongPressOrCancellation(down.id)
    if (press == null) {
        if (releasedWithoutMoving(down)) state.selection = null
    } else {
        selectAndExtend(press, state, haptic)
    }
}

private suspend fun AwaitPointerEventScope.selectAndExtend(
    press: PointerInputChange,
    state: ChapterTextState,
    haptic: HapticFeedback
) {
    val layout = state.layout
    val word = layout?.wordAt(layout.offsetAt(press.position))
    if (word != null && !word.collapsed) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        state.selection = word
        state.dragging = true
        try {
            drag(press.id) { change ->
                state.layout?.let {
                    state.selection = word.extendedTo(it.offsetAt(change.position))
                }
                change.consume()
            }
        } finally {
            state.dragging = false
        }
        // The lift of the finger ends this gesture; nothing else may treat it as a tap.
        currentEvent.changes.forEach { it.consume() }
    }
}

// A tap ends before the long-press time and before the finger leaves the touch slop; a quick
// swipe can end the wait with the lift of the finger far from where it came down.
private fun AwaitPointerEventScope.releasedWithoutMoving(down: PointerInputChange): Boolean {
    val now = currentEvent.changes.firstOrNull { it.id == down.id }
    return now != null && !now.pressed &&
        (now.position - down.position).getDistance() <= viewConfiguration.touchSlop
}

internal fun TextRange.extendedTo(offset: Int): TextRange = when {
    offset < min -> TextRange(offset, max)
    offset > max -> TextRange(min, offset)
    else -> this
}
