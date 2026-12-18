package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.domain.annotations.TextPoint
import io.github.gamug.evangeliza.domain.annotations.TextSpan
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.ui.reader.SelectedText
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VerseMenuStateTest {
    private val time = TestTimeSource()
    private val menu = VerseMenuState(time)

    @Test
    fun aTapOpensOnThatVerse() {
        menu.tapVerse(3)

        assertTrue(menu.isOpen)
        assertEquals(MenuTarget.Verses(setOf(3)), menu.target)
        assertNotNull(menu.openedAt)
    }

    @Test
    fun anotherTapAddsAndASelectedTapRemoves() {
        menu.tapVerse(3)
        time += 50.milliseconds
        menu.tapVerse(1)

        assertEquals(setOf(1, 3), (menu.target as MenuTarget.Verses).numbers)
        // The time of the first tap is kept: the menu did not open again.
        assertEquals(50.milliseconds, menu.openedAt?.elapsedNow())

        menu.tapVerse(3)

        assertEquals(setOf(1), (menu.target as MenuTarget.Verses).numbers)
    }

    @Test
    fun removingTheLastVerseCloses() {
        menu.tapVerse(2)

        menu.tapVerse(2)

        assertFalse(menu.isOpen)
        assertNull(menu.target)
    }

    @Test
    fun closeClearsTargetAndStrip() {
        menu.tapVerse(2)
        menu.stripOpen = true

        menu.close()

        assertNull(menu.target)
        assertFalse(menu.stripOpen)
    }

    @Test
    fun wordsOpenTheMenuAndATapReplacesThemWithTheVerse() {
        val span = TextSpan("rvg_2004", ChapterRef(1, 2), TextPoint(1, 0), TextPoint(1, 5))

        menu.openWords(span, SelectedText(1, 1, "texto"))

        assertTrue(menu.target is MenuTarget.Words)
        menu.tapVerse(4)
        assertEquals(MenuTarget.Verses(setOf(4)), menu.target)
    }
}
