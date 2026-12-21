package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Test

class SelectionExtensionTest {
    private val word = TextRange(10, 15)

    @Test
    fun draggingBeforeTheWordGrowsTheSelectionToTheLeft() {
        assertEquals(TextRange(4, 15), word.extendedTo(4))
    }

    @Test
    fun draggingAfterTheWordGrowsTheSelectionToTheRight() {
        assertEquals(TextRange(10, 30), word.extendedTo(30))
    }

    @Test
    fun draggingInsideTheWordKeepsTheWord() {
        assertEquals(word, word.extendedTo(12))
    }
}
