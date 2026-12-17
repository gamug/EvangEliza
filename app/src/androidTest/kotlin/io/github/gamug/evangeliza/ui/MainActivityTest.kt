package io.github.gamug.evangeliza.ui

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.reader.READER_TITLE_TAG
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    // A fresh install imports the bundled Bibles before the shell appears, when the build has them.
    @Before
    fun waitForTheShell() {
        composeRule.waitUntil(timeoutMillis = IMPORT_TIMEOUT_MILLIS) {
            composeRule
                .onAllNodesWithTag(TopLevelTab.Leer.tabTag)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    @Test
    fun launchShowsTheReaderAtGenesisOneInSpanish() {
        composeRule.waitUntil(timeoutMillis = IMPORT_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText("Capítulo 1").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 1")
        composeRule.onNodeWithText("Anterior").assertExists()
        composeRule.onNodeWithText("Siguiente").assertExists()
    }

    @Test
    fun selectedTabSurvivesRecreation() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()

        composeRule.activityRule.scenario.recreate()

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.screenTag).assertExists()
    }

    private companion object {
        // Three versions, each limited to 120 s by the importer (adr-016).
        const val IMPORT_TIMEOUT_MILLIS = 400_000L
    }
}
