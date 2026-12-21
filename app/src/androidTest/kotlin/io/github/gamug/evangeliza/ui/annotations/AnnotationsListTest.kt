package io.github.gamug.evangeliza.ui.annotations

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.annotations.TextPoint
import io.github.gamug.evangeliza.domain.annotations.TextSpan
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.ui.AppShell
import io.github.gamug.evangeliza.ui.drawer.DRAWER_TAB_HISTORY_TAG
import io.github.gamug.evangeliza.ui.drawer.DRAWER_TAB_MARKS_TAG
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.FakeReadingRepository
import io.github.gamug.evangeliza.ui.reader.READER_TITLE_TAG
import io.github.gamug.evangeliza.ui.reader.SwitchableAnnotations
import io.github.gamug.evangeliza.ui.reader.bookInfo
import io.github.gamug.evangeliza.ui.reader.fakeVersion
import io.github.gamug.evangeliza.ui.reader.menu.NOTE_EDITOR_TAG
import io.github.gamug.evangeliza.ui.reader.menu.NOTE_FIELD_TAG
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val MENU = "Abrir historial y marcadores"
private const val WAIT_MILLIS = 10_000L
private const val STAMP_GAP_MILLIS = 5L
private const val NOTE_BODY = "Nota de prueba inventada"

/** S-07: the bookmarks and notes tab of the Leer drawer, inside the shell. */
class AnnotationsListTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val full = fakeVersion(
        "rvg_2004",
        listOf(bookInfo(1, chapterCount = 3, name = "Libro inventado")),
        versesPerChapter = 4
    )
    private val newOnly = fakeVersion(
        "rv_1858",
        listOf(bookInfo(43, chapterCount = 3, name = "Libro nuevo")),
        versesPerChapter = 4
    )
    private val reading = FakeReadingRepository(full, newOnly)
    private lateinit var store: SwitchableAnnotations

    @Before
    fun setUp() {
        store = SwitchableAnnotations(composeRule.activity, reading)
    }

    @After
    fun tearDown() = store.close()

    private val chapterTwo
        get() = Chapter(
            full.info,
            bookInfo(1, chapterCount = 3, name = "Libro inventado"),
            2,
            full.verses.getValue(ChapterRef(1, 2))
        )

    private fun bookmark(verse: Int) = runBlocking {
        store.annotations.bookmarks.add(listOf(VerseId(1, 2, verse)))
        Thread.sleep(STAMP_GAP_MILLIS)
    }

    private fun note(verse: Int) = runBlocking {
        val chapter = chapterTwo
        val length = chapter.verses[verse - 1].text.length
        val span = TextSpan(
            "rvg_2004",
            ChapterRef(1, 2),
            TextPoint(verse, 0),
            TextPoint(verse, length)
        )
        store.annotations.notes.add(chapter, span, NOTE_BODY)
        Thread.sleep(STAMP_GAP_MILLIS)
    }

    private fun highlight(verse: Int) = runBlocking {
        val chapter = chapterTwo
        val length = chapter.verses[verse - 1].text.length
        val span = TextSpan(
            "rvg_2004",
            ChapterRef(1, 2),
            TextPoint(verse, 0),
            TextPoint(verse, length)
        )
        store.annotations.highlights.apply(chapter, listOf(span), HighlightColor.YELLOW)
        Thread.sleep(STAMP_GAP_MILLIS)
    }

    private fun show(activeCode: String? = null) {
        val container = FakeAppContainer(reading, annotations = store.annotations)
        if (activeCode != null) runBlocking { container.activeVersion.select(activeCode) }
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

    private fun openMarks() {
        openDrawer()
        composeRule.onNodeWithTag(DRAWER_TAB_MARKS_TAG).performClick()
        composeRule.waitForIdle()
    }

    private fun rowTag(verse: Int, note: Boolean) =
        "annotation_row_1-2-${verse}_${if (note) "1" else "b"}"

    private fun row(verse: Int, note: Boolean = false) =
        composeRule.onNodeWithTag(rowTag(verse, note))

    private fun top(verse: Int, note: Boolean = false): Float =
        row(verse, note).fetchSemanticsNode().boundsInRoot.top

    @Test
    fun theDrawerHasHistorialAndMarcadoresYNotasTabs() {
        show()

        openDrawer()

        composeRule.onNodeWithTag(DRAWER_TAB_HISTORY_TAG).assertIsDisplayed().assertIsSelected()
        composeRule.onNodeWithText("Marcadores y notas").assertIsDisplayed()
        composeRule.onNodeWithTag(DRAWER_TAB_MARKS_TAG).performClick()
        composeRule.onNodeWithTag(DRAWER_TAB_MARKS_TAG).assertIsSelected()
    }

    @Test
    fun theLastTabUsedIsKeptWhenTheDrawerOpensAgain() {
        show()
        openMarks()

        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.waitForIdle()
        openDrawer()

        composeRule.onNodeWithTag(DRAWER_TAB_MARKS_TAG).assertIsSelected()
    }

    @Test
    fun theListShowsBookmarksAndNotesNewestFirstWithoutHighlights() {
        bookmark(1)
        note(3)
        highlight(2)
        bookmark(4)
        show()

        openMarks()

        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(rowTag(4, false)).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(top(4) < top(3, note = true))
        assertTrue(top(3, note = true) < top(1))
        composeRule.onNodeWithText("Libro inventado 2:4").assertIsDisplayed()
        composeRule.onNodeWithText(NOTE_BODY).assertIsDisplayed()
        composeRule.onAllNodesWithTag(rowTag(2, false)).assertCountEquals(0)
    }

    @Test
    fun aBookmarkRowOpensTheReaderAtThatVerse() {
        bookmark(4)
        show()
        openMarks()

        row(4).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Libro inventado 2")
        composeRule.onNodeWithTag(DRAWER_TAB_MARKS_TAG).assertDoesNotExist()
    }

    @Test
    fun aNoteRowOpensTheReaderAndTheNoteEditor() {
        note(3)
        show()
        openMarks()

        row(3, note = true).performClick()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(NOTE_EDITOR_TAG).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains("Libro inventado 2")
        composeRule.onNodeWithTag(NOTE_FIELD_TAG).assertTextContains(NOTE_BODY)
    }

    @Test
    fun anEmptyListTellsSo() {
        show()

        openMarks()

        composeRule.onNodeWithText("Aún no tienes marcadores ni notas").assertIsDisplayed()
        composeRule.onNodeWithText("Toca un versículo y elige Guardar o Añadir nota.")
            .assertIsDisplayed()
    }

    @Test
    fun aFailedReadShowsTheErrorAndReintentarLoads() {
        bookmark(4)
        show()
        reading.failWith = DomainException(ErrorCode.STORAGE, "test")
        openMarks()
        composeRule.onNodeWithText("No se pudieron cargar tus marcadores y notas")
            .assertIsDisplayed()

        reading.failWith = null
        composeRule.onNodeWithText("Reintentar").performClick()
        composeRule.waitForIdle()

        row(4).assertIsDisplayed()
    }

    @Test
    fun aRowOfABookTheVersionLacksSaysNotInVersionAndOpensThePicker() {
        runBlocking { store.annotations.bookmarks.add(listOf(VerseId(1, 2, 4))) }
        show(activeCode = "rv_1858")
        openMarks()

        composeRule.onNodeWithText("No está en Reina Valera 1858").assertIsDisplayed()
        composeRule.onNodeWithText("Libro inventado 2:4").assertIsDisplayed()
        row(4).performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Este pasaje no está en Reina Valera 1858").assertIsDisplayed()
    }

    @Test
    fun backClosesTheDrawer() {
        show()
        openMarks()

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(DRAWER_TAB_MARKS_TAG).assertDoesNotExist()
    }
}
