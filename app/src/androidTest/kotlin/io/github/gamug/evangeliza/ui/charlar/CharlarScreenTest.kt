package io.github.gamug.evangeliza.ui.charlar

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.WordSpan
import io.github.gamug.evangeliza.domain.charlar.AnswerBlock
import io.github.gamug.evangeliza.domain.charlar.AnswerPart
import io.github.gamug.evangeliza.domain.charlar.AnswerSection
import io.github.gamug.evangeliza.domain.charlar.CheckedAnswer
import io.github.gamug.evangeliza.domain.charlar.Citation
import io.github.gamug.evangeliza.domain.charlar.DetallePhase
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.settings.AiNoticeStatus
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
private const val SIZE = 12_205_312L
private val BOOKS = mapOf(49 to "Efesios")
private val EFE8 = Citation(listOf(Verse(VerseId(49, 2, 8), "Porque por gracia sois salvos")))
private val EFE9_10 = Citation(
    listOf(
        Verse(VerseId(49, 2, 9), "No por obras"),
        Verse(VerseId(49, 2, 10), "Hechura suya somos")
    )
)

private fun answer(vararg sections: AnswerSection, dropped: Int = 0, truncated: Boolean = false) =
    BlockBody.Answer(CheckedAnswer("rv_1909", sections.toList(), dropped, truncated), BOOKS)

