package io.github.gamug.evangeliza.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.READER_TITLE_TAG
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.reader.twoChapterRepository
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The shell with the Leer graph and its real screens. */
class AppShellLeerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        val container = FakeAppContainer(twoChapterRepository())
        composeRule.setContent {
            EvangelizaTheme {
                AppShell(leerScreens = rememberReaderScreens(container, focusTitle = false))
            }
        }
    }

    @Test
    fun backFromAnotherTabReturnsToTheSameChapter() {
        composeRule.onNodeWithText("Siguiente").performClick()
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.waitForIdle()

        pressBack()

        assertOnChapterTwo()
        val handled = composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks()
        }
        assertFalse(handled)
    }

    @Test
    fun selectingLeerAgainKeepsTheChapter() {
        composeRule.onNodeWithText("Siguiente").performClick()
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).performClick()
        assertOnChapterTwo()

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).performClick()

        assertOnChapterTwo()
    }

    private fun assertOnChapterTwo() {
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 2")
    }

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }
}
