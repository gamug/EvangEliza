package io.github.gamug.evangeliza.ui.charlar

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.ui.AppShell
import io.github.gamug.evangeliza.ui.navigation.OtherTabScreens
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.FakeReadingRepository
import io.github.gamug.evangeliza.ui.reader.READER_TITLE_TAG
import io.github.gamug.evangeliza.ui.reader.bookInfo
import io.github.gamug.evangeliza.ui.reader.fakeVersion
import io.github.gamug.evangeliza.ui.reader.menu.MenuRowId
import io.github.gamug.evangeliza.ui.reader.menu.VERSE_MENU_ROW_TAG
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.settings.rememberAjustesScreens
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val WAIT_MILLIS = 5_000L
private const val VERSES_PER_CHAPTER = 20
private const val GENESIS = 1
private const val JOHN = 43
private const val JOHN_CHAPTERS = 3
private const val VERSE_SIXTEEN = 16
private const val TAP_X = 300f
private const val FIRST_LINE_Y = 20f
private const val SELECT_X = 30f

private fun bibleWithJohn() = FakeReadingRepository(
    fakeVersion(
        "rvg_2004",
        listOf(
            bookInfo(GENESIS, chapterCount = 2, name = "Génesis"),
            bookInfo(JOHN, chapterCount = JOHN_CHAPTERS, name = "Juan")
        ),
        versesPerChapter = VERSES_PER_CHAPTER
    )
)

