package io.github.gamug.evangeliza.ui

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.gamug.evangeliza.EvangelizaApp
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingPlace
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.reader.READER_TITLE_TAG
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test

class MainActivityTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun closeTheActivity() {
        scenario?.close()
    }

    // The real database keeps the position between tests, so each test saves the one it starts from.
    // A fresh install imports the bundled Bibles before the shell appears, when the build has them.
    private fun launchAt(book: Int, chapter: Int): ActivityScenario<MainActivity> {
        val container = ApplicationProvider.getApplicationContext<EvangelizaApp>().container
        runBlocking {
            container.readingProgress.record(
                ReadingPlace("rvg_2004", ChapterRef(book, chapter), null)
            )
        }
        return ActivityScenario.launch(MainActivity::class.java).also {
            scenario = it
            composeRule.waitUntil(timeoutMillis = IMPORT_TIMEOUT_MILLIS) {
                composeRule
                    .onAllNodesWithTag(TopLevelTab.Leer.tabTag)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }
        }
    }

    @Test
    fun launchRestoresSalmos23() {
        launchAt(book = 19, chapter = 23)

        composeRule.waitUntil(timeoutMillis = IMPORT_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText("Capítulo 23").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Salmos 23")
    }

    @Test
    fun launchShowsTheReaderAtGenesisOneInSpanish() {
        launchAt(book = 1, chapter = 1)
        composeRule.waitUntil(timeoutMillis = IMPORT_TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText("Capítulo 1").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 1")
        composeRule.onNodeWithText("Anterior").assertExists()
        composeRule.onNodeWithText("Siguiente").assertExists()
    }

    @Test
    fun selectedTabSurvivesRecreation() {
        val started = launchAt(book = 1, chapter = 1)
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()

        started.recreate()

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.screenTag).assertExists()
    }

    private companion object {
        // Three versions, each limited to 120 s by the importer (adr-016).
        const val IMPORT_TIMEOUT_MILLIS = 400_000L
    }
}
