package io.github.gamug.evangeliza.ui.reader.menu

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.text.TextRange
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.ui.reader.READER_BODY_TAG
import io.github.gamug.evangeliza.ui.reader.ReaderActions
import io.github.gamug.evangeliza.ui.reader.ReaderNavigation
import io.github.gamug.evangeliza.ui.reader.ReaderProgress
import io.github.gamug.evangeliza.ui.reader.ReaderScreen
import io.github.gamug.evangeliza.ui.reader.ReaderTextActions
import io.github.gamug.evangeliza.ui.reader.ReaderUiState
import io.github.gamug.evangeliza.ui.reader.bookInfo
import io.github.gamug.evangeliza.ui.reader.versionInfo
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val TEXT_NODE = "Versículo 1."

class VerseMenuSelectionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val harness = MenuHarness(composeRule)

    @Test
    fun tappingAnotherVerseExtendsTheSelectionAndTheHeader() {
        harness.show()
        harness.tapVerse(1)

        harness.tapVerse(3)

        composeRule.onNodeWithText("Libro inventado 2:1, 3").assertIsDisplayed()
        composeRule.onNodeWithText("2 versículos", substring = true).assertIsDisplayed()
        assertEquals(setOf(1, 3), (harness.menu.target as MenuTarget.Verses).numbers)
    }

    @Test
    fun tappingTheLastSelectedVerseClosesTheMenu() {
        harness.show()
        harness.tapVerse(2)

        harness.tapVerse(2)

        assertFalse(harness.menu.isOpen)
        composeRule.onNodeWithTag(VERSE_MENU_TAG).assertDoesNotExist()
    }

    @Test
    fun aTapWhileAFreeSelectionIsShownClearsItAndOpensNoMenu() {
        harness.show()
        composeRule.runOnUiThread {
            harness.textState.selection = TextRange(harness.numberStart(2), harness.end(2))
        }
        composeRule.waitForIdle()

        harness.tapVerse(3)

        assertNull(harness.textState.selection)
        assertFalse(harness.menu.isOpen)
    }

    @Test
    fun aLongPressOnAVerseNumberStillSelectsTheWholeVerse() {
        harness.show()

        harness.longPressNumber(2)

        assertEquals(
            TextRange(harness.numberStart(2), harness.end(2)),
            harness.textState.selection
        )
        assertFalse(harness.menu.isOpen)
    }

    @Test
    fun masOnAFreeSelectionOpensTheMenuForThoseWords() {
        showReader()
        composeRule.onNodeWithText(TEXT_NODE, substring = true)
            .performTouchInput { longClick(Offset(NUMBER_X, FIRST_LINE_Y)) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Más").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(VERSE_MENU_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Libro inventado 2:1").assertIsDisplayed()
        composeRule.onNodeWithTag(VERSE_MENU_ROW_TAG + MenuRowId.COPY.tag).assertIsDisplayed()
    }

    @Test
    fun whileTheMenuIsOpenTheSwipeDoesNotChangeTheChapter() {
        val calls = showReader()
        composeRule.onNodeWithText(TEXT_NODE, substring = true)
            .performTouchInput { click(Offset(TAP_X, FIRST_LINE_Y)) }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(VERSE_MENU_TAG).assertIsDisplayed()

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertTrue(calls.isEmpty())
        composeRule.onNodeWithTag(VERSE_MENU_TAG).assertIsDisplayed()
    }

    // The reader with long verses, so that the first line is verse 1 and nothing else.
    private fun showReader(): List<String> {
        val calls = mutableListOf<String>()
        val chapter = Chapter(
            version = versionInfo("rvg_2004"),
            book = bookInfo(1, chapterCount = 3, name = "Libro inventado"),
            number = 2,
            verses = (1..4).map {
                Verse(
                    VerseId(1, 2, it),
                    "Frase inventada bastante larga para ocupar varias líneas. ".repeat(4)
                )
            }
        )
        composeRule.setContent {
            EvangelizaTheme {
                ReaderScreen(
                    ReaderUiState.Loaded(chapter, scrollToVerse = null, requestId = 1),
                    ReaderActions(
                        onPrevious = { calls += "previous" },
                        onNext = { calls += "next" },
                        onRetry = {},
                        navigation = ReaderNavigation(onOpenPicker = {
                        }, onOpenReadingSettings = {}),
                        progress = ReaderProgress(onScrolledToVerse = {}, onChapterDrawn = {}),
                        text = ReaderTextActions(onShareText = {})
                    )
                )
            }
        }
        composeRule.waitForIdle()
        return calls
    }

    private companion object {
        const val NUMBER_X = 5f
        const val TAP_X = 300f
        const val FIRST_LINE_Y = 20f
    }
}
