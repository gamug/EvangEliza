package io.github.gamug.evangeliza.ui.history

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingPlace
import io.github.gamug.evangeliza.domain.reading.ReadingVisit
import io.github.gamug.evangeliza.ui.AppShell
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.FakeReadingProgressRepository
import io.github.gamug.evangeliza.ui.reader.FakeReadingRepository
import io.github.gamug.evangeliza.ui.reader.READER_BODY_TAG
import io.github.gamug.evangeliza.ui.reader.READER_TITLE_TAG
import io.github.gamug.evangeliza.ui.reader.bookInfo
import io.github.gamug.evangeliza.ui.reader.fakeVersion
import io.github.gamug.evangeliza.ui.reader.quietReadingProgress
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

private const val MENU = "Abrir historial y marcadores"

/** S-06: the history in the drawer of the Leer tab, inside the shell. */
class HistoryDrawerTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val progressRepository = FakeReadingProgressRepository()

    private val whole = FakeReadingRepository(
        fakeVersion(
            "rvg_2004",
            listOf(
                bookInfo(1, chapterCount = 2, name = "Génesis"),
                bookInfo(2, chapterCount = 2, name = "Éxodo")
            ),
            versesPerChapter = 40
        )
    )

    /** A visit a few minutes ago, so that it falls in the group "Hoy". */
    private fun seed(book: Int, chapter: Int, minutesAgo: Int) = runBlocking {
        progressRepository.record(
            ReadingVisit(
                ReadingPlace("rvg_2004", ChapterRef(book, chapter), verse = null),
                System.currentTimeMillis() - minutesAgo * MINUTE_MILLIS
            ),
            historyLimit = 100
        )
    }

    private fun show(repository: FakeReadingRepository = whole) {
        val container = FakeAppContainer(
            repository,
            readingProgress = quietReadingProgress(progressRepository)
        )
        composeRule.setContent {
            EvangelizaTheme {
                AppShell(leerScreens = rememberReaderScreens(container, focusTitle = false))
            }
        }
        composeRule.waitForIdle()
    }

    private fun openDrawer() {
        composeRule.onNodeWithContentDescription(MENU).performClick()
        composeRule.waitForIdle()
    }

    private fun entry(label: String) =
        composeRule.onNode(hasContentDescription(label, substring = true))

    @Test
    fun theMenuOpensTheDrawerWithTheGroupsAndTheEntries() {
        seed(book = 2, chapter = 2, minutesAgo = 10)
        seed(book = 1, chapter = 1, minutesAgo = 5)
        show()

        openDrawer()

        composeRule.onNodeWithContentDescription("Cerrar").assertIsDisplayed()
        composeRule.onNodeWithText("Hoy").assertIsDisplayed()
        entry("Éxodo 2, hoy").assertIsDisplayed()
        entry("Génesis 1, hoy").assertIsDisplayed()
    }

    @Test
    fun anEntryClosesTheDrawerAndShowsItsPassage() {
        seed(book = 2, chapter = 2, minutesAgo = 10)
        seed(book = 1, chapter = 1, minutesAgo = 5)
        show()
        openDrawer()

        entry("Éxodo 2, hoy").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Éxodo 2")
        composeRule.onNodeWithContentDescription("Cerrar").assertDoesNotExist()
    }

    @Test
    fun anEmptyHistoryTellsSo() {
        // Nothing can be saved, so the chapter on screen does not enter the history.
        progressRepository.failWrites = true
        show()

        openDrawer()

        composeRule.onNodeWithText("Tu historial está vacío").assertIsDisplayed()
        composeRule.onNodeWithText("Los capítulos que leas aparecerán aquí.").assertIsDisplayed()
    }

    @Test
    fun aFailedReadShowsTheErrorAndReintentarLoadsTheList() {
        progressRepository.failReads = true
        show()
        openDrawer()
        composeRule.onNodeWithText("No se pudo cargar el historial").assertIsDisplayed()

        progressRepository.failReads = false
        composeRule.onNodeWithText("Reintentar").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Hoy").assertIsDisplayed()
        entry("Génesis 1, hoy").assertIsDisplayed()
    }

    @Test
    fun aPassageTheVersionLacksSaysSoAndOpensThePickerWithTheNotice() {
        seed(book = 1, chapter = 1, minutesAgo = 10)
        seed(book = 40, chapter = 2, minutesAgo = 5)
        show(
            FakeReadingRepository(
                fakeVersion("rv_1858", listOf(bookInfo(40, chapterCount = 2, name = "Mateo")))
            )
        )
        openDrawer()

        composeRule.onNodeWithText("No está en Reina Valera 1858").assertIsDisplayed()
        entry("no está en Reina Valera 1858").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Este pasaje no está en Reina Valera 1858").assertIsDisplayed()
    }

    @Test
    fun theCloseButtonClosesTheDrawer() {
        show()
        openDrawer()

        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Cerrar").assertDoesNotExist()
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertIsDisplayed()
    }

    @Test
    fun theScrimClosesTheDrawer() {
        show()
        openDrawer()

        composeRule.onRoot().performTouchInput { click(Offset(width - 4f, height / 2f)) }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Cerrar").assertDoesNotExist()
    }

    @Test
    fun backClosesTheDrawerAndStaysInTheReader() {
        show()
        openDrawer()

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Cerrar").assertDoesNotExist()
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 1")
    }

    @Test
    fun withTheDrawerClosedTheSwipeStillChangesTheChapter() {
        show()

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 2")

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeRight() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Génesis 1")
        composeRule.onNodeWithContentDescription("Cerrar").assertDoesNotExist()
    }

    @Test
    fun withTheDrawerClosedALongPressStillSelectsText() {
        show()

        composeRule.onNodeWithText("Versículo 1.", substring = true)
            .performTouchInput { longClick(Offset(width * 0.15f, height * 0.1f)) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Copiar").assertIsDisplayed()
    }

    private companion object {
        const val MINUTE_MILLIS = 60_000L
    }
}
