package io.github.gamug.evangeliza.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.ui.navigation.OtherTabScreens
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.READER_TITLE_TAG
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.reader.twoChapterRepository
import io.github.gamug.evangeliza.ui.settings.READING_BACK_TAG
import io.github.gamug.evangeliza.ui.settings.READING_SETTINGS_TAG
import io.github.gamug.evangeliza.ui.settings.SETTINGS_READING_ROW_TAG
import io.github.gamug.evangeliza.ui.settings.SETTINGS_VERSIONS_ROW_TAG
import io.github.gamug.evangeliza.ui.settings.VERSIONS_BACK_TAG
import io.github.gamug.evangeliza.ui.settings.VERSIONS_SCREEN_TAG
import io.github.gamug.evangeliza.ui.settings.rememberAjustesScreens
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The shell with the Leer and Ajustes graphs and their real screens. */
class AjustesNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        val container = FakeAppContainer(twoChapterRepository())
        composeRule.setContent {
            EvangelizaTheme {
                AppShell(
                    leerScreens = rememberReaderScreens(container, focusTitle = false),
                    otherScreens = OtherTabScreens(ajustes = rememberAjustesScreens(container))
                )
            }
        }
    }

    @Test
    fun ajustesOpensLecturaAndBackReturnsToTheListThenToLeer() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.screenTag).assertExists()

        composeRule.onNodeWithTag(SETTINGS_READING_ROW_TAG).performClick()
        composeRule.onNodeWithTag(READING_SETTINGS_TAG).assertExists()
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).assertIsSelected()
        composeRule.onNodeWithContentDescription("Volver a Ajustes").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.screenTag).assertExists()
        composeRule.onNodeWithText("Lectura").assertExists()

        pressBack()

        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertExists()
    }

    @Test
    fun theRootShowsVersionesAndLectura() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()

        composeRule.onNodeWithTag(SETTINGS_VERSIONS_ROW_TAG).assertExists()
        composeRule.onNodeWithTag(SETTINGS_READING_ROW_TAG).assertExists()
        composeRule.onNodeWithText("Versiones").assertExists()
        composeRule.onNodeWithText("Lectura").assertExists()
    }

    @Test
    fun versionesOpensTheVersionsScreenAndBackReturnsToTheList() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()

        composeRule.onNodeWithTag(SETTINGS_VERSIONS_ROW_TAG).performClick()
        composeRule.onNodeWithTag(VERSIONS_SCREEN_TAG).assertExists()
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(VERSIONS_BACK_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.screenTag).assertExists()
    }

    @Test
    fun systemBackFromLecturaReturnsToTheList() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithTag(SETTINGS_READING_ROW_TAG).performClick()
        composeRule.onNodeWithTag(READING_SETTINGS_TAG).assertExists()

        pressBack()

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.screenTag).assertExists()
    }

    @Test
    fun aaOpensLecturaAndBackReturnsToTheSameChapter() {
        composeRule.onNodeWithText("Siguiente").performClick()
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 2")

        composeRule.onNodeWithContentDescription("Ajustes de lectura").performClick()
        composeRule.onNodeWithTag(READING_SETTINGS_TAG).assertExists()
        composeRule.onNodeWithContentDescription("Volver al lector").assertExists()
        composeRule.onNodeWithTag(READING_BACK_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 2")
    }

    @Test
    fun systemBackFromAaReturnsToTheReader() {
        composeRule.onNodeWithContentDescription("Ajustes de lectura").performClick()
        composeRule.onNodeWithTag(READING_SETTINGS_TAG).assertExists()

        pressBack()

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 1")
    }

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }
}
