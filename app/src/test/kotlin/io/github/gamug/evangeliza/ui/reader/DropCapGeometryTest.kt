package io.github.gamug.evangeliza.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Test

private const val DELTA = 0.001f
private const val BODY = 19f
private const val INITIAL = BODY * 4.1f
private const val INITIAL_WIDTH = 50f
private const val WIDE = 364f

class DropCapGeometryTest {
    private fun geometry(lineHeight: Float = 1.5f, maxWidth: Float = WIDE) =
        dropCapGeometry(INITIAL_WIDTH, INITIAL, BODY, lineHeight, maxWidth)

    @Test
    fun theFloatBoxFollowsTheCssOfTheMockup() {
        val result = geometry()

        assertEquals(0.06f * INITIAL, result.padTop, DELTA)
        assertEquals(INITIAL_WIDTH + 0.09f * INITIAL, result.floatW, DELTA)
        assertEquals(0.84f * INITIAL, result.floatH, DELTA)
    }

    @Test
    fun theInitialIsCentredInTheCssLineBox() {
        val result = geometry()
        val box = 0.78f * INITIAL

        assertEquals(result.padTop, result.initialTop(box), DELTA)
        assertEquals(result.padTop - 20f, result.initialTop(box + 40f), DELTA)
    }

    @Test
    fun threeLinesSitBesideTheInitialAtEveryLineHeight() {
        listOf(1.3f, 1.5f, 1.7f).forEach { lineHeight ->
            assertEquals(3, geometry(lineHeight).wrapLines)
        }
    }

    @Test
    fun aNarrowColumnPutsNoTextBesideTheInitial() {
        val floatW = geometry().floatW

        assertEquals(0, geometry(maxWidth = floatW + 4 * BODY - 1).wrapLines)
        assertEquals(3, geometry(maxWidth = floatW + 4 * BODY).wrapLines)
    }
}
