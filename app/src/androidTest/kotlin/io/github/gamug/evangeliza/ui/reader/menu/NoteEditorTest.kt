package io.github.gamug.evangeliza.ui.reader.menu

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.gamug.evangeliza.ui.reader.SwitchableAnnotations
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val WAIT_MILLIS = 10_000L

class NoteEditorTest {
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
    fun anadirNotaSavesItHighlightsItYellowAndSaysNotaGuardada() {
        harness.show()
        harness.tapVerse(2)

        row(MenuRowId.NOTE).performClick()
        composeRule.onNodeWithTag(NOTE_EDITOR_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(NOTE_FIELD_TAG).performTextInput("Nota inventada")
        composeRule.onNodeWithTag(NOTE_SAVE_TAG).performClick()

        waitFor("Nota guardada")
        composeRule.waitUntil(WAIT_MILLIS) { harness.spoken().contains("Con nota.") }
        assertTrue(harness.spoken().contains("Resaltado en amarillo."))
        composeRule.onNodeWithTag(NOTE_EDITOR_TAG).assertDoesNotExist()
        assertNull(harness.menu.editor)
        assertEquals(1, stored().notes.size)
    }

    @Test
    fun anExistingNoteOpensWithQuitarNotaAndRemovingItRemovesItsHighlight() {
        harness.seedNote(2, "Nota inventada")
        harness.show()
        harness.tapVerse(2)

        composeRule.onNodeWithText("Tiene una nota").assertIsDisplayed()
        row(MenuRowId.NOTE).performClick()
        composeRule.onNodeWithTag(NOTE_FIELD_TAG).assertTextContains("Nota inventada")
        composeRule.onNodeWithTag(NOTE_REMOVE_TAG).performClick()
        composeRule.onNodeWithText("¿Quitar la nota?").assertIsDisplayed()
        harness.confirmRemoval()

        composeRule.waitUntil(WAIT_MILLIS) { !harness.spoken().contains("Con nota.") }
        assertTrue(!harness.spoken().contains("Resaltado"))
        composeRule.onNodeWithTag(NOTE_EDITOR_TAG).assertDoesNotExist()
        assertTrue(stored().notes.isEmpty())
        assertTrue(stored().highlights.isEmpty())
    }

    @Test
    fun backWithUnsavedTextAsksToDiscard() {
        harness.show()
        harness.tapVerse(2)
        row(MenuRowId.NOTE).performClick()
        composeRule.onNodeWithTag(NOTE_FIELD_TAG).performTextInput("abc")

        harness.pressBackUntil(DISCARD_DIALOG_TAG)

        composeRule.onNodeWithTag(DISCARD_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Seguir editando").performClick()
        composeRule.onNodeWithTag(NOTE_EDITOR_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(NOTE_FIELD_TAG).assertTextContains("abc")
    }

    @Test
    fun guardarIsDisabledWhileEmptyOrUnchanged() {
        harness.seedNote(3, "Nota inventada")
        harness.show()
        harness.tapVerse(2)
        row(MenuRowId.NOTE).performClick()

        composeRule.onNodeWithTag(NOTE_SAVE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(NOTE_FIELD_TAG).performTextInput("   ")
        composeRule.onNodeWithTag(NOTE_SAVE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(NOTE_FIELD_TAG).performTextInput("abc")
        composeRule.onNodeWithTag(NOTE_SAVE_TAG).assertIsEnabled()
    }

    @Test
    fun anadirNotaIsDisabledForSeparateVerses() {
        harness.show()
        harness.tapVerse(1)
        harness.tapVerse(3)

        row(MenuRowId.NOTE).assertIsNotEnabled()
        composeRule.onNodeWithText("Selecciona versículos seguidos para añadir una nota.")
            .assertIsDisplayed()
    }
}
