package io.github.gamug.evangeliza.ui.reader.menu

import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VerseMenuTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val harness = MenuHarness(composeRule)

    private fun row(id: MenuRowId) = composeRule.onNodeWithTag(VERSE_MENU_ROW_TAG + id.tag)

    private fun clipboardText(): String? {
        val manager = composeRule.activity.getSystemService(ClipboardManager::class.java)
        return manager.primaryClip?.getItemAt(0)?.text?.toString()
    }

    @Test
    fun aTapOnAVerseShowsTheEightActionsInOrderWithin200Ms() {
        harness.show()
        composeRule.mainClock.autoAdvance = false

        harness.tapVerse(2)
        composeRule.mainClock.advanceTimeBy(MENU_BUDGET_MILLIS)

        // The window of the sheet is placed on the next real frame, so within the 200 ms of the
        // clock the rows are composed and laid out; they are on screen once the clock runs again.
        val ids = MenuRowId.entries
        ids.forEach { row(it).fetchSemanticsNode() }
        val tops = ids.map { row(it).fetchSemanticsNode().positionInRoot.y }
        assertEquals(tops.sorted(), tops)
        assertEquals(8, ids.size)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        ids.forEach { row(it).assertIsDisplayed() }
        composeRule.onNodeWithText("Libro inventado 2:2").assertIsDisplayed()
    }

    @Test
    fun copiarVersiculoPutsTheVerseOnTheClipboardAndClosesTheMenu() {
        harness.show()
        harness.tapVerse(2)

        row(MenuRowId.COPY).performClick()
        composeRule.waitForIdle()

        assertEquals("Segunda frase falsa.\nLibro inventado 2:2 (RVG 2004)", clipboardText())
        assertFalse(harness.menu.isOpen)
        composeRule.onNodeWithTag(VERSE_MENU_TAG).assertDoesNotExist()
    }

    @Test
    fun copiarOfTwoSeparateVersesJoinsThemWithEllipsis() {
        harness.show()
        harness.tapVerse(1)
        harness.tapVerse(3)

        row(MenuRowId.COPY).performClick()
        composeRule.waitForIdle()

        assertEquals(
            "Primera frase falsa. \u2026 Tercera frase falsa.\nLibro inventado 2:1, 3 (RVG 2004)",
            clipboardText()
        )
    }

    @Test
    fun compartirPassesTheSameText() {
        harness.show()
        harness.tapVerse(2)
        harness.tapVerse(3)

        row(MenuRowId.SHARE).performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf("Segunda frase falsa. Tercera frase falsa.\nLibro inventado 2:2-3 (RVG 2004)"),
            harness.shared
        )
        assertFalse(harness.menu.isOpen)
    }

    @Test
    fun anadirASermonIsDisabledWithItsExplanation() {
        harness.show()
        harness.tapVerse(1)

        row(MenuRowId.SERMON).assertIsNotEnabled()
        composeRule.onNodeWithText("Llegará en una próxima versión").assertIsDisplayed()
    }

    @Test
    fun preguntarALaIaSendsTheReferenceAndClosesTheMenu() {
        harness.show()
        harness.tapVerse(2)

        row(MenuRowId.ASK).assertIsEnabled()
        row(MenuRowId.ASK).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Libro inventado 2:2 "), harness.detail)
        assertFalse(harness.menu.isOpen)
        composeRule.onNodeWithTag(VERSE_MENU_TAG).assertDoesNotExist()
    }

    @Test
    fun preguntarALaIaSendsARange() {
        harness.show()
        harness.tapVerse(2)
        harness.tapVerse(3)

        row(MenuRowId.ASK).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Libro inventado 2:2-3 "), harness.detail)
    }

    @Test
    fun preguntarALaIaSendsSeparateVerses() {
        harness.show()
        harness.tapVerse(1)
        harness.tapVerse(3)

        row(MenuRowId.ASK).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Libro inventado 2:1, 3 "), harness.detail)
    }

    @Test
    fun buscarPasajesRelacionadosSendsTheFieldTextAndClosesTheMenu() {
        harness.show()
        harness.tapVerse(2)

        row(MenuRowId.RELATED).assertIsEnabled()
        row(MenuRowId.RELATED).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Pasajes relacionados con Libro inventado 2:2"), harness.detail)
        assertFalse(harness.menu.isOpen)
        composeRule.onNodeWithTag(VERSE_MENU_TAG).assertDoesNotExist()
    }

    @Test
    fun backClosesTheMenuAndClearsTheSelection() {
        harness.show()
        harness.tapVerse(1)
        assertTrue(harness.menu.isOpen)

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        assertNull(harness.menu.target)
        composeRule.onNodeWithTag(VERSE_MENU_TAG).assertDoesNotExist()
    }

    @Test
    fun theCloseButtonClosesTheMenu() {
        harness.show()
        harness.tapVerse(1)

        composeRule.onNodeWithTag(VERSE_MENU_CLOSE_TAG).performClick()
        composeRule.waitForIdle()

        assertNull(harness.menu.target)
    }
}

private const val MENU_BUDGET_MILLIS = 200L
