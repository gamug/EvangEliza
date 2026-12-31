package io.github.gamug.evangeliza.ui.chats

import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.history.DaySection
import io.github.gamug.evangeliza.ui.history.HistoryGroup
import io.github.gamug.evangeliza.ui.history.historyTime
import io.github.gamug.evangeliza.ui.theme.EvangelizaTheme
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val MINUTE = 60_000L
private const val TALL = 800
private const val LOW = 360
private const val LARGE_TEXT = 2f
private const val FAITH = "¿Qué enseña la Biblia sobre la fe?"
private const val PARDON = "El perdón de los enemigos"
private const val OTHER = "Un chat de otro modo"

/** S-16: the panel of the saved chats with every state of its list and its switch (compile only on the JVM). */
class SavedChatsPanelTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val zone = ZoneId.systemDefault()
    private val now = System.currentTimeMillis()
    private val faith = chat(1, FAITH, EffortMode.BUSCAR_EN_DETALLE, now - 5 * MINUTE)
    private val pardon = chat(2, PARDON, EffortMode.BUSCAR, now - 30 * MINUTE)
    private val unknown = chat(3, OTHER, EffortMode.BUSCAR, now - 40 * MINUTE, known = false)
    private val ui = mutableStateOf(SavedChatsUiState())
    private val opened = mutableListOf<Long>()
    private val saving = mutableListOf<Boolean>()
    private var created = 0
    private var retried = 0
    private var closed = 0

    private fun chat(id: Long, title: String, mode: EffortMode, at: Long, known: Boolean = true) =
        SavedConversation(id, title, mode, known, at, at)

    private fun loaded(vararg chats: SavedConversation) = SavedChatsUiState(
        list = SavedChatsList.Loaded(listOf(DaySection(HistoryGroup.TODAY, chats.toList())), zone)
    )

    private fun show(
        state: SavedChatsUiState,
        open: Long? = null,
        fontScale: Float = 1f,
        height: Int = TALL,
        notice: String? = null
    ) {
        ui.value = state
        val actions = SavedChatsActions(
            onNew = { created++ },
            onOpen = { opened += it },
            onRetry = { retried++ },
            onSaving = { saving += it },
            onClose = { closed++ }
        )
        composeRule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale)) {
                EvangelizaTheme {
                    Box(Modifier.height(height.dp)) {
                        SavedChatsPanel(ui.value, open, actions) { notice?.let { Text(it) } }
                    }
                }
            }
        }
        composeRule.waitForIdle()
    }

    private fun description(text: String) = hasContentDescription(text, substring = true)

    @Test
    fun chatsShowTheirGroupTitleModeAndTime() {
        show(loaded(faith, pardon))

        composeRule.onNodeWithText("Hoy").assertIsDisplayed()
        composeRule.onNodeWithText(FAITH).assertIsDisplayed()
        composeRule.onNodeWithText("Buscar en detalle").assertIsDisplayed()
        val is24Hour = DateFormat.is24HourFormat(composeRule.activity)
        val time = historyTime(HistoryGroup.TODAY, faith.updatedAt, zone, is24Hour)
        composeRule.onNodeWithText(time).assertIsDisplayed()
        composeRule.onNode(description("$PARDON, Buscar, hoy,")).assertIsDisplayed()
    }

    @Test
    fun aChatWithAnUnknownModeShowsNoModeLine() {
        show(loaded(unknown))

        composeRule.onAllNodesWithText("Buscar", useUnmergedTree = true).assertCountEquals(0)
        composeRule.onNode(description("$OTHER, hoy,")).assertIsDisplayed()
    }

    @Test
    fun theOpenChatIsMarkedAndReadAsOpen() {
        show(loaded(faith, pardon), open = 1L)

        composeRule.onNode(description("Chat abierto. $FAITH")).assertIsSelected()
        composeRule.onNode(description(PARDON)).assertIsNotSelected()
        composeRule.onAllNodes(description("Chat abierto.")).assertCountEquals(1)
    }

    @Test
    fun tappingAChatNewChatAndCloseCallTheirActions() {
        show(loaded(faith, pardon))

        composeRule.onNode(description(PARDON)).performClick()
        composeRule.onNodeWithText("Nuevo chat").performClick()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        assertEquals(listOf(2L), opened)
        assertEquals(1, created)
        assertEquals(1, closed)
    }

    @Test
    fun waitingDrawsNothingAndLoadingShowsPlaceholders() {
        show(SavedChatsUiState())

        composeRule.onAllNodesWithText("Cargando chats…").assertCountEquals(0)
        composeRule.onAllNodes(description("Cargando chats…")).assertCountEquals(0)
        composeRule.onAllNodesWithText("Aún no tienes chats guardados").assertCountEquals(0)

        composeRule.runOnUiThread { ui.value = SavedChatsUiState(list = SavedChatsList.Loading) }
        composeRule.onNode(description("Cargando chats…")).assertIsDisplayed()
    }

    @Test
    fun anEmptyListSaysWhyWithTheSwitchOnAndOff() {
        show(SavedChatsUiState(list = SavedChatsList.Empty, saving = true))

        composeRule.onNodeWithText("Aún no tienes chats guardados").assertIsDisplayed()
        composeRule.onNodeWithText("Tus preguntas en Charlar aparecerán aquí.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Guarda tus chats en este dispositivo.").assertIsDisplayed()

        composeRule.runOnUiThread {
            ui.value = SavedChatsUiState(list = SavedChatsList.Empty, saving = false)
        }
        composeRule.onNodeWithText("Guardar historial está desactivado.").assertIsDisplayed()
        composeRule.onNodeWithText("Los chats nuevos no se guardarán.").assertIsDisplayed()
    }

    @Test
    fun aFailedReadShowsTheMessageAndReintentarReadsAgain() {
        show(SavedChatsUiState(list = SavedChatsList.Error))

        composeRule.onNodeWithText("No se pudieron cargar tus chats").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(1, retried)
    }

    @Test
    fun theSwitchIsOneSwitchRowThatReportsTheNewValue() {
        show(loaded(faith), notice = null)

        val row = composeRule.onNode(isToggleable())
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        row.assertIsOn()
        row.performClick()

        assertEquals(listOf(false), saving)
        composeRule.runOnUiThread { ui.value = loaded(faith).copy(saving = false) }
        composeRule.onNode(isToggleable()).assertIsOff()
        composeRule.onNode(isToggleable()).assert(hasText("Guardar historial"))
    }

    @Test
    fun thePanelHasNoOptionsButtonAndNoBorrarTodo() {
        show(loaded(faith, pardon))

        composeRule.onAllNodes(description("Opciones")).assertCountEquals(0)
        composeRule.onAllNodesWithText("Borrar todo").assertCountEquals(0)
    }

    @Test
    fun theNoticeShowsRightAboveTheSwitch() {
        show(loaded(faith), notice = "No se pudo guardar")

        val notice = composeRule.onNodeWithText("No se pudo guardar").getBoundsInRoot()
        val switch = composeRule.onNode(isToggleable()).getBoundsInRoot()
        assertTrue(notice.bottom <= switch.top)
    }

    @Test
    fun theSwitchStaysFixedAtTheBottomWhenThereIsRoom() {
        show(loaded(faith, pardon, unknown))

        composeRule.onNode(isToggleable()).assertIsDisplayed()
    }

    @Test
    fun atTwoHundredPercentTextTheSwitchIsReachedByScrolling() {
        show(loaded(faith, pardon, unknown), fontScale = LARGE_TEXT, height = LOW + 200)

        composeRule.onNodeWithTag(SAVED_CHATS_LIST_TAG).performScrollToNode(isToggleable())
        composeRule.onNode(isToggleable()).assertIsDisplayed()
    }

    @Test
    fun withLittleHeightTheSwitchIsReachedByScrolling() {
        show(loaded(faith, pardon, unknown), height = LOW)

        composeRule.onNodeWithTag(SAVED_CHATS_LIST_TAG).performScrollToNode(isToggleable())
        composeRule.onNode(isToggleable()).assertIsDisplayed()
    }
}