/** The stateless Charlar screen in the states of docs/design/charlar.html. */
class CharlarScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val ui = mutableStateOf(CharlarUiState())
    private val submits = mutableListOf<Unit>()
    private val modes = mutableListOf<EffortMode>()
    private val opened = mutableListOf<BuscarItem>()
    private val used = mutableListOf<Int>()
    private val retried = mutableListOf<Int>()
    private val citations = mutableListOf<Citation>()
    private var acknowledged = 0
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
        showState(state, withSettings, announcement)
    }

    private fun showState(
        state: CharlarUiState,
        withSettings: Boolean = false,
        announcement: String = "",
        fontScale: Float = 1f
    ) {
        ui.value = state
        val actions = CharlarActions(
            onDraftChange = {},
            onSubmit = { submits += Unit },
            onSelectMode = { modes += it },
            onOpenPassage = { item, _ -> opened += item },
            banner = BannerActions(
                onUseBuscar = { used += it },
                onRetry = { retried += it },
                onOpenCitation = { citation, _ -> citations += citation },
                notice = NoticeActions(onAcknowledge = { acknowledged++ })
            ),
            settings = SettingsActions(
                onOpenSearch = if (withSettings) ({ settings++ }) else null
            )
        )
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                EvangelizaTheme {
                    CharlarScreen(ui.value, actions, announcement = announcement)
                }
            }
        }
    }

    private fun update(change: (CharlarUiState) -> CharlarUiState) {
        ui.value = change(ui.value)
        composeRule.waitForIdle()
    }

    private fun answerState(body: BlockBody, fontScale: Float = 1f) = showState(
        CharlarUiState(
            mode = EffortMode.BUSCAR_EN_DETALLE,
            versionName = VERSION,
            notice = AiNoticeStatus.SEEN,
            messages = listOf(
                ChatMessage.Query(1, "¿Qué enseña la Biblia?", EffortMode.BUSCAR_EN_DETALLE),
                ChatMessage.Block(2, 1, "rv_1909", VERSION, body)
            )
        ),
        fontScale = fontScale
    )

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
        showState(CharlarUiState(versionName = VERSION, draft = "luz"))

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

    @Test
    fun sendIsDisabledForABlankDraftAndWhileBusy() {
        showState(CharlarUiState(versionName = VERSION, draft = " ?! "))

        composeRule.onNodeWithTag(CharlarTags.SEND).assertIsNotEnabled()

        update { it.copy(draft = "luz") }
        composeRule.onNodeWithTag(CharlarTags.SEND).assertIsEnabled()

        update { it.copy(busy = true) }
        composeRule.onNodeWithTag(CharlarTags.SEND).assertIsNotEnabled()
    }

    // the notice

    @Test
    fun theNoticeHasItsTextAndEntendido() {
        showState(
            CharlarUiState(
                mode = EffortMode.BUSCAR_EN_DETALLE,
                versionName = VERSION,
                notice = AiNoticeStatus.PENDING
            )
        )

        composeRule.onNodeWithText("Antes de preguntar").assertExists()
        composeRule.onNodeWithText(
            "Tu pregunta y los versículos que la app encuentre se envían al proveedor de IA " +
                "elegido en Ajustes > IA. Este aviso también está en Ajustes > IA."
        ).assertExists()
        composeRule.onNodeWithTag(CharlarTags.NOTICE_OK).assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithText("Entendido").assertExists()
        composeRule.onNodeWithTag(CharlarTags.NOTICE_OK).performClick()

        assertEquals(1, acknowledged)
    }

    @Test
    fun theNoticeGoesBeforeTheDownloadCard() {
        val card = DownloadCard.Offer(VERSION, SIZE)
        showState(
            CharlarUiState(
                mode = EffortMode.BUSCAR_EN_DETALLE,
                versionName = VERSION,
                notice = AiNoticeStatus.PENDING,
                download = card
            )
        )

        composeRule.onNodeWithTag(CharlarTags.NOTICE).assertExists()
        composeRule.onAllNodesWithTag(CharlarTags.DOWNLOAD_CARD).assertCountEquals(0)

        update { it.copy(notice = AiNoticeStatus.SEEN) }

        composeRule.onAllNodesWithTag(CharlarTags.NOTICE).assertCountEquals(0)
        composeRule.onNodeWithTag(CharlarTags.DOWNLOAD_CARD).assertExists()
    }

    // the wait

    @Test
    fun eachPhaseShowsItsLinePolitely() {
        answerState(BlockBody.Waiting(DetallePhase.EXPANDING))
        val lines = mapOf(
            DetallePhase.EXPANDING to "Ampliando tu pregunta…",
            DetallePhase.SEARCHING to "Buscando versículos…",
            DetallePhase.WRITING to "Escribiendo la respuesta…"
        )

        for ((phase, line) in lines) {
            update {
                it.copy(messages = it.messages.dropLast(1) + block(BlockBody.Waiting(phase)))
            }

            composeRule.onNodeWithTag(CharlarTags.STATUS)
                .assert(live(LiveRegionMode.Polite))
            composeRule.onNodeWithText(line).assertExists()
        }
        composeRule.onNodeWithText("Cancelar").assertDoesNotExist()
    }

    // the answer

    @Test
    fun theAnswerShowsQuotesChipsAndSectionsInOrder() {
        answerState(
            answer(
                AnswerSection(
                    AnswerPart.EXPLANATION,
                    listOf(
                        AnswerBlock.Paragraph("La salvación es un regalo.", listOf(EFE8)),
                        AnswerBlock.Quote(EFE8)
                    )
                ),
                AnswerSection(
                    AnswerPart.INTERPRETATION,
                    listOf(AnswerBlock.Paragraph("Primera lectura.", emptyList()))
                ),
                AnswerSection(
                    AnswerPart.TRADITIONS,
                    listOf(AnswerBlock.Paragraph("Primera tradición.", emptyList()))
                ),
                AnswerSection(
                    AnswerPart.INTERPRETATION,
                    listOf(AnswerBlock.Paragraph("Segunda lectura.", emptyList()))
                ),
                AnswerSection(
                    AnswerPart.TRADITIONS,
                    listOf(AnswerBlock.Paragraph("Segunda tradición.", emptyList()))
                )
            )
        )

        composeRule.onNodeWithText("Análisis bíblico").assertExists()
        composeRule.onAllNodesWithText("Interpretación").assertCountEquals(2)
        composeRule.onAllNodesWithText("Tradiciones").assertCountEquals(2)
        composeRule.onAllNodesWithTag(CharlarTags.TRADITIONS).assertCountEquals(2)
        composeRule.onAllNodesWithTag(CharlarTags.citation(EFE8.verses.first().id))
            .assertCountEquals(2)
        composeRule.onAllNodesWithTag(CharlarTags.quote(EFE8.verses.first().id))
            .assertCountEquals(1)
        val tops = listOf(
            composeRule.onNodeWithText("La salvación es un regalo.").top(),
            composeRule.onAllNodesWithText("Interpretación")[0].top(),
            composeRule.onNodeWithText("Primera lectura.").top(),
            composeRule.onAllNodesWithTag(CharlarTags.TRADITIONS)[0].top(),
            composeRule.onAllNodesWithText("Interpretación")[1].top(),
            composeRule.onNodeWithText("Segunda lectura.").top(),
            composeRule.onAllNodesWithTag(CharlarTags.TRADITIONS)[1].top()
        )
        assertEquals(tops.sorted(), tops)
        assertEquals(tops.size, tops.toSet().size)
        composeRule.onAllNodesWithText("Interpretación")[0].assert(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        )
    }

    @Test
    fun aChipIsNamedAndReportsItsCitation() {
        answerState(
            answer(
                AnswerSection(
                    AnswerPart.EXPLANATION,
                    listOf(
                        AnswerBlock.Paragraph("Un versículo.", listOf(EFE8)),
                        AnswerBlock.Paragraph("Un rango.", listOf(EFE9_10))
                    )
                )
            )
        )

        composeRule.onNodeWithTag(CharlarTags.citation(EFE8.verses.first().id))
            .assertContentDescriptionEquals("Efesios 2:8, Verificada. Ver vista previa")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag(CharlarTags.citation(EFE9_10.verses.first().id))
            .assertContentDescriptionEquals("Efesios 2:9-10, Verificada. Ver vista previa")
            .performClick()

        assertEquals(listOf(EFE8, EFE9_10), citations)
    }

    @Test
    fun aReferenceInProseIsNotAChip() {
        answerState(
            answer(
                AnswerSection(
                    AnswerPart.EXPLANATION,
                    listOf(AnswerBlock.Paragraph("Gálatas 2 trata de lo mismo.", emptyList()))
                )
            )
        )

        composeRule.onNodeWithText("Gálatas 2 trata de lo mismo.").assertExists()
        composeRule.onAllNodes(hasContentDescription("Gálatas 2", substring = true))
            .assertCountEquals(0)
        composeRule.onAllNodes(hasText("Verificada")).assertCountEquals(0)
    }

    @Test
    fun aQuoteIsReadWithItsReference() {
        answerState(
            answer(
                AnswerSection(
                    AnswerPart.EXPLANATION,
                    listOf(AnswerBlock.Quote(EFE8), AnswerBlock.Quote(EFE9_10))
                )
            )
        )

        composeRule.onNodeWithTag(CharlarTags.quote(EFE8.verses.first().id))
            .assertContentDescriptionEquals(
                "Cita, Efesios 2:8. Versículo 8. Porque por gracia sois salvos"
            )
        composeRule.onNodeWithTag(CharlarTags.quote(EFE9_10.verses.first().id))
            .assertContentDescriptionEquals(
                "Cita, Efesios 2:9-10. Versículo 9. No por obras Versículo 10. Hechura suya somos"
            )
    }

    @Test
    fun theDroppedNoteHasSingularAndPluralAndOpens() {
        answerState(answer(dropped = 1))
        composeRule.onNodeWithText("Se omitió 1 cita que no pudo verificarse").assertExists()

        update { it.withAnswer(dropped = 2) }
        composeRule.onNodeWithText("Se omitieron 2 citas que no pudieron verificarse")
            .assertExists()
        composeRule.onNodeWithTag(CharlarTags.DROPPED_MORE).assertDoesNotExist()

        composeRule.onNodeWithTag(CharlarTags.DROPPED_TOGGLE)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeRule.onNodeWithText(
            "La IA citó 2 versículos que no estaban entre los que la app le envió. " +
                "Para que no veas citas inventadas, solo se muestran como enlace las citas " +
                "comprobadas."
        ).assertExists()
        composeRule.onNodeWithText("Ocultar detalles").assertExists()
    }

    @Test
    fun noDroppedNoteWhenNothingWasDropped() {
        answerState(answer())

        composeRule.onAllNodesWithTag(CharlarTags.DROPPED).assertCountEquals(0)
        composeRule.onAllNodesWithTag(CharlarTags.TRUNCATED).assertCountEquals(0)
    }

    @Test
    fun theTruncatedLineComesAfterTheDroppedNoteWithNoRetry() {
        answerState(answer(dropped = 1, truncated = true))

        composeRule.onNodeWithText(
            "La respuesta quedó incompleta porque el proveedor la cortó."
        ).assertExists()
        val dropped = composeRule.onNodeWithTag(CharlarTags.DROPPED).top()
        val truncated = composeRule.onNodeWithTag(CharlarTags.TRUNCATED).top()
        assertTrue(dropped < truncated)
        composeRule.onNodeWithText("Reintentar").assertDoesNotExist()
    }

    @Test
    fun noVersesShowsItsBlock() {
        answerState(BlockBody.NoVerses)

        composeRule.onNodeWithText("No se encontraron versículos para tu pregunta").assertExists()
        composeRule.onNodeWithText("Prueba con otras palabras o usa el modo Buscar.")
            .assertExists()
        composeRule.onNodeWithTag(CharlarTags.NO_VERSES).assert(live(LiveRegionMode.Polite))
    }

    @Test
    fun theAnswerFitsAtTwoHundredPercent() {
        answerState(
            answer(
                AnswerSection(
                    AnswerPart.EXPLANATION,
                    listOf(AnswerBlock.Paragraph("Un rango largo.", listOf(EFE9_10)))
                ),
                dropped = 2
            ),
            fontScale = 2f
        )

        val width = composeRule.onRoot().fetchSemanticsNode().size.width
        val chip = composeRule.onNodeWithTag(CharlarTags.citation(EFE9_10.verses.first().id))
            .assertHeightIsAtLeast(48.dp)
            .fetchSemanticsNode().boundsInRoot
        assertTrue(chip.right <= width)
        val toggle = composeRule.onNodeWithTag(CharlarTags.DROPPED_TOGGLE)
            .fetchSemanticsNode().boundsInRoot
        assertTrue(toggle.right <= width)
    }

    private fun SemanticsNodeInteraction.top(): Float = fetchSemanticsNode().boundsInRoot.top

    private fun CharlarUiState.withAnswer(dropped: Int): CharlarUiState = copy(
        messages = messages.dropLast(1) + block(answer(dropped = dropped))
    )
}
