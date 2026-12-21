package io.github.gamug.evangeliza.ui.reader

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import io.github.gamug.evangeliza.ui.AppShell
import io.github.gamug.evangeliza.ui.navigation.Routes
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.picker.PICKER_GRID_TAG
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** The reader and the picker together, inside the shell. */
class LeerFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navController: NavHostController
    private val progressRepository = FakeReadingProgressRepository()

    private val oldAndNew = FakeReadingRepository(
        fakeVersion(
            "rvg_2004",
            listOf(
                bookInfo(1, chapterCount = 2, name = "Génesis"),
                bookInfo(2, chapterCount = 2, name = "Éxodo"),
                bookInfo(43, chapterCount = 3, name = "Juan")
            ),
            versesPerChapter = 150
        )
    )

    @Test
    fun theTitleOpensThePickerAndTheChosenVerseIsScrolledTo() {
        show(oldAndNew)
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertContentDescriptionEquals(
            "Génesis 1, Reina Valera Gómez 2004. Cambiar libro y capítulo"
        )

        openPicker()
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).assertDoesNotExist()
        composeRule.onNodeWithText("Juan").performClick()
        click("Capítulo 3")
        composeRule.onNodeWithTag(PICKER_GRID_TAG)
            .performScrollToNode(hasContentDescription("Versículo 75"))
        click("Versículo 75")

        assertReading("Juan 3")
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).assertIsDisplayed()
        composeRule.onNodeWithText("Capítulo 3").assertIsNotDisplayed()
        val scroll = composeRule.onNode(hasScrollAction()).fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange]
        assertTrue(scroll.value() > 0f && scroll.value() < scroll.maxValue())
    }

    @Test
    fun theWholeChapterOpensAtItsTop() {
        show(oldAndNew)

        openPicker()
        composeRule.onNodeWithText("Juan").performClick()
        click("Capítulo 3")
        composeRule.onNodeWithText("Leer Juan 3 completo").performClick()

        assertReading("Juan 3")
        composeRule.onNodeWithText("Capítulo 3").assertIsDisplayed()
    }

    @Test
    fun anotherBookIsReachedThroughThePicker() {
        show(oldAndNew)

        openPicker()
        composeRule.onNodeWithText("Éxodo").performClick()
        click("Capítulo 1")
        composeRule.onNodeWithText("Leer Éxodo 1 completo").performClick()

        assertReading("Éxodo 1")
    }

    @Test
    fun backGoesOneStepAtATimeAndThenClosesWithoutChanges() {
        show(oldAndNew)
        openPicker()
        composeRule.onNodeWithText("Juan").performClick()
        click("Capítulo 3")

        pressBack()
        composeRule.onNodeWithText("Elegir capítulo").assertIsDisplayed()
        pressBack()
        composeRule.onNodeWithText("Elegir libro").assertIsDisplayed()
        pressBack()

        assertReading("Génesis 1")
    }

    @Test
    fun closeReturnsToTheReaderUnchanged() {
        show(oldAndNew)
        openPicker()

        click("Cerrar el selector")

        assertReading("Génesis 1")
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).assertIsDisplayed()
    }

    @Test
    fun aMissingBookOpensThePickerAndClosingKeepsTheChapter() {
        show(
            FakeReadingRepository(
                fakeVersion("rv_1858", listOf(bookInfo(40, chapterCount = 2, name = "Mateo")))
            )
        )
        click("Capítulo siguiente: Mateo 2")

        request(book = 19, chapter = 23)

        composeRule.onNodeWithText("Este pasaje no está en Reina Valera 1858").assertIsDisplayed()
        composeRule.onNodeWithText("tu lectura sigue en Mateo 2.", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).assertDoesNotExist()

        click("Cerrar el selector")

        assertReading("Mateo 2")
    }

    @Test
    fun aMissingChapterOpensOnTheChaptersOfTheBook() {
        show(oldAndNew)

        request(book = 43, chapter = 22)

        composeRule.onNodeWithText("Juan no tiene capítulo 22").assertIsDisplayed()
        click("Capítulo 3")
        composeRule.onNodeWithText("Juan no tiene capítulo 22").assertDoesNotExist()
    }

    @Test
    fun aSwipeToTheLeftOpensTheNextChapterAtItsTop() {
        show(oldAndNew)

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertReading("Génesis 2")
        composeRule.onNodeWithText("Capítulo 2").assertIsDisplayed()
    }

    @Test
    fun aSwipeToTheRightGoesBackAndTheFirstChapterStays() {
        show(oldAndNew)
        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeRight() }
        composeRule.waitForIdle()
        assertReading("Génesis 1")

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertReading("Génesis 2")
        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeRight() }
        composeRule.waitForIdle()

        assertReading("Génesis 1")
    }

    @Test
    fun theLastChapterOfTheBookStaysOnALeftSwipe() {
        show(oldAndNew)
        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertReading("Génesis 2")
    }

    @Test
    fun theChapterIsRecordedWhenShownAndAgainWhenTheReaderStops() {
        show(oldAndNew)
        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeLeft() }
        composeRule.waitUntil { progressRepository.recorded.size == 2 }

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)

        composeRule.waitUntil { progressRepository.recorded.size == 3 }
        assertEquals(
            listOf(1, 2, 2),
            progressRepository.recorded.map { it.place.ref.chapter }
        )
    }

    private fun show(repository: FakeReadingRepository) {
        val container = FakeAppContainer(
            repository,
            readingProgress = quietReadingProgress(progressRepository)
        )
        composeRule.setContent {
            navController = rememberNavController()
            EvangelizaTheme {
                AppShell(
                    navController = navController,
                    leerScreens = rememberReaderScreens(container, focusTitle = false)
                )
            }
        }
        composeRule.waitForIdle()
    }

    /** Asks for a passage as history or a typed reference will. */
    private fun request(book: Int, chapter: Int) {
        composeRule.runOnUiThread {
            val graph = navController.getBackStackEntry(Routes.LEER)
            ViewModelProvider(graph)[ReaderViewModel::class.java]
                .request(book, chapter, verse = null)
        }
        composeRule.waitForIdle()
    }

    private fun openPicker() {
        composeRule.onNodeWithTag(READER_TITLE_TAG).performClick()
        composeRule.onNodeWithText("Elegir libro").assertIsDisplayed()
    }

    private fun click(description: String) {
        composeRule.onNodeWithContentDescription(description).performClick()
    }

    private fun assertReading(label: String) {
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains(label)
    }

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }
}
