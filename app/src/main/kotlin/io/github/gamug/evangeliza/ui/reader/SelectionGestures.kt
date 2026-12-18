package io.github.gamug.evangeliza.ui.reader

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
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
 * The gestures of the chapter text: with [longPress], a long-press selects the word under the
 * finger and a drag from there extends it, also across verses. A plain tap clears a free
 * selection; with none shown it calls [onTapVerse] with the verse under the finger. Anything
 * else, such as a scroll or a swipe, is left to the parents of the text.
 */
@Composable
internal fun Modifier.selectionGestures(
    state: ChapterTextState,
    longPress: Boolean,
    onTapVerse: ((Int) -> Unit)?
): Modifier {
    val haptic = LocalHapticFeedback.current
    val longPressNow by rememberUpdatedState(longPress)
    val tapNow by rememberUpdatedState(onTapVerse)
    return pointerInput(state) {
        awaitEachGesture {
            selectionGesture(state, haptic, longPressNow) { tapNow?.invoke(it) }
        }
    }
}

private suspend fun AwaitPointerEventScope.selectionGesture(
    state: ChapterTextState,
    haptic: HapticFeedback,
    longPress: Boolean,
    onTapVerse: (Int) -> Unit
) {
    val down = awaitFirstDown(requireUnconsumed = false)
    val press = if (longPress) awaitLongPressOrCancellation(down.id) else null
    when {
        press != null -> selectAndExtend(press, state, haptic)

        longPress -> if (releasedWithoutMoving(down)) tapped(state, down, onTapVerse)

        else -> {
            val up = waitForUpOrCancellation()
            if (up != null && movedLessThanSlop(down, up)) tapped(state, down, onTapVerse)
        }
    }
}

// A tap on the text clears a free selection and opens no menu; with none, it taps the verse.
private fun tapped(state: ChapterTextState, down: PointerInputChange, onTapVerse: (Int) -> Unit) {
    if (state.selection != null) {
        state.selection = null
    } else {
        val verse = state.layout?.offsetAt(down.position)?.let { state.paragraph?.verseAt(it) }
        if (verse != null) onTapVerse(verse)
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
    return now != null && !now.pressed && movedLessThanSlop(down, now)
}

private fun AwaitPointerEventScope.movedLessThanSlop(
    down: PointerInputChange,
    now: PointerInputChange
): Boolean = (now.position - down.position).getDistance() <= viewConfiguration.touchSlop

internal fun TextRange.extendedTo(offset: Int): TextRange = when {
    offset < min -> TextRange(offset, max)
    offset > max -> TextRange(min, offset)
    else -> this
}
