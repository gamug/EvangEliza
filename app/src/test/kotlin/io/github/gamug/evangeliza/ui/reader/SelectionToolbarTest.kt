package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

private val WINDOW = IntSize(1000, 2000)
private val TOOLBAR = IntSize(300, 100)
private val GAPS = ToolbarGaps(above = 20f, below = 80f, side = 10f)

class SelectionToolbarTest {
    private fun position(selection: Rect, viewportTop: Float = 100f) =
        toolbarPosition(selection, TOOLBAR, WINDOW, viewportTop, GAPS)

    @Test
    fun theToolbarIsCentredAboveTheSelection() {
        val at = position(Rect(400f, 800f, 600f, 840f))

        assertEquals(IntOffset(350, 680), at)
    }

    @Test
    fun theToolbarGoesBelowTheSelectionWhenThereIsNoRoomAbove() {
        val at = position(Rect(400f, 150f, 600f, 190f))

        assertEquals(IntOffset(350, 270), at)
    }

    @Test
    fun theToolbarStaysInsideTheWindowSideways() {
        assertEquals(10, position(Rect(0f, 800f, 40f, 840f)).x)
        assertEquals(690, position(Rect(960f, 800f, 1000f, 840f)).x)
    }

    @Test
    fun theToolbarStaysInsideTheWindowVertically() {
        val at = position(Rect(400f, 1990f, 600f, 2000f), viewportTop = 1995f)

        assertEquals(1900, at.y)
    }

    @Test
    fun aSelectionTallerThanTheReadingAreaKeepsTheToolbarAtTheTop() {
        val at = position(Rect(400f, 50f, 600f, 1950f))

        assertEquals(IntOffset(350, 120), at)
    }
}
