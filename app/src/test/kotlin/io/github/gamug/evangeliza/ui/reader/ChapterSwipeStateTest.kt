package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.unit.Density
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

private const val LONG_DRAG = 200f
private const val SHORT_DRAG = 20f
private const val EDGE_CAP_PX = 48f
private const val DELTA = 0.001f

class ChapterSwipeStateTest {
    private var previous = 0
    private var next = 0

    private fun TestScope.state(hasPrevious: Boolean, hasNext: Boolean): ChapterSwipeState {
        val scope = TestScope(UnconfinedTestDispatcher(testScheduler))
        return ChapterSwipeState(Density(1f), scope) { false }.also {
            it.update(hasPrevious, hasNext, { previous++ }, { next++ })
        }
    }

    @Test
    fun aLongLeftDragOpensTheNextChapterOnce() = runTest {
        val swipe = state(hasPrevious = true, hasNext = true)
        swipe.onDragStarted()
        swipe.onDelta(-LONG_DRAG)
        swipe.onDragStopped(0f)
        assertEquals(1, next)
        assertEquals(0, previous)
        assertEquals(0f, swipe.offset.value, DELTA)
    }

    @Test
    fun aLongRightDragOpensThePreviousChapterOnce() = runTest {
        val swipe = state(hasPrevious = true, hasNext = true)
        swipe.onDragStarted()
        swipe.onDelta(LONG_DRAG)
        swipe.onDragStopped(0f)
        assertEquals(1, previous)
        assertEquals(0, next)
    }

    @Test
    fun aShortDragStaysOnTheChapterAndSettlesBack() = runTest {
        val swipe = state(hasPrevious = true, hasNext = true)
        swipe.onDragStarted()
        swipe.onDelta(-SHORT_DRAG)
        swipe.onDragStopped(0f)
        assertEquals(0, next)
        assertEquals(0, previous)
        assertEquals(0f, swipe.offset.value, DELTA)
    }

    @Test
    fun aLongDragTowardsAMissingNeighbourOnlyBounces() = runTest {
        val swipe = state(hasPrevious = false, hasNext = false)
        swipe.onDragStarted()
        swipe.onDelta(LONG_DRAG)
        assertEquals(EDGE_CAP_PX, swipe.offset.value, DELTA)
        swipe.onDragStopped(0f)
        assertEquals(0, previous)
        assertEquals(0, next)
        assertEquals(0f, swipe.offset.value, DELTA)
    }
}
