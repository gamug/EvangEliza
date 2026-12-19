package io.github.gamug.evangeliza.ui.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingPlace
import io.github.gamug.evangeliza.ui.AppShell
import io.github.gamug.evangeliza.ui.navigation.OtherTabScreens
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.FakeReadingProgressRepository
import io.github.gamug.evangeliza.ui.reader.FakeReadingRepository
import io.github.gamug.evangeliza.ui.reader.READER_TITLE_TAG
import io.github.gamug.evangeliza.ui.reader.bookInfo
import io.github.gamug.evangeliza.ui.reader.fakeVersion
import io.github.gamug.evangeliza.ui.reader.quietReadingProgress
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Ajustes > Versiones > Reina Valera 1858 and what the reader and its picker show afterwards. */
class VersionsFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val progressRepository = FakeReadingProgressRepository()

    private val repository = FakeReadingRepository(
        fakeVersion(
            "rvg_2004",
            listOf(
                bookInfo(1, chapterCount = 2, name = "Génesis"),
                bookInfo(40, chapterCount = 3, name = "Mateo")
            )
        ),
        fakeVersion(
            "rv_1909",
            listOf(
                // Its own name, so a test can tell which version the reader shows.
                bookInfo(1, chapterCount = 2, name = "Libro de 1909"),
                bookInfo(40, chapterCount = 3, name = "Mateo")
            )
        ),
        fakeVersion(
            "rv_1858",
            listOf(
                bookInfo(40, chapterCount = 3, name = "Mateo"),
                bookInfo(43, chapterCount = 2, name = "Juan")
            )
        )
    )

    @Before
    fun setUp() {
        progressRepository.position =
            ReadingPlace("rvg_2004", ChapterRef(book = 1, chapter = 2), verse = null)
        val container = FakeAppContainer(
            repository,
            readingProgress = quietReadingProgress(progressRepository)
        )
        composeRule.setContent {
            EvangelizaTheme {
                AppShell(
                    leerScreens = rememberReaderScreens(container, focusTitle = false),
                    otherScreens = OtherTabScreens(ajustes = rememberAjustesScreens(container))
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun openVersions() {
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithTag(SETTINGS_VERSIONS_ROW_TAG).performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun aDamagedVersionKeepsTheCurrentOneAndRetryWorksOnceItIsWhole() {
        repository.damaged.add("rv_1909")
        openVersions()

        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rv_1909").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("No se pudo cargar esta versión").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").assertIsDisplayed()
        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rvg_2004").assertIsSelected()
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).performClick()
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 2")
        // Leaving the screen drops its notice, so the switch is asked for again.
        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rv_1909").performClick()
        composeRule.waitForIdle()

        repository.damaged.clear()
        composeRule.onNodeWithText("Reintentar").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Ahora lees en Reina Valera 1909").assertIsDisplayed()
        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rv_1909").assertIsSelected()
    }

    @Test
    fun cancelKeepsTheVersionAndTheDialogSaysTheReadingMoves() {
        openVersions()

        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rv_1858").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Tu lectura pasará a Mateo 1.").assertIsDisplayed()
        composeRule.onNodeWithTag(NT_DIALOG_CANCEL_TAG).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(NT_DIALOG_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).performClick()
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 2")
    }

    @Test
    fun confirmingOpensMateoOneAndThePickerListsOnlyTheNewTestament() {
        openVersions()

        composeRule.onNodeWithTag(VERSION_ROW_TAG_PREFIX + "rv_1858").performClick()
        composeRule.onNodeWithTag(NT_DIALOG_CONFIRM_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Mateo 1")
        composeRule.onNodeWithTag(READER_TITLE_TAG).performClick()
        composeRule.onNodeWithText("Elegir libro").assertIsDisplayed()
        composeRule.onNodeWithText("Mateo").assertIsDisplayed()
        composeRule.onNodeWithText("Juan").assertIsDisplayed()
        composeRule.onNodeWithText("Génesis").assertDoesNotExist()
        composeRule.onNodeWithText("Reina Valera 1858 contiene solo el Nuevo Testamento.")
            .assertIsDisplayed()
    }
}
