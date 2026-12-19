package io.github.gamug.evangeliza.ui.reader

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.ui.AppShell
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val TEXT_NODE = "Versículo 1."

class FreeSelectionTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val verses = listOf(
        Verse(VerseId(1, 1, 1), "Palabra inventada uno de prueba."),
        Verse(VerseId(1, 1, 2), "Segunda frase hueca con varias palabras."),
        Verse(VerseId(1, 1, 3), "Tercera nota falsa para llenar renglones."),
        Verse(VerseId(1, 1, 4), "Cuarta línea inventada sin sentido real."),
        Verse(VerseId(1, 1, 5), "Quinta frase de relleno para el ensayo.")
    )
    private lateinit var paragraph: ChapterParagraph
    private val state = ChapterTextState()

    private fun showText(dropCap: Boolean = false, searchAvailable: Boolean = false) {
        paragraph = buildChapterParagraph(verses, dropCap, SpanStyle()) { "V$it" }
        composeRule.setContent {
            EvangelizaTheme {
                Box {
                    ChapterText(verses, dropCap, state = state)
                    SelectionOverlay(
                        state = state,
                        actions = toolbarActions(state, searchAvailable),
                        viewport = null,
                        modifier = Modifier
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun offsetOf(word: String) = paragraph.text.text.indexOf(word)

    private fun longPressAt(offset: Int) {
        val position = checkNotNull(state.positionOf(offset))
        composeRule.onNodeWithText(TEXT_NODE, substring = true)
            .performTouchInput { longClick(position) }
        composeRule.waitForIdle()
    }

    @Test
    fun aLongPressSelectsTheWordAndShowsCopiarAndCompartir() {
        showText()
        val start = offsetOf("inventada")

        longPressAt(start + 2)

        assertEquals(TextRange(start, start + "inventada".length), state.selection)
        composeRule.onNodeWithText("Copiar").assertIsDisplayed()
        composeRule.onNodeWithText("Compartir").assertIsDisplayed()
        composeRule.onNodeWithText("Buscar").assertDoesNotExist()
        composeRule.onNodeWithTag(SELECTION_HANDLE_START_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag(SELECTION_HANDLE_END_TAG).assertIsDisplayed()
    }

    @Test
    fun buscarShowsOnlyWhenSearchIsAvailable() {
        showText(searchAvailable = true)

        longPressAt(offsetOf("hueca"))

        composeRule.onNodeWithText("Buscar").assertIsDisplayed()
    }

    @Test
    fun aTapClearsTheSelection() {
        showText()
        val start = offsetOf("nota")
        longPressAt(start)
        assertNotNull(state.selection)

        val position = checkNotNull(state.positionOf(offsetOf("Cuarta")))
        composeRule.onNodeWithText(TEXT_NODE, substring = true)
            .performTouchInput { click(position) }
        composeRule.waitForIdle()

        assertNull(state.selection)
        composeRule.onNodeWithText("Copiar").assertDoesNotExist()
    }

    @Test
    fun aLongPressOnAVerseNumberSelectsTheWholeVerse() {
        showText()
        val span = paragraph.verseSpans[1]

        longPressAt(span.numberStart)

        assertEquals(TextRange(span.numberStart, span.end), state.selection)
    }

    @Test
    fun aLongPressOnTheInitialSelectsTheFirstWordWithItsLetter() {
        showText(dropCap = true)
        val geometry = checkNotNull(state.layout?.geometry)

        composeRule.onNodeWithText(TEXT_NODE, substring = true)
            .performTouchInput { longClick(Offset(geometry.floatW / 2, geometry.floatH / 2)) }
        composeRule.waitForIdle()

        val selected = checkNotNull(paragraph.selectedText(checkNotNull(state.selection)))
        assertEquals("Palabra", selected.text)
        assertEquals(1, selected.firstVerse)
    }

    @Test
    fun draggingTheEndHandleOntoALaterVerseKeepsTheToolbar() {
        showText()
        longPressAt(offsetOf("inventada"))
        val layout = checkNotNull(state.layout)
        val range = checkNotNull(state.selection)
        val target = checkNotNull(state.positionOf(offsetOf("relleno")))
        val lift = with(composeRule.density) { HANDLE_LIFT.toPx() }
        val anchor = state.origin + layout.handleAnchor(range.end, start = false)
        val delta = target - (anchor - Offset(0f, lift))

        composeRule.onNodeWithTag(SELECTION_HANDLE_END_TAG).performTouchInput {
            down(center)
            moveBy(delta)
            up()
        }
        composeRule.waitForIdle()

        val selected = checkNotNull(paragraph.selectedText(checkNotNull(state.selection)))
        assertEquals(1, selected.firstVerse)
        assertEquals(5, selected.lastVerse)
        composeRule.onNodeWithText("Copiar").assertIsDisplayed()
    }

    // The text is not selectable by TalkBack, so these go through the whole reader screen.
    private fun showReader(
        number: Int = 2,
        onPrevious: () -> Unit = {},
        onSearchText: ((String) -> Unit)? = null
    ) {
        composeRule.setContent {
            EvangelizaTheme {
                ReaderScreen(
                    ReaderUiState.Loaded(chapter(number), scrollToVerse = null, requestId = 1),
                    ReaderActions(
                        onPrevious = onPrevious,
                        onNext = {},
                        onRetry = {},
                        navigation = ReaderNavigation(onOpenPicker = {
                        }, onOpenReadingSettings = {}),
                        progress = ReaderProgress(onScrolledToVerse = {}, onChapterDrawn = {}),
                        text = ReaderTextActions(onShareText = {}, onSearchText = onSearchText)
                    )
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun chapter(number: Int) = Chapter(
        version = versionInfo("rvg_2004"),
        book = bookInfo(1, chapterCount = 2, name = "Génesis"),
        number = number,
        verses = (1..30).map {
            Verse(
                VerseId(1, number, it),
                "Frase inventada bastante larga para ocupar varias líneas."
            )
        }
    )

    // Without an initial, the first thing on the first line is the number of verse 1.
    private fun longPressFirstVerseNumber() {
        composeRule.onNodeWithText(TEXT_NODE, substring = true)
            .performTouchInput { longClick(Offset(4.dp.toPx(), 14.dp.toPx())) }
        composeRule.waitForIdle()
    }

    @Test
    fun backClearsTheSelectionBeforeLeaving() {
        showReader()
        longPressFirstVerseNumber()
        composeRule.onNodeWithText("Copiar").assertIsDisplayed()

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Copiar").assertDoesNotExist()
    }

    @Test
    fun withASelectionASwipeDoesNotChangeTheChapter() {
        val calls = mutableListOf<String>()
        showReader(onPrevious = { calls += "previous" })
        longPressFirstVerseNumber()

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeRight() }

        assertTrue(calls.isEmpty())
        composeRule.onNodeWithText("Copiar").assertIsDisplayed()
    }

    // A fast flick can end with the lift of the finger far from where it came down.
    @Test
    fun aFlickWithOnlyTheLiftFarAwayDoesNotClearTheSelection() {
        showReader()
        longPressFirstVerseNumber()

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput {
            down(center)
            updatePointerTo(0, center + Offset(-300f, 0f))
            up()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Copiar").assertIsDisplayed()
    }

    @Test
    fun aSwipeWithoutASelectionStillChangesTheChapter() {
        val calls = mutableListOf<String>()
        showReader(onPrevious = { calls += "previous" })

        composeRule.onNodeWithTag(READER_BODY_TAG).performTouchInput { swipeRight() }

        assertEquals(listOf("previous"), calls)
    }

    @Test
    fun buscarFollowsTheSearchAction() {
        showReader(onSearchText = {})
        longPressFirstVerseNumber()

        composeRule.onNodeWithText("Buscar").assertIsDisplayed()
    }

    @Test
    fun buscarHandsTheSelectedWordsToTheHookAndClearsTheSelection() {
        val searched = mutableListOf<String>()
        showReader(onSearchText = { searched += it })
        longPressFirstVerseNumber()

        composeRule.onNodeWithText("Buscar").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Frase inventada bastante larga para ocupar varias líneas."), searched)
        composeRule.onNodeWithText("Copiar").assertDoesNotExist()
    }

    @Test
    fun withoutTheSearchHookBuscarIsAbsentInTheReader() {
        showReader()
        longPressFirstVerseNumber()

        composeRule.onNodeWithText("Copiar").assertIsDisplayed()
        composeRule.onNodeWithText("Buscar").assertDoesNotExist()
    }

    @Test
    fun changingTheChapterClearsTheSelection() {
        val container = FakeAppContainer(twoChapterRepository(), quietTabsCard())
        composeRule.setContent {
            EvangelizaTheme {
                AppShell(leerScreens = rememberReaderScreens(container, focusTitle = false))
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(TEXT_NODE, substring = true)
            .performTouchInput { longClick(Offset(10.dp.toPx(), 20.dp.toPx())) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Copiar").assertIsDisplayed()

        composeRule.onNodeWithText("Siguiente").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Copiar").assertDoesNotExist()
    }
}
