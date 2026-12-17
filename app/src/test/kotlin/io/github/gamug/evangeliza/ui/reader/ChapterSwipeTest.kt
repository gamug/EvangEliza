package io.github.gamug.evangeliza.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val DELTA = 0.001f
private const val DISTANCE = 100f
private const val FLING = 800f
private const val MIN_FLING = 40f
private const val CAP = 48f

class ChapterSwipeTest {
    private fun direction(dx: Float, velocity: Float = 0f) =
        swipeDirection(dx, velocity, DISTANCE, FLING, MIN_FLING)

    @Test
    fun aLongSwipeToTheLeftAsksForTheNextChapter() {
        assertEquals(SwipeDirection.Next, direction(-DISTANCE))
        assertEquals(SwipeDirection.Next, direction(-250f))
    }

    @Test
    fun aLongSwipeToTheRightAsksForThePreviousChapter() {
        assertEquals(SwipeDirection.Previous, direction(DISTANCE))
        assertEquals(SwipeDirection.Previous, direction(250f))
    }

    @Test
    fun aShortSlowDragAsksForNothing() {
        assertNull(direction(-(DISTANCE - 1f)))
        assertNull(direction(DISTANCE - 1f, velocity = FLING - 1f))
        assertNull(direction(0f))
    }

    @Test
    fun aFastFlingCountsOnceItTravelsFarEnough() {
        assertEquals(SwipeDirection.Next, direction(-MIN_FLING, velocity = -FLING))
        assertEquals(SwipeDirection.Previous, direction(MIN_FLING, velocity = FLING))
    }

    @Test
    fun aFastFlingThatBarelyMovedAsksForNothing() {
        assertNull(direction(-(MIN_FLING - 1f), velocity = -3 * FLING))
    }

    @Test
    fun theTextFollowsTheFingerWhenANeighbourExists() {
        assertEquals(-123f, dragOffset(-123f, canMove = true, maxEdgePx = CAP), DELTA)
        assertEquals(80f, dragOffset(80f, canMove = true, maxEdgePx = CAP), DELTA)
    }

    @Test
    fun theTextResistsAtTheEndsOfTheBook() {
        assertEquals(15f, dragOffset(50f, canMove = false, maxEdgePx = CAP), DELTA)
        assertEquals(-15f, dragOffset(-50f, canMove = false, maxEdgePx = CAP), DELTA)
    }

    @Test
    fun theResistanceIsCapped() {
        assertEquals(CAP, dragOffset(5_000f, canMove = false, maxEdgePx = CAP), DELTA)
        assertEquals(-CAP, dragOffset(-5_000f, canMove = false, maxEdgePx = CAP), DELTA)
    }
}
