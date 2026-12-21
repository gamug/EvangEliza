package io.github.gamug.evangeliza.ui.reader.menu

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.gamug.evangeliza.ui.reader.SwitchableAnnotations
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val WAIT_MILLIS = 10_000L
private const val FAILED = "No se pudo guardar"

class WriteFailureTest {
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
    fun aFailedGuardarSaysNoSePudoGuardarAndChangesNothing() {
        harness.show()
        harness.tapVerse(2)
        store.failing = true

        row(MenuRowId.BOOKMARK).performClick()
        waitFor(FAILED)

        composeRule.onNodeWithText(FAILED).assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").assertIsDisplayed()
        composeRule.onNodeWithTag(VERSE_MENU_TAG).assertIsDisplayed()
        assertEquals(setOf(2), (harness.menu.target as MenuTarget.Verses).numbers)
        assertFalse(harness.spoken().contains("Guardado."))
        assertFalse(stored().of(2).bookmarked)
    }

    @Test
    fun aFailedNoteSaveKeepsTheTextAndGuardarEnabled() {
        harness.show()
        harness.tapVerse(2)
        row(MenuRowId.NOTE).performClick()
        composeRule.onNodeWithTag(NOTE_FIELD_TAG).performTextInput("Nota inventada")
        store.failing = true

        composeRule.onNodeWithTag(NOTE_SAVE_TAG).performClick()
        waitFor(FAILED)

        composeRule.onNodeWithTag(NOTE_EDITOR_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(NOTE_FIELD_TAG).assertTextContains("Nota inventada")
        composeRule.onNodeWithTag(NOTE_SAVE_TAG).assertIsEnabled()
        assertTrue(stored().notes.isEmpty())
    }

    @Test
    fun reintentarRepeatsTheWriteOnceStorageWorks() {
        harness.show()
        harness.tapVerse(2)
        store.failing = true
        row(MenuRowId.BOOKMARK).performClick()
        waitFor(FAILED)
        store.failing = false

        composeRule.onNodeWithText("Reintentar").performClick()

        waitFor("Versículo guardado")
        composeRule.waitUntil(WAIT_MILLIS) { harness.spoken().contains("Guardado.") }
        assertTrue(stored().of(2).bookmarked)
    }

    @Test
    fun aFailedRemovalKeepsTheMarkAndTheMenu() {
        harness.seedBookmark(2)
        harness.show()
        harness.tapVerse(2)
        row(MenuRowId.BOOKMARK).performClick()
        store.failing = true

        harness.confirmRemoval()
        waitFor(FAILED)

        composeRule.onNodeWithTag(REMOVE_DIALOG_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(VERSE_MENU_TAG).assertIsDisplayed()
        assertTrue(harness.spoken().contains("Guardado."))
        assertTrue(stored().of(2).bookmarked)
    }
}
