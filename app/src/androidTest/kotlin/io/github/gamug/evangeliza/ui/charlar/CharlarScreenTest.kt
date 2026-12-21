package io.github.gamug.evangeliza.ui.charlar

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.WordSpan
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val VERSION = "Reina Valera 1909"
private val ITEM = BuscarItem(
    id = VerseId(43, 11, 35),
    reference = "Juan 11:35",
    text = "Jesús lloró",
    marks = listOf(WordSpan(0, 5)),
    exactMatch = true
)
private val PLAIN = ITEM.copy(id = VerseId(43, 3, 16), reference = "Juan 3:16", exactMatch = false)

/** The stateless Charlar screen in the states of docs/design/charlar.html. */
class CharlarScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val submits = mutableListOf<Unit>()
    private val modes = mutableListOf<EffortMode>()
    private val opened = mutableListOf<BuscarItem>()
    private val used = mutableListOf<Int>()
    private val retried = mutableListOf<Int>()
    private var settings = 0

    private fun block(body: BlockBody) = ChatMessage.Block(2, 1, "rv_1909", VERSION, body)

    private fun chat(body: BlockBody) =
        listOf(ChatMessage.Query(1, "luz", EffortMode.BUSCAR), block(body))

    private fun show(
        messages: List<ChatMessage> = emptyList(),
        mode: EffortMode = EffortMode.BUSCAR,
        withSettings: Boolean = false,
        announcement: String = ""
    ) {
        val state = CharlarUiState(mode = mode, versionName = VERSION, messages = messages)
        val actions = CharlarActions(
            onDraftChange = {},
            onSubmit = { submits += Unit },
            onSelectMode = { modes += it },
            onOpenPassage = { item, _ -> opened += item },
            banner = BannerActions(onUseBuscar = { used += it }, onRetry = { retried += it }),
            onOpenSearchSettings = if (withSettings) ({ settings++ }) else null
        )
        composeRule.setContent {
            EvangelizaTheme { CharlarScreen(state, actions, announcement = announcement) }
        }
    }

    private fun live(mode: LiveRegionMode) =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, mode)

    @Test
    fun buscarEmptyShowsTheEmptyBlockTheFieldAndTheModeButton() {
        show()

        composeRule.onNodeWithText("Charlar").assertExists()
        composeRule.onNodeWithText(VERSION).assertExists()
        composeRule.onNodeWithContentDescription("Conversación").assertExists()
        composeRule.onNodeWithText("Busca en la Biblia").assertExists()
        composeRule.onNodeWithText("Busca unas palabras o una referencia").assertExists()
        composeRule.onNodeWithContentDescription("Buscar").assertExists()
        composeRule.onNodeWithContentDescription("Modo: Buscar. Cambiar modo")
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun theFieldOfAnAiModeAsksAQuestion() {
        show(mode = EffortMode.BUSCAR_EN_DETALLE)

        composeRule.onNodeWithText("Escribe tu pregunta sobre la Biblia").assertExists()
        composeRule.onNodeWithContentDescription("Enviar pregunta").assertExists()
        composeRule.onNodeWithText("Pregunta sobre la Biblia").assertExists()
    }

    @Test
    fun theModeMenuListsThreeRowsAndMarksTheChosenOne() {
        show()

        composeRule.onNodeWithTag(CharlarTags.MODE_BUTTON).performClick()

        composeRule.onNodeWithTag(
            CharlarTags.MODE_BUSCAR
        ).assertIsSelected().assertHeightIsAtLeast(56.dp)
        composeRule.onNodeWithTag(CharlarTags.MODE_DETALLE).assertHeightIsAtLeast(56.dp)
        composeRule.onNodeWithTag(CharlarTags.MODE_PROFUNDO).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText(
            "Palabras exactas y referencias, en tu teléfono y sin conexión."
        ).assertExists()
        composeRule.onNodeWithText("llega en una versión posterior").assertExists()
    }

    @Test
    fun theDisabledRowIsNamedDoesNothingAndKeepsTheMenuOpen() {
        show()
        composeRule.onNodeWithTag(CharlarTags.MODE_BUTTON).performClick()

        composeRule.onNodeWithTag(CharlarTags.MODE_PROFUNDO)
            .assertIsNotEnabled()
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ContentDescription,
                    listOf("Pensamiento profundo, no disponible, llega en una versión posterior")
                )
            )
            .performClick()

        assertTrue(modes.isEmpty())
        composeRule.onNodeWithTag(CharlarTags.MODE_DETALLE).assertExists()
    }

    @Test
    fun choosingAnAvailableModeReportsItAndClosesTheMenu() {
        show()
        composeRule.onNodeWithTag(CharlarTags.MODE_BUTTON).performClick()

        composeRule.onNodeWithTag(CharlarTags.MODE_DETALLE).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(EffortMode.BUSCAR_EN_DETALLE), modes)
        composeRule.onNodeWithTag(CharlarTags.MODE_DETALLE).assertDoesNotExist()
    }

    @Test
    fun searchingShowsSkeletonCardsAnnouncedPolitely() {
        show(chat(BlockBody.Searching(skeleton = true)))

        composeRule.onNodeWithTag(CharlarTags.SKELETON)
            .assert(live(LiveRegionMode.Polite))
            .assert(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ContentDescription,
                    listOf("Buscando…")
                )
            )
    }

    @Test
    fun resultsShowTheLabelTheCardsAndTheBoldMatch() {
        show(chat(BlockBody.Cards(listOf(ITEM, PLAIN), cutOff = false, limit = 15)))

        composeRule.onNodeWithText("Resultados · $VERSION").assert(live(LiveRegionMode.Polite))
        val texts = composeRule.onNodeWithTag(CharlarTags.card(ITEM.id)).fetchSemanticsNode()
            .config[SemanticsProperties.Text]
        assertEquals(
            listOf("Juan 11:35", "coincidencia exacta", "Jesús lloró"),
            texts.map {
                it.text
            }
        )
        val bold = texts.last().spanStyles.single()
        assertEquals(FontWeight.W700, bold.item.fontWeight)
        assertEquals(0 to 5, bold.start to bold.end)
    }

    @Test
    fun aReferenceCardHasNoExactChip() {
        show(chat(BlockBody.Cards(listOf(PLAIN), cutOff = false, limit = 15)))

        composeRule.onNodeWithText("coincidencia exacta").assertDoesNotExist()
        composeRule.onNodeWithTag(CharlarTags.card(PLAIN.id)).assertExists()
    }

    @Test
    fun abrirCapituloIsItsOwnNodeOf48dpAndReportsTheCard() {
        show(chat(BlockBody.Cards(listOf(ITEM), cutOff = false, limit = 15)))

        composeRule.onNodeWithContentDescription("Abrir capítulo, Juan 11:35")
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithTag(CharlarTags.open(ITEM.id)).performClick()

        assertEquals(listOf(ITEM), opened)
    }

    @Test
    fun theCutOffNoteHidesTheSettingsButtonWithoutAnAction() {
        show(chat(BlockBody.Cards(listOf(ITEM), cutOff = true, limit = 15)))

        composeRule.onNodeWithText(
            "Se muestran las primeras 15 coincidencias. Puedes cambiarlo en Ajustes > Buscar."
        ).assertExists()
        composeRule.onNodeWithTag(CharlarTags.CUT_OFF_SETTINGS).assertDoesNotExist()
    }

    @Test
    fun theCutOffSettingsButtonOpensTheSettingsWhenWired() {
        show(chat(BlockBody.Cards(listOf(ITEM), cutOff = true, limit = 15)), withSettings = true)

        composeRule.onNodeWithTag(CharlarTags.CUT_OFF_SETTINGS).performClick()

        assertEquals(1, settings)
    }

    @Test
    fun noResultsShowTheEmptyBlock() {
        show(chat(BlockBody.NoResults))

        composeRule.onNodeWithText("No se encontraron pasajes").assertExists()
        composeRule.onNodeWithText(
            "Prueba con otras palabras o con una referencia, como «Juan 3:16»."
        ).assertExists()
    }

    @Test
    fun theUnavailableBannerOffersBuscarAndRetry() {
        show(
            chat(BlockBody.Unavailable(EffortMode.BUSCAR_EN_DETALLE)),
            mode = EffortMode.BUSCAR_EN_DETALLE
        )

        composeRule.onNodeWithText("La búsqueda no está disponible").assertExists()
        composeRule.onNodeWithText(
            "Puedes seguir leyendo y usar el modo Buscar, que no la necesita."
        ).assertExists()
        composeRule.onNodeWithTag(
            CharlarTags.USE_BUSCAR
        ).assertHeightIsAtLeast(48.dp).performClick()
        composeRule.onNodeWithTag(CharlarTags.UNAVAILABLE_RETRY).performClick()

        assertEquals(listOf(2), used)
        assertEquals(listOf(2), retried)
    }

    @Test
    fun tooManyWordsHasItsOwnBlock() {
        show(chat(BlockBody.TooManyWords))

        composeRule.onNodeWithText("Tu búsqueda tiene demasiadas palabras").assertExists()
        composeRule.onNodeWithText(
            "Usa como máximo 32 palabras o una referencia, como «Juan 3:16»."
        ).assertExists()
    }

    @Test
    fun aFailedSearchOffersToTryAgain() {
        show(chat(BlockBody.Failed))

        composeRule.onNodeWithText("No se pudo hacer la búsqueda").assertExists()
        composeRule.onNodeWithTag(CharlarTags.FAILED_RETRY).performClick()

        assertEquals(listOf(2), retried)
    }

    @Test
    fun theKeyboardActionAndTheSendButtonSubmit() {
        show()

        composeRule.onNodeWithTag(CharlarTags.FIELD).performTextInput("luz")
        composeRule.onNodeWithTag(CharlarTags.FIELD).performImeAction()
        composeRule.onNodeWithTag(CharlarTags.SEND).assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(2, submits.size)
    }

    @Test
    fun theModeAnnouncementIsAPoliteLiveRegion() {
        show(announcement = "Modo: Buscar")

        composeRule.onNodeWithTag(CharlarTags.ANNOUNCEMENT).assert(live(LiveRegionMode.Polite))
    }
}
