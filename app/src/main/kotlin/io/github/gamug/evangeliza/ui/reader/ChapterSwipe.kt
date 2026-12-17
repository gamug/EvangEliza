package io.github.gamug.evangeliza.ui.reader

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

// Thresholds of the chapter swipe (docs/DESIGN.md, S-02).
private val SWIPE_DISTANCE = Dp(value = 60f)
private val FLING_VELOCITY = Dp(value = 800f)
private val FLING_MIN_DISTANCE = Dp(value = 24f)
private val EDGE_CAP = Dp(value = 48f)
private const val EDGE_DAMPING = 0.3f
private const val SETTLE_MILLIS = 250
private const val EASE_X1 = 0.25f
private const val EASE_Y1 = 0.1f
private const val EASE_X2 = 0.25f
private const val EASE_Y2 = 1f
private val SETTLE_EASING = CubicBezierEasing(EASE_X1, EASE_Y1, EASE_X2, EASE_Y2)

/** Where a horizontal swipe asks to go. */
internal enum class SwipeDirection { Previous, Next }

/**
 * The direction of a finished drag of [totalDx] pixels, released at [velocityX] pixels per
 * second: a long drag counts, and so does a fast one of at least [minFlingDistancePx].
 * A swipe to the left asks for the next chapter, a swipe to the right for the previous one.
 */
internal fun swipeDirection(
    totalDx: Float,
    velocityX: Float,
    distancePx: Float,
    flingVelocityPx: Float,
    minFlingDistancePx: Float
): SwipeDirection? {
    val travelled = abs(totalDx)
    val far = travelled >= distancePx
    val fast = abs(velocityX) >= flingVelocityPx && travelled >= minFlingDistancePx
    return when {
        !far && !fast -> null
        totalDx < 0f -> SwipeDirection.Next
        else -> SwipeDirection.Previous
    }
}

/** Follows the finger 1:1 when a neighbour chapter exists, and resists, up to [maxEdgePx], when not. */
internal fun dragOffset(rawDx: Float, canMove: Boolean, maxEdgePx: Float): Float =
    if (canMove) rawDx else sign(rawDx) * min(abs(rawDx) * EDGE_DAMPING, maxEdgePx)

/** The pull of the text under the finger, and what a release does. */
@Stable
internal class ChapterSwipeState(
    private val density: Density,
    private val scope: CoroutineScope,
    private val animated: () -> Boolean
) {
    val offset = Animatable(0f)
    private var raw = 0f
    private var hasPrevious = false
    private var hasNext = false
    private var onPrevious: () -> Unit = {}
    private var onNext: () -> Unit = {}

    fun update(hasPrevious: Boolean, hasNext: Boolean, onPrevious: () -> Unit, onNext: () -> Unit) {
        this.hasPrevious = hasPrevious
        this.hasNext = hasNext
        this.onPrevious = onPrevious
        this.onNext = onNext
    }

    fun onDragStarted() {
        // A drag that starts during the settle continues from where the text is.
        raw = offset.value
    }

    fun onDelta(delta: Float) {
        raw += delta
        val target = dragOffset(raw, canMove(raw), density.run { EDGE_CAP.toPx() })
        scope.launch(start = CoroutineStart.UNDISPATCHED) { offset.snapTo(target) }
    }

    suspend fun onDragStopped(velocity: Float) {
        val direction = density.run {
            swipeDirection(
                totalDx = raw,
                velocityX = velocity,
                distancePx = SWIPE_DISTANCE.toPx(),
                flingVelocityPx = FLING_VELOCITY.toPx(),
                minFlingDistancePx = FLING_MIN_DISTANCE.toPx()
            )
        }
        val go = when (direction) {
            SwipeDirection.Next -> onNext.takeIf { hasNext }
            SwipeDirection.Previous -> onPrevious.takeIf { hasPrevious }
            null -> null
        }
        raw = 0f
        if (go != null) {
            offset.snapTo(0f)
            go()
        } else if (animated()) {
            offset.animateTo(0f, tween(SETTLE_MILLIS, easing = SETTLE_EASING))
        } else {
            offset.snapTo(0f)
        }
    }

    private fun canMove(dx: Float) = if (dx < 0f) hasNext else hasPrevious
}

/** The swipe state of one reader; the neighbours and their actions are read at each release. */
@Composable
internal fun rememberChapterSwipe(
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
): ChapterSwipeState {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val resolver = LocalContext.current.contentResolver
    val state = remember(density) {
        ChapterSwipeState(density, scope) {
            Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
        }
    }
    SideEffect { state.update(hasPrevious, hasNext, onPrevious, onNext) }
    return state
}

/** A horizontal drag changes the chapter; with [enabled] false it does nothing. */
@Composable
internal fun Modifier.chapterSwipe(swipe: ChapterSwipeState, enabled: Boolean): Modifier =
    draggable(
        state = rememberDraggableState { swipe.onDelta(it) },
        orientation = Orientation.Horizontal,
        enabled = enabled,
        onDragStarted = { swipe.onDragStarted() },
        onDragStopped = { swipe.onDragStopped(it) }
    )
