package io.github.gamug.evangeliza.ui.reader.menu

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.ui.reader.SwitchableAnnotations
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val WAIT_MILLIS = 10_000L

class BookmarkHighlightTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var store: SwitchableAnnotations
    private lateinit var harness: MarksHarness

    @Before
    fun setUp() {
        store = markStore(composeRule)
        harness = MarksHarness(composeRule, store)
    }

    @After
    fun tearDown() = store.close()

    private fun row(id: MenuRowId) = composeRule.onNodeWithTag(VERSE_MENU_ROW_TAG + id.tag)

    private fun waitFor(text: String) = composeRule.waitUntil(WAIT_MILLIS) {
        composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    private fun stored() = runBlocking { store.annotations.chapter(harness.chapter) }

    @Test
    fun guardarBookmarksTheVerseAndSaysVersiculoGuardado() {
        harness.show()
        harness.tapVerse(2)

        row(MenuRowId.BOOKMARK).performClick()
        waitFor("Versículo guardado")

        composeRule.onNodeWithText("Versículo guardado").assertIsDisplayed()
        composeRule.waitUntil(WAIT_MILLIS) { harness.spoken().contains("Guardado.") }
        assertFalse(harness.menu.isOpen)
        assertTrue(stored().of(2).bookmarked)
    }

    @Test
    fun guardarAppliedConfirmsAndQuitarRemovesTheBookmark() {
        harness.seedBookmark(2)
        harness.show()
        harness.tapVerse(2)

        composeRule.onNodeWithText("Guardado").assertIsDisplayed()
        row(MenuRowId.BOOKMARK).performClick()
        composeRule.onNodeWithTag(REMOVE_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("¿Quitar el marcador?").assertIsDisplayed()
        harness.confirmRemoval()

        composeRule.waitUntil(WAIT_MILLIS) { !harness.spoken().contains("Guardado.") }
        assertFalse(stored().of(2).bookmarked)
        assertFalse(harness.menu.isOpen)
    }

    @Test
    fun cancelarKeepsTheMenuAndTheSelection() {
        harness.seedBookmark(2)
        harness.show()
        harness.tapVerse(2)
        row(MenuRowId.BOOKMARK).performClick()

        composeRule.onNodeWithText("Cancelar").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(REMOVE_DIALOG_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(VERSE_MENU_TAG).assertIsDisplayed()
        assertEquals(setOf(2), (harness.menu.target as MenuTarget.Verses).numbers)
        assertTrue(stored().of(2).bookmarked)
    }

    @Test
    fun resaltarAmarilloHighlightsAndClosesTheMenu() {
        harness.show()
        harness.tapVerse(1)

        row(MenuRowId.HIGHLIGHT).performClick()
        composeRule.onNodeWithTag(SWATCH_TAG + "yellow").performClick()

        composeRule.waitUntil(WAIT_MILLIS) { harness.spoken().contains("Resaltado en amarillo.") }
        assertFalse(harness.menu.isOpen)
        assertEquals(HighlightColor.YELLOW, stored().highlights.single().draft.color)
    }

    @Test
    fun anotherColorRecolorsTheWholeNoteHighlight() {
        harness.seedNote(2)
        harness.show()
        harness.tapVerse(2)

        // A color is applied, so the strip opens on its own.
        composeRule.onNodeWithTag(SWATCH_TAG + "green").performClick()

        composeRule.waitUntil(WAIT_MILLIS) { harness.spoken().contains("Resaltado en verde.") }
        // The note highlight is recolored whole, and the new color is stored as its own highlight.
        val highlights = stored().highlights
        assertTrue(highlights.all { it.draft.color == HighlightColor.GREEN })
        assertTrue(highlights.any { it.draft.noteId != null })
        assertFalse(harness.spoken().contains("Resaltado en amarillo."))
    }

    @Test
    fun quitarOnANoteHighlightRemovesItAndKeepsTheNote() {
        harness.seedNote(2)
        harness.show()
        harness.tapVerse(2)

        composeRule.onNodeWithTag(SWATCH_REMOVE_TAG).performClick()
        composeRule.onNodeWithText("¿Quitar el resaltado?").assertIsDisplayed()
        harness.confirmRemoval()

        composeRule.waitUntil(WAIT_MILLIS) { !harness.spoken().contains("Resaltado") }
        assertTrue(harness.spoken().contains("Con nota."))
        assertTrue(stored().highlights.isEmpty())
        assertEquals(1, stored().notes.size)
        assertNull(harness.menu.removal)
    }
}
