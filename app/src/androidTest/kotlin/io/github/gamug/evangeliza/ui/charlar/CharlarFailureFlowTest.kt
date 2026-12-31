package io.github.gamug.evangeliza.ui.charlar

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.charlar.DetallePhase
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.charlar.EffortRouting
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.BuscarResult
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.AppShell
import io.github.gamug.evangeliza.ui.navigation.OtherTabScreens
import io.github.gamug.evangeliza.ui.navigation.TopLevelTab
import io.github.gamug.evangeliza.ui.reader.FakeAppContainer
import io.github.gamug.evangeliza.ui.reader.FakeReadingRepository
import io.github.gamug.evangeliza.ui.reader.bookInfo
import io.github.gamug.evangeliza.ui.reader.fakeVersion
import io.github.gamug.evangeliza.ui.reader.rememberReaderScreens
import io.github.gamug.evangeliza.ui.settings.AI_BACK_TAG
import io.github.gamug.evangeliza.ui.settings.AI_BANNER_TAG
import io.github.gamug.evangeliza.ui.settings.AI_SETTINGS_TAG
import io.github.gamug.evangeliza.ui.settings.rememberAjustesScreens
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val WAIT_MILLIS = 5_000L
private const val JOHN = 43
private const val QUESTION = "¿Qué es la fe?"
private val CARD = BuscarItem(VerseId(JOHN, 11, 35), "Juan 11:35", "Jesús lloró", emptyList(), true)

/** The router of this test: an AI question fails with [code]; Buscar finds one card. Every call is recorded. */
private class FailingRouter(var code: ErrorCode) : EffortRouting {
    val calls = mutableListOf<Pair<EffortMode, String>>()

    override suspend fun route(
        mode: EffortMode,
        query: String,
        version: VersionInfo,
        onPhase: (DetallePhase) -> Unit
    ): EffortAnswer {
        calls += mode to query
        return if (mode == EffortMode.BUSCAR) {
            EffortAnswer.Buscar(BuscarResult.Words(version, listOf(CARD), false, limit = 15))
        } else {
            EffortAnswer.Failed(code)
        }
    }
}

private fun bibleWithJohn() = FakeReadingRepository(
    fakeVersion("rvg_2004", listOf(bookInfo(JOHN, chapterCount = 3, name = "Juan")))
)

/** The shell with the real Charlar screen over a router that fails (AC-FR021-01, AC-FR021-02, AC-FR021-03). */
class CharlarFailureFlowTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val router = FailingRouter(ErrorCode.AUTHENTICATION)

    @Before
    fun setUp() {
        val container = FakeAppContainer(bibleWithJohn()).apply { routing = router }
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
        composeRule.onNodeWithTag(TopLevelTab.Charlar.tabTag).performClick()
        composeRule.onNodeWithTag(CharlarTags.MODE_BUTTON).performClick()
        composeRule.onNodeWithTag(CharlarTags.MODE_DETALLE).performClick()
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(CharlarTags.NOTICE).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(CharlarTags.NOTICE_OK).performClick()
        composeRule.onNodeWithTag(CharlarTags.FIELD).performTextInput(QUESTION)
        composeRule.onNodeWithTag(CharlarTags.SEND).performClick()
        waitFor(CharlarTags.FAILURE)
    }

    private fun waitFor(tag: String) {
        composeRule.waitUntil(WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun openAiSettings() {
        composeRule.onNodeWithTag(CharlarTags.FAILURE_AI_SETTINGS).performClick()
        composeRule.onNodeWithTag(AI_SETTINGS_TAG).assertExists()
    }

    private fun assertChatIntact() {
        composeRule.onNodeWithTag(CharlarTags.FIELD).assertExists()
        composeRule.onNodeWithTag(CharlarTags.BUBBLE).assertExists()
        composeRule.onNodeWithTag(CharlarTags.FAILURE).assertExists()
        assertEquals(1, router.calls.size)
    }

    @Test
    fun abrirAjustesDeIaReturnsToTheSameChat() {
        openAiSettings()
        waitFor(AI_BANNER_TAG)

        composeRule.onNodeWithTag(AI_BACK_TAG).assertContentDescriptionEquals("Volver a Charlar")
        composeRule.onNodeWithTag(AI_BACK_TAG).performClick()
        composeRule.waitForIdle()

        assertChatIntact()

        router.code = ErrorCode.TIMEOUT
        composeRule.onNodeWithTag(CharlarTags.FAILURE_RETRY).performClick()
        waitFor(CharlarTags.FAILURE)
        composeRule.waitUntil(WAIT_MILLIS) { router.calls.size == 2 }

        assertEquals(EffortMode.BUSCAR_EN_DETALLE to QUESTION, router.calls.last())
    }

    @Test
    fun systemBackFromTheAiSettingsKeepsTheChat() {
        openAiSettings()

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        assertChatIntact()
    }

    @Test
    fun buscarSinConexionShowsTheCardsInPlaceOfTheBanner() {
        router.code = ErrorCode.NETWORK
        composeRule.onNodeWithTag(CharlarTags.FAILURE_RETRY).performClick()
        waitFor(CharlarTags.FAILURE_SEARCH_OFFLINE)

        composeRule.onNodeWithTag(CharlarTags.FAILURE_SEARCH_OFFLINE).performClick()
        waitFor(CharlarTags.RESULTS)

        composeRule.onAllNodesWithTag(CharlarTags.FAILURE).assertCountEquals(0)
        composeRule.onNodeWithTag(CharlarTags.card(CARD.id)).assertExists()
        composeRule.onNodeWithTag(CharlarTags.MODE_BUTTON)
            .assertContentDescriptionEquals("Modo: Buscar. Cambiar modo")
        assertEquals(EffortMode.BUSCAR to QUESTION, router.calls.last())
    }
}