/** The shell with the real Charlar screen over the real router and a fake Bible (AC-FR015-01, AC-FR049-01). */
class CharlarFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var container: FakeAppContainer

    @Before
    fun setUp() {
        container = FakeAppContainer(bibleWithJohn())
        composeRule.setContent {
            EvangelizaTheme {
                AppShell(
                    leerScreens = rememberReaderScreens(container, focusTitle = false),
                    otherScreens = OtherTabScreens(
                        charlar = rememberCharlarScreens(container),
                        ajustes = rememberAjustesScreens(container)
                    )
                )
            }
        }
    }

    private fun search(text: String) {
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.onNodeWithTag(CharlarTags.FIELD).performTextInput(text)
        composeRule.onNodeWithTag(CharlarTags.SEND).performClick()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(CharlarTags.RESULTS).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun aSearchShowsTheBubbleAndTheCards() {
        search("inventada")

        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertExists()
        composeRule.onNodeWithText("Resultados · Reina Valera Gómez 2004").assertExists()
        composeRule.onNodeWithTag(CharlarTags.card(VerseId(1, 1, 1))).assertExists()
    }

    @Test
    fun theChatSurvivesAChangeOfTab() {
        search("inventada")

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertExists()
        composeRule.onNodeWithTag(CharlarTags.RESULTS).assertExists()
    }

    private fun typeAndSend(text: String) {
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.onNodeWithTag(CharlarTags.FIELD).performTextInput(text)
        composeRule.onNodeWithTag(CharlarTags.SEND).performClick()
    }

    private fun waitForReader(title: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(READER_TITLE_TAG).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(READER_TITLE_TAG).assertTextContains(title)
    }

    private fun pressBack() {
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
    }

    @Test
    fun aReferenceOpensTheReaderAndBackReturnsToTheChat() {
        typeAndSend("Juan 3:16")
        waitForReader("Juan 3")
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).assertIsSelected()

        pressBack()

        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertExists()
        composeRule.onNodeWithTag(CharlarTags.card(VerseId(JOHN, 3, VERSE_SIXTEEN))).assertExists()
    }

    @Test
    fun openChapterShowsTheVerseAndBackKeepsTheChat() {
        search("16")
        val john = VerseId(JOHN, 3, VERSE_SIXTEEN)

        composeRule.onNodeWithTag(CharlarTags.open(john)).performScrollTo().performClick()
        waitForReader("Juan 3")

        pressBack()

        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertExists()
        composeRule.onNodeWithTag(CharlarTags.card(john)).assertExists()
    }

    @Test
    fun aMissingChapterOpensThePickerWithTheBanner() {
        typeAndSend("Juan 22")

        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithText(
                "Juan no tiene capítulo 22"
            ).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun tapFirstVerse() {
        composeRule.onNodeWithText("Versículo 1.", substring = true)
            .performTouchInput { click(Offset(TAP_X, FIRST_LINE_Y)) }
        composeRule.waitForIdle()
    }

    @Test
    fun preguntarALaIaOpensANewDetalleChatWithTheReferenceAndNothingSent() {
        search("inventada")
        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).performClick()
        composeRule.waitForIdle()
        tapFirstVerse()

        composeRule.onNodeWithTag(VERSE_MENU_ROW_TAG + MenuRowId.ASK.tag).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(CharlarTags.MODE_BUTTON)
            .assertContentDescriptionEquals("Modo: Buscar en detalle. Cambiar modo")
        val typed = composeRule.onNodeWithTag(CharlarTags.FIELD)
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertTrue(typed, Regex("""Génesis 1:\d+ """).matches(typed))
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onNodeWithTag(CharlarTags.FIELD)
                .fetchSemanticsNode().config[SemanticsProperties.Focused]
        }
        composeRule.onAllNodesWithTag(CharlarTags.BUBBLE).assertCountEquals(0)
        composeRule.onAllNodesWithTag(CharlarTags.RESULTS).assertCountEquals(0)
        composeRule.onAllNodesWithTag(CharlarTags.UNAVAILABLE).assertCountEquals(0)
    }

    @Test
    fun buscarPasajesRelacionadosOpensCharlarInDetalleWithTheFieldFilledAndNothingSent() {
        tapFirstVerse()

        composeRule.onNodeWithTag(VERSE_MENU_ROW_TAG + MenuRowId.RELATED.tag).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(CharlarTags.MODE_BUTTON)
            .assertContentDescriptionEquals("Modo: Buscar en detalle. Cambiar modo")
        composeRule.onNodeWithTag(CharlarTags.FIELD)
            .assertTextContains("Pasajes relacionados con ", substring = true)
        composeRule.onAllNodesWithTag(CharlarTags.BUBBLE).assertCountEquals(0)
        composeRule.onAllNodesWithTag(CharlarTags.UNAVAILABLE).assertCountEquals(0)
    }

    @Test
    fun buscarInTheSelectionToolbarOpensCharlarInBuscarWithTheTextAndNothingRun() {
        composeRule.onNodeWithText("Versículo 1.", substring = true)
            .performTouchInput { longClick(Offset(SELECT_X, FIRST_LINE_Y)) }
        composeRule.waitForIdle()

        composeRule.onNode(hasText("Buscar")).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).assertIsSelected()
        composeRule.onNodeWithTag(CharlarTags.MODE_BUTTON)
            .assertContentDescriptionEquals("Modo: Buscar. Cambiar modo")
        val typed = composeRule.onNodeWithTag(CharlarTags.FIELD)
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertTrue(typed.isNotBlank())
        composeRule.onAllNodesWithTag(CharlarTags.BUBBLE).assertCountEquals(0)
        composeRule.onAllNodesWithTag(CharlarTags.RESULTS).assertCountEquals(0)
    }

    private fun pickDetalle() {
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.onNodeWithTag(CharlarTags.MODE_BUTTON).performClick()
        composeRule.onNodeWithTag(CharlarTags.MODE_DETALLE).performClick()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(CharlarTags.NOTICE).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun theNoticeClosesWithEntendidoAndStaysClosed() {
        pickDetalle()

        composeRule.onNodeWithTag(CharlarTags.NOTICE_OK).performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithTag(CharlarTags.NOTICE).assertCountEquals(0)

        composeRule.onNodeWithTag(TopLevelTab.Ajustes.tabTag).performClick()
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag(CharlarTags.NOTICE).assertCountEquals(0)
    }

    @Test
    fun anAiQuestionClearsTheFieldAndShowsTheUnavailableBanner() {
        pickDetalle()

        composeRule.onNodeWithTag(CharlarTags.FIELD).performTextInput("¿Qué es la fe?")
        composeRule.onNodeWithTag(CharlarTags.SEND).performClick()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(
                CharlarTags.UNAVAILABLE
            ).fetchSemanticsNodes().isNotEmpty()
        }

        val typed = composeRule.onNodeWithTag(CharlarTags.FIELD)
            .fetchSemanticsNode().config[SemanticsProperties.EditableText].text
        assertEquals("", typed)
        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertExists()
        composeRule.onAllNodesWithTag(CharlarTags.NOTICE).assertCountEquals(0)
    }

    @Test
    fun aTabBarTapClearsTheOriginSoBackExitsAsBefore() {
        typeAndSend("Juan 3:16")
        waitForReader("Juan 3")

        composeRule.onNodeWithTag(TopLevelTab.Leer.tabTag).performClick()
        composeRule.waitForIdle()

        val handled = composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.hasEnabledCallbacks()
        }
        assertFalse(handled)
    }
}
