package io.github.gamug.evangeliza.ui.charlar

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.charlar.DetallePhase
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.settings.AiNoticeStatus
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val VERSION = "Reina Valera 1909"
private const val LONG_CHAT_PAIRS = 12

/** The banners of the AI failures of the stateless Charlar screen (FR-021, docs/design/screens/charlar.html). */
class CharlarFailureScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val ui = mutableStateOf(CharlarUiState())
    private val used = mutableListOf<Int>()
    private val retried = mutableListOf<Int>()
    private var aiSettings = 0

    private fun block(body: BlockBody) = ChatMessage.Block(2, 1, "rv_1909", VERSION, body)

    private fun chat(body: BlockBody) =
        listOf(ChatMessage.Query(1, "luz", EffortMode.BUSCAR_EN_DETALLE), block(body))

    private fun showState(state: CharlarUiState, fontScale: Float = 1f) {
        ui.value = state
        val actions = CharlarActions(
            onDraftChange = {},
            onSubmit = {},
            onSelectMode = {},
            onOpenPassage = { _, _ -> },
            banner = BannerActions(
                onUseBuscar = { used += it },
                onRetry = { retried += it }
            ),
            settings = SettingsActions(onOpenAi = { aiSettings++ })
        )
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                EvangelizaTheme { CharlarScreen(ui.value, actions) }
            }
        }
    }

    private fun update(change: (CharlarUiState) -> CharlarUiState) {
        ui.value = change(ui.value)
        composeRule.waitForIdle()
    }

    private fun live(mode: LiveRegionMode) =
        SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, mode)

    private class Row(
        val code: ErrorCode,
        val reason: String,
        val body: String,
        val tags: List<String>
    )

    private val rows = listOf(
        Row(
            ErrorCode.NETWORK,
            "Motivo: no hay conexión a internet.",
            "Tu pregunta sigue aquí. Conéctate y vuelve a intentarlo.",
            listOf(CharlarTags.FAILURE_RETRY, CharlarTags.FAILURE_SEARCH_OFFLINE)
        ),
        Row(
            ErrorCode.TIMEOUT,
            "Motivo: el proveedor de IA no respondió a tiempo.",
            "Tu pregunta sigue aquí. Puedes volver a intentarlo.",
            listOf(CharlarTags.FAILURE_RETRY)
        ),
        Row(
            ErrorCode.AUTHENTICATION,
            "Motivo: el proveedor de IA rechazó la clave.",
            "Revisa la clave en Ajustes > IA. Tu pregunta sigue aquí.",
            listOf(CharlarTags.FAILURE_AI_SETTINGS, CharlarTags.FAILURE_RETRY)
        ),
        Row(
            ErrorCode.RATE_LIMIT,
            "Motivo: se alcanzó el límite de uso del proveedor de IA.",
            "Espera unos minutos y vuelve a intentarlo. Tu pregunta sigue aquí.",
            listOf(CharlarTags.FAILURE_RETRY)
        ),
        Row(
            ErrorCode.SERVER,
            "Motivo: el proveedor de IA tuvo un error.",
            "Inténtalo de nuevo en unos minutos. Tu pregunta sigue aquí.",
            listOf(CharlarTags.FAILURE_RETRY)
        ),
        Row(
            ErrorCode.UNKNOWN,
            "Motivo: ocurrió un error inesperado.",
            "Inténtalo de nuevo. Tu pregunta sigue aquí.",
            listOf(CharlarTags.FAILURE_RETRY)
        )
    )

    private val allFailureTags = listOf(
        CharlarTags.FAILURE_RETRY,
        CharlarTags.FAILURE_SEARCH_OFFLINE,
        CharlarTags.FAILURE_AI_SETTINGS
    )

    private fun failed(code: ErrorCode) = chat(BlockBody.AnswerFailed(code))

    private fun showFailure(code: ErrorCode, busy: Boolean = false, fontScale: Float = 1f) =
        showState(
            CharlarUiState(
                mode = EffortMode.BUSCAR_EN_DETALLE,
                versionName = VERSION,
                notice = AiNoticeStatus.SEEN,
                messages = failed(code),
                busy = busy
            ),
            fontScale = fontScale
        )

    @Test
    fun eachFailureShowsItsReasonBodyAndButtons() {
        showFailure(rows.first().code)

        rows.forEach { row ->
            update { it.copy(messages = failed(row.code)) }

            composeRule.onNodeWithText("No se pudo obtener la respuesta").assertExists()
            composeRule.onNodeWithText(row.reason).assertExists()
            composeRule.onNodeWithText(row.body).assertExists()
            allFailureTags.forEach { tag ->
                val node = composeRule.onAllNodesWithTag(tag)
                if (tag in row.tags) node.assertCountEquals(1) else node.assertCountEquals(0)
            }
        }
        composeRule.onAllNodesWithText("60 segundos", substring = true).assertCountEquals(0)
    }

    @Test
    fun theButtonsAreNamedAndTheFirstOneIsFilled() {
        showFailure(ErrorCode.AUTHENTICATION)

        composeRule.onNodeWithTag(CharlarTags.FAILURE_AI_SETTINGS)
            .assert(hasText("Abrir ajustes de IA"))
        composeRule.onNodeWithTag(CharlarTags.FAILURE_RETRY).assert(hasText("Reintentar"))
        update { it.copy(messages = failed(ErrorCode.NETWORK)) }
        composeRule.onNodeWithTag(CharlarTags.FAILURE_SEARCH_OFFLINE)
            .assert(hasText("Buscar sin conexión"))
    }

    @Test
    fun theFailureTextIsAnAssertiveLiveRegion() {
        showFailure(ErrorCode.NETWORK)

        composeRule.onNode(
            live(LiveRegionMode.Assertive)
                .and(hasText("No se pudo obtener la respuesta", substring = true))
                .and(hasText("Motivo: no hay conexión a internet.", substring = true))
                .and(hasText("Conéctate y vuelve a intentarlo.", substring = true))
        ).assertExists()
        composeRule.onNodeWithTag(CharlarTags.FAILURE_RETRY)
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
    }

    @Test
    fun theFailureButtonsReportTheirAction() {
        showFailure(ErrorCode.NETWORK)
        composeRule.onNodeWithTag(CharlarTags.FAILURE_RETRY).assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag(CharlarTags.FAILURE_SEARCH_OFFLINE).assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals(listOf(2), retried)
        assertEquals(listOf(2), used)

        update { it.copy(messages = failed(ErrorCode.AUTHENTICATION)) }
        composeRule.onNodeWithTag(CharlarTags.FAILURE_AI_SETTINGS).assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag(CharlarTags.FAILURE_RETRY).performClick()

        assertEquals(1, aiSettings)
        assertEquals(listOf(2, 2), retried)
    }

    @Test
    fun theFailureButtonsWaitWhileAnotherQuestionRuns() {
        showFailure(ErrorCode.NETWORK, busy = true)
        composeRule.onNodeWithTag(CharlarTags.FAILURE_RETRY).assertIsNotEnabled().performClick()
        composeRule.onNodeWithTag(CharlarTags.FAILURE_SEARCH_OFFLINE).assertIsNotEnabled()

        update { it.copy(messages = failed(ErrorCode.AUTHENTICATION)) }
        composeRule.onNodeWithTag(CharlarTags.FAILURE_AI_SETTINGS).assertIsEnabled()
        composeRule.onNodeWithTag(CharlarTags.FAILURE_RETRY).assertIsNotEnabled()

        update { it.copy(busy = false) }
        composeRule.onNodeWithTag(CharlarTags.FAILURE_RETRY).assertIsEnabled()
        assertTrue(retried.isEmpty())
    }

    @Test
    fun aFailureAtTheEndOfALongChatIsVisible() {
        val earlier = (0 until LONG_CHAT_PAIRS).flatMap { n ->
            listOf(
                ChatMessage.Query(n * 2 + 10, "pregunta $n", EffortMode.BUSCAR_EN_DETALLE),
                ChatMessage.Block(
                    n * 2 + 11,
                    n * 2 + 10,
                    "rv_1909",
                    VERSION,
                    BlockBody.NoVerses
                )
            )
        }
        val last = listOf(
            ChatMessage.Query(1, "la última", EffortMode.BUSCAR_EN_DETALLE),
            block(BlockBody.Waiting(DetallePhase.WRITING))
        )
        showState(
            CharlarUiState(
                mode = EffortMode.BUSCAR_EN_DETALLE,
                versionName = VERSION,
                notice = AiNoticeStatus.SEEN,
                messages = earlier + last,
                busy = true
            )
        )

        update {
            it.copy(
                messages = earlier + last.dropLast(1) +
                    block(BlockBody.AnswerFailed(ErrorCode.NETWORK)),
                busy = false
            )
        }

        composeRule.onNodeWithTag(CharlarTags.FAILURE_RETRY).assertIsDisplayed()
        composeRule.onNodeWithTag(CharlarTags.FAILURE_SEARCH_OFFLINE).assertIsDisplayed()
    }

    @Test
    fun theFailureBannerFitsAtTwoHundredPercent() {
        showFailure(ErrorCode.NETWORK, fontScale = 2f)
        val width = composeRule.onRoot().fetchSemanticsNode().size.width

        listOf(ErrorCode.NETWORK, ErrorCode.AUTHENTICATION).forEach { code ->
            update { it.copy(messages = failed(code)) }
            val tags = rows.first { it.code == code }.tags
            tags.forEach { tag ->
                val bounds = composeRule.onNodeWithTag(tag).assertHeightIsAtLeast(48.dp)
                    .fetchSemanticsNode().boundsInRoot
                assertTrue(tag, bounds.right <= width)
            }
            val banner = composeRule.onNodeWithTag(CharlarTags.FAILURE)
                .fetchSemanticsNode().boundsInRoot
            assertTrue(banner.right <= width)
        }
    }
}
